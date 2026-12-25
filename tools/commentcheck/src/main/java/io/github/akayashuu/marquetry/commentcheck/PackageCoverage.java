package io.github.akayashuu.marquetry.commentcheck;

import java.nio.file.Path;
import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;

final class PackageCoverage {
    private static final String FILE = "package-info.java";

    private PackageCoverage() {}

    static Set<Finding> missing(Path root, Collection<Path> javaFiles) {
        Set<Path> packages = new TreeSet<>();
        Set<Path> described = new TreeSet<>();
        for (Path file : javaFiles) {
            Path directory = file.toAbsolutePath().getParent();
            if (directory == null || SourceSet.of(root, directory) != SourceSet.MAIN) {
                continue;
            }
            packages.add(directory);
            if (String.valueOf(file.getFileName()).equals(FILE)) {
                described.add(directory);
            }
        }
        packages.removeAll(described);
        Set<Finding> findings = new TreeSet<>(Finding.ORDER);
        for (Path directory : packages) {
            findings.add(
                    new Finding(
                            directory.resolve(FILE),
                            1,
                            "missing: every main package carries a one-line Javadoc and"
                                    + " @NullMarked here"));
        }
        return findings;
    }
}
