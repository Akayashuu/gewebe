package io.github.akayashuu.marquetry.script;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/** The Bun program that runs scripts. */
public record Bun(Path program) {
    /** The one installed on this machine, on the usual path or in the home folder. */
    public static Bun find() throws EngineException {
        String name = windows() ? "bun.exe" : "bun";
        Stream<Path> path =
                Optional.ofNullable(System.getenv("PATH")).stream()
                        .flatMap(all -> Stream.of(all.split(File.pathSeparator, -1)))
                        .filter(folder -> !folder.isBlank())
                        .map(folder -> Path.of(folder, name));
        Path home = Path.of(System.getProperty("user.home"), ".bun", "bin", name);
        return Stream.concat(path, Stream.of(home))
                .filter(Files::isExecutable)
                .findFirst()
                .map(Bun::new)
                .orElseThrow(() -> new EngineException("bun is not installed"));
    }

    static boolean windows() {
        return System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("windows");
    }
}
