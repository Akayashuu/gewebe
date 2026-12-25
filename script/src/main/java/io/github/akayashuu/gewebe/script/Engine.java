package io.github.akayashuu.gewebe.script;

import io.github.akayashuu.gewebe.source.SyntaxException;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

final class Engine implements AutoCloseable {
    private static final Duration START = Duration.ofSeconds(10);
    private static final Duration LEAVE = Duration.ofSeconds(1);
    private static final List<String> SOURCES = List.of("host.mjs", "dom.js", "canvas.js");
    private static final String DONE = "done";

    private final Process process;
    private final Path folder;
    private final DataInputStream heard;
    private final OutputStream told;
    private final Answerer answerer;
    private final Duration patience;
    private final ScheduledExecutorService watch =
            Executors.newSingleThreadScheduledExecutor(
                    Thread.ofPlatform().daemon().name("gewebe-watch").factory());
    private volatile boolean late;
    private int depth;

    @FunctionalInterface
    interface Answerer {
        Json answer(List<Json> asked) throws RefusalException, SyntaxException;
    }

    private Engine(Process process, Path folder, Answerer answerer, Duration patience) {
        this.process = process;
        this.folder = folder;
        this.heard = new DataInputStream(new BufferedInputStream(process.getInputStream()));
        this.told = process.getOutputStream();
        this.answerer = answerer;
        this.patience = patience;
    }

    static Engine start(Bun bun, Answerer answerer, Duration patience) throws EngineException {
        try {
            Path folder = Files.createTempDirectory("gewebe");
            for (String name : SOURCES) {
                copy(name, folder.resolve(name));
            }
            ProcessBuilder builder =
                    new ProcessBuilder(
                                    bun.program().toString(),
                                    "--smol",
                                    "--no-install",
                                    folder.resolve(SOURCES.getFirst()).toString())
                            .directory(folder.toFile())
                            .redirectError(ProcessBuilder.Redirect.DISCARD);
            builder.environment().keySet().removeIf(name -> !name.equalsIgnoreCase("SystemRoot"));
            builder.environment().put("DO_NOT_TRACK", "1");
            Engine engine = new Engine(builder.start(), folder, answerer, patience);
            engine.watched(START, engine::settle);
            return engine;
        } catch (IOException broken) {
            throw new EngineException("bun could not be started", broken);
        }
    }

    List<Json> tell(List<Json> message) throws EngineException {
        return watched(
                patience,
                () -> {
                    write(message);
                    return settle();
                });
    }

    boolean alive() {
        return process.isAlive();
    }

    @Override
    public void close() {
        watch.shutdownNow();
        process.destroyForcibly();
        try {
            if (process.waitFor(LEAVE.toMillis(), TimeUnit.MILLISECONDS)) {
                clean(folder);
            }
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        }
    }

    private static void clean(Path folder) {
        for (String name : SOURCES) {
            folder.resolve(name).toFile().delete();
        }
        folder.toFile().delete();
    }

    private static void copy(String name, Path place) throws IOException {
        try (InputStream source = Engine.class.getResourceAsStream(name)) {
            if (source == null) {
                throw new IllegalStateException("\"" + name + "\" is missing");
            }
            Files.copy(source, place);
        }
    }

    @FunctionalInterface
    private interface Exchange {
        List<Json> run() throws IOException, EngineException;
    }

    private List<Json> watched(Duration limit, Exchange exchange) throws EngineException {
        if (!alive()) {
            throw new EngineException("scripts were stopped");
        }
        Future<?> stop = depth == 0 ? timer(limit) : null;
        boolean ended = false;
        depth++;
        try {
            List<Json> result = exchange.run();
            ended = true;
            return result;
        } catch (IOException broken) {
            String why = late ? "took more than " + limit.toMillis() + " ms" : "ended unexpectedly";
            throw new EngineException("scripts were stopped: they " + why, broken);
        } finally {
            depth--;
            if (stop != null) {
                stop.cancel(false);
            }
            if (!ended) {
                close();
            }
        }
    }

    private Future<?> timer(Duration limit) {
        return watch.schedule(this::giveUp, limit.toNanos(), TimeUnit.NANOSECONDS);
    }

    private void giveUp() {
        late = true;
        process.destroyForcibly();
    }

    private List<Json> settle() throws IOException, EngineException {
        List<Json> message = read();
        while (!message.getFirst().text().equals(DONE)) {
            write(reply(message.subList(1, message.size())));
            message = read();
        }
        return message;
    }

    private List<Json> reply(List<Json> asked) {
        try {
            return List.of(Json.of("ok"), answerer.answer(asked));
        } catch (RefusalException | SyntaxException refused) {
            return List.of(Json.of("no"), Json.of(String.valueOf(refused.getMessage())));
        }
    }

    private List<Json> read() throws IOException, EngineException {
        int size = Integer.reverseBytes(heard.readInt());
        String text = new String(heard.readNBytes(size), StandardCharsets.UTF_8);
        try {
            return Json.parse(text).list();
        } catch (SyntaxException wrong) {
            throw new EngineException("the engine said something unexpected", wrong);
        }
    }

    private void write(List<Json> message) throws IOException {
        byte[] body = Json.of(message).written().getBytes(StandardCharsets.UTF_8);
        ByteBuffer all =
                ByteBuffer.allocate(Integer.BYTES + body.length).order(ByteOrder.LITTLE_ENDIAN);
        all.putInt(body.length).put(body);
        told.write(all.array());
        told.flush();
    }
}
