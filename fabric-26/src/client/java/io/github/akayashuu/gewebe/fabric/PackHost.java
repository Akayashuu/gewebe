package io.github.akayashuu.gewebe.fabric;

import io.github.akayashuu.gewebe.script.Bun;
import io.github.akayashuu.gewebe.script.EngineException;
import io.github.akayashuu.gewebe.script.Host;
import io.github.akayashuu.gewebe.script.HostFunction;
import io.github.akayashuu.gewebe.script.Report;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class PackHost implements Host {
    private static final Logger LOG = LoggerFactory.getLogger("gewebe");

    private final Minecraft client;
    private final Address address;
    private final Map<String, HostFunction> functions;

    PackHost(Minecraft client, Address address, Map<String, HostFunction> functions) {
        this.client = client;
        this.address = address;
        this.functions = Map.copyOf(functions);
    }

    @Override
    public Optional<String> read(String name) {
        Optional<Resource> file =
                address.file(name).flatMap(client.getResourceManager()::getResource);
        if (file.isEmpty()) {
            return Optional.empty();
        }
        try (InputStream stream = file.orElseThrow().open()) {
            return Optional.of(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException broken) {
            throw new UncheckedIOException(broken);
        }
    }

    @Override
    public void report(Report report) {
        switch (report.level()) {
            case LOG -> LOG.info("{}: {}", address.page(), report.text());
            case WARNING -> LOG.warn("{}: {}", address.page(), report.text());
            case ERROR -> {
                LOG.error("{}: {}", address.page(), report.text());
                Component title =
                        Component.translatable("gewebe.failed", address.page().toString());
                SystemToast.addOrUpdate(
                        client.gui.toastManager(),
                        SystemToast.SystemToastId.PACK_LOAD_FAILURE,
                        title,
                        Component.literal(report.text().lines().findFirst().orElse("")));
            }
        }
    }

    @Override
    public Map<String, HostFunction> functions() {
        return functions;
    }

    @Override
    public Bun bun() throws EngineException {
        return Engines.bun();
    }

    @Override
    public String kept() {
        Path file = storage();
        try {
            return Files.exists(file) ? Files.readString(file) : "";
        } catch (IOException broken) {
            throw new UncheckedIOException(broken);
        }
    }

    @Override
    public void keep(String text) {
        Path file = storage();
        try {
            Files.createDirectories(file.resolveSibling(""));
            Files.writeString(file, text);
        } catch (IOException broken) {
            throw new UncheckedIOException(broken);
        }
    }

    private Path storage() {
        return Engines.folder()
                .resolve("storage")
                .resolve(address.page().getNamespace())
                .resolve(address.page().getPath() + ".json");
    }
}
