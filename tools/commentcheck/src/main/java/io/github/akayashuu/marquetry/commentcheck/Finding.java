package io.github.akayashuu.marquetry.commentcheck;

import java.nio.file.Path;
import java.util.Comparator;

record Finding(Path file, int line, String message) {
    static final Comparator<Finding> ORDER =
            Comparator.comparing(Finding::file)
                    .thenComparingInt(Finding::line)
                    .thenComparing(Finding::message);

    String render(Path root) {
        return "%s:%d: %s".formatted(root.relativize(file), line, message);
    }
}
