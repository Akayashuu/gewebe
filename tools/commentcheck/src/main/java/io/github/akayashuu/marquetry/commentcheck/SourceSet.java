package io.github.akayashuu.marquetry.commentcheck;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

enum SourceSet {
    MAIN,
    TEST,
    OTHER;

    private static final String SOURCES = "src";
    private static final String TESTS = "test";
    private static final String LANGUAGE = "java";
    private static final String NEUTRAL = "";

    static SourceSet of(Path root, Path path) {
        Path relative = relative(root, path);
        return setWithin(relative, relative.getNameCount() - 1);
    }

    static boolean compilable(Path root, Path directory) {
        Path relative = relative(root, directory);
        int count = relative.getNameCount();
        return setWithin(relative, count - 1) != OTHER
                || (namesSet(relative, count) && Files.isDirectory(directory.resolve(LANGUAGE)));
    }

    private static boolean namesSet(Path relative, int count) {
        return count > 1 && name(relative, count - 2).equals(SOURCES);
    }

    static Progress progress(Path root, Path directory) {
        Path relative = relative(root, directory);
        int count = relative.getNameCount();
        SourceSet settled = setWithin(relative, count);
        if (settled != OTHER) {
            return new Progress(settled, List.of());
        }
        return new Progress(OTHER, List.of(role(relative, count - 2), role(relative, count - 1)));
    }

    private static SourceSet setWithin(Path relative, int end) {
        for (int index = 0; index + 2 < end; index++) {
            if (name(relative, index).equals(SOURCES)
                    && name(relative, index + 2).equals(LANGUAGE)) {
                return named(name(relative, index + 1));
            }
        }
        return OTHER;
    }

    private static String role(Path relative, int index) {
        if (index < 0) {
            return NEUTRAL;
        }
        String name = name(relative, index);
        return name.equals(SOURCES) || name.equals(TESTS) ? name : NEUTRAL;
    }

    private static SourceSet named(String set) {
        return set.equals(TESTS) ? TEST : MAIN;
    }

    private static Path relative(Path root, Path path) {
        return root.toAbsolutePath().relativize(path.toAbsolutePath());
    }

    private static String name(Path path, int index) {
        return path.getName(index).toString();
    }

    record Progress(SourceSet settled, List<String> trail) {}
}
