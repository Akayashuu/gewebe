package io.github.akayashuu.marquetry.commentcheck;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

final class CommentCheck {
    private CommentCheck() {}

    static Set<Finding> run(Path root) throws IOException, NoSourceSetException {
        Path scanned = root.toAbsolutePath();
        List<Path> files = SourceTree.javaFiles(scanned);
        if (files.stream().allMatch(file -> outside(scanned, file))) {
            throw new NoSourceSetException(scanned);
        }
        Set<Finding> findings = new TreeSet<>(Finding.ORDER);
        for (Path file : files) {
            findings.addAll(check(scanned, file));
        }
        findings.addAll(PackageCoverage.missing(scanned, files));
        return findings;
    }

    private static List<Finding> check(Path root, Path file) throws IOException {
        if (outside(root, file)) {
            return List.of(Rules.outsideSourceSets(file));
        }
        try {
            return Rules.check(root, JavaSource.read(file));
        } catch (RejectedSourceException rejected) {
            return rejected.findings();
        }
    }

    private static boolean outside(Path root, Path file) {
        return SourceSet.of(root, file) == SourceSet.OTHER;
    }
}
