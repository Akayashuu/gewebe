package io.github.akayashuu.marquetry.commentcheck;

import java.io.IOException;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class SourceTree {
    private static final String REPOSITORY = ".git";
    private static final Set<String> OUTPUT = Set.of("build", "out", ".gradle", ".kotlin");

    private final Path root;
    private final Path realRoot;
    private final Set<Entered> entered = new HashSet<>();
    private final Map<Path, Path> shownByReal = new HashMap<>();

    private SourceTree(Path root) throws IOException {
        this.root = root;
        this.realRoot = root.toRealPath();
    }

    static List<Path> javaFiles(Path root) throws IOException {
        SourceTree tree = new SourceTree(root);
        tree.visit(root);
        return tree.shownByReal.values().stream().sorted().toList();
    }

    private void visit(Path path) throws IOException {
        BasicFileAttributes attributes = attributes(path);
        if (attributes.isDirectory()) {
            enter(path);
        } else if (name(path).endsWith(".java")) {
            add(regular(path, attributes));
        }
    }

    private void enter(Path directory) throws IOException {
        Entered key = new Entered(directory.toRealPath(), SourceSet.progress(root, directory));
        if (!entered.add(key)) {
            return;
        }
        for (Path entry : sortedEntries(directory)) {
            if (!skipped(entry)) {
                visit(entry);
            }
        }
    }

    private boolean skipped(Path entry) {
        String name = name(entry);
        return name.equals(REPOSITORY)
                || (OUTPUT.contains(name) && !SourceSet.compilable(root, entry));
    }

    private void add(Path file) throws IOException {
        Path real = file.toRealPath();
        if (real.startsWith(realRoot)) {
            shownByReal.putIfAbsent(real, root.resolve(realRoot.relativize(real)));
        }
        shownByReal.merge(real, file, this::stricter);
    }

    private Path stricter(Path kept, Path reached) {
        return SourceSet.of(root, reached).compareTo(SourceSet.of(root, kept)) < 0 ? reached : kept;
    }

    private static List<Path> sortedEntries(Path directory) throws IOException {
        List<Path> entries = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory)) {
            for (Path entry : stream) {
                entries.add(entry);
            }
        } catch (DirectoryIteratorException broken) {
            throw broken.getCause();
        }
        entries.sort(Comparator.naturalOrder());
        return entries;
    }

    private static BasicFileAttributes attributes(Path path) throws IOException {
        try {
            return Files.readAttributes(path, BasicFileAttributes.class);
        } catch (IOException unfollowable) {
            return Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        }
    }

    private static Path regular(Path file, BasicFileAttributes attributes)
            throws FileSystemException {
        if (attributes.isSymbolicLink()) {
            throw new NoSuchFileException(file.toString());
        }
        if (!attributes.isRegularFile()) {
            throw new FileSystemException(file.toString(), null, "not a regular file");
        }
        return file;
    }

    private static String name(Path path) {
        return String.valueOf(path.getFileName());
    }

    private record Entered(Path real, SourceSet.Progress progress) {}
}
