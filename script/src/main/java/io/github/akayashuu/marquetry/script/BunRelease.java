package io.github.akayashuu.marquetry.script;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** The official build of Bun for a machine, checked before it is used. */
public enum BunRelease {
    /** Linux on Intel and AMD. */
    LINUX_X64(
            "linux-x64-baseline",
            "95e57eecbe15d4570b0353bad0e9eee33656c8a4e533aee867781adbe2da701d"),
    /** Linux on Arm. */
    LINUX_ARM("linux-aarch64", "24f0230bcb70747cf48920197a22ba4e057d67636381a3a764b6a77f7062f159"),
    /** Windows on Intel and AMD. */
    WINDOWS_X64(
            "windows-x64-baseline",
            "b6f2774ac46a886adfc51882b1246fb2bc7ea54eda23de045877c09c65990238"),
    /** Windows on Arm. */
    WINDOWS_ARM(
            "windows-aarch64", "57487677cf4310a3770b6eab8758611cb267a40b50df5f13eefd0bcdff2e42c5"),
    /** Macs on Intel. */
    MAC_X64(
            "darwin-x64-baseline",
            "4a680c67c2534ead464546ef32f541a74de6559790ff9876e029e937d0dfc4ec"),
    /** Macs on Apple silicon. */
    MAC_ARM("darwin-aarch64", "f194c2c97c18cf3b1e55b5be86bcc6f31d8fb614e196da266986df44027e6e67");

    /** The version these builds come from. */
    public static final String VERSION = "1.5.0";

    private static final String PLACE = "https://github.com/oven-sh/bun/releases/download/bun-v";
    private static final Duration PATIENCE = Duration.ofMinutes(5);
    private static final int FOUND = 200;

    private final String target;
    private final String digest;

    BunRelease(String target, String digest) {
        this.target = target;
        this.digest = digest;
    }

    /** The build for this machine. */
    public static BunRelease current() throws EngineException {
        String system = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        boolean arm = System.getProperty("os.arch").equals("aarch64");
        String family = system.startsWith("mac") ? "darwin" : system.split(" ", 2)[0];
        String wanted = family + (arm ? "-aarch64" : "-x64");
        return Arrays.stream(values())
                .filter(release -> release.target.startsWith(wanted))
                .findFirst()
                .orElseThrow(() -> new EngineException("no build of bun for \"" + system + "\""));
    }

    /** Where the archive is downloaded from. */
    public URI address() {
        return URI.create(PLACE + VERSION + "/bun-" + target + ".zip");
    }

    /** Whether the build is already in this folder. */
    public boolean installed(Path folder) {
        return Files.isExecutable(program(folder));
    }

    /** The build in this folder, downloaded first when missing; this can take a while. */
    public Bun install(Path folder) throws EngineException {
        Path program = program(folder);
        if (installed(folder)) {
            return new Bun(program);
        }
        try {
            Files.createDirectories(program.getParent());
            fetch(Files.createTempFile(folder, "bun", ".zip"), program);
        } catch (IOException broken) {
            throw new EngineException("bun could not be installed", broken);
        }
        return new Bun(program);
    }

    private void fetch(Path archive, Path program) throws IOException, EngineException {
        try (HttpClient client =
                HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build()) {
            download(client, archive);
            unpack(archive, program);
        } finally {
            Files.deleteIfExists(archive);
        }
    }

    void unpack(Path archive, Path program) throws IOException, EngineException {
        String found = digest(archive);
        if (!found.equals(digest)) {
            throw new EngineException("the archive of bun is not the expected one: " + found);
        }
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(archive))) {
            ZipEntry entry = zip.getNextEntry();
            while (entry != null && !entry.getName().endsWith(program.getFileName().toString())) {
                entry = zip.getNextEntry();
            }
            if (entry == null) {
                throw new EngineException("the archive of bun holds no program");
            }
            Path fresh = Files.createTempFile(program.getParent(), "bun", ".part");
            Files.copy(zip, fresh, StandardCopyOption.REPLACE_EXISTING);
            if (!fresh.toFile().setExecutable(true)) {
                throw new EngineException("bun could not be made executable");
            }
            Files.move(fresh, program, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private Path program(Path folder) {
        String name = target.startsWith("windows") ? "bun.exe" : "bun";
        return folder.resolve(VERSION + "-" + target).resolve(name);
    }

    private void download(HttpClient client, Path archive) throws IOException, EngineException {
        HttpRequest request = HttpRequest.newBuilder(address()).timeout(PATIENCE).build();
        try {
            int status =
                    client.send(request, HttpResponse.BodyHandlers.ofFile(archive)).statusCode();
            if (status != FOUND) {
                throw new EngineException("bun could not be downloaded: status " + status);
            }
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
            throw new EngineException("the download of bun was interrupted", stopped);
        }
    }

    private static String digest(Path archive) throws IOException {
        try (InputStream file = Files.newInputStream(archive);
                DigestInputStream read =
                        new DigestInputStream(file, MessageDigest.getInstance("SHA-256"))) {
            read.transferTo(OutputStream.nullOutputStream());
            return HexFormat.of().formatHex(read.getMessageDigest().digest());
        } catch (NoSuchAlgorithmException missing) {
            throw new IllegalStateException(missing);
        }
    }
}
