package io.github.akayashuu.gewebe.commentcheck;

import java.nio.file.Path;
import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;

final class PackageCoverage {
    private static final String FILE = "package-info.java";
    private static final String SHARED = "shared";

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
        packages.removeIf(directory -> compiledWithAny(described, directory));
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

    private static boolean compiledWithAny(Set<Path> described, Path directory) {
        return described.stream().anyMatch(other -> compiledWith(other, directory));
    }

    private static boolean compiledWith(Path described, Path directory) {
        int count = directory.getNameCount();
        if (described.getNameCount() != count) {
            return false;
        }
        for (int index = 0; index < count; index++) {
            boolean same = directory.getName(index).equals(described.getName(index));
            if (!same && !directory.getName(index).toString().equals(SHARED)) {
                return false;
            }
        }
        return true;
    }
}
