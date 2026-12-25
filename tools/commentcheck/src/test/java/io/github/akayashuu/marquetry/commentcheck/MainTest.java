package io.github.akayashuu.marquetry.commentcheck;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MainTest {
    @TempDir private Path root;
    private final StringWriter data = new StringWriter();
    private final StringWriter diagnostics = new StringWriter();

    @Test
    void noRootIsRefusedAsUsage() {
        assertThat(Main.run(List.of(), data, diagnostics)).isEqualTo(Exit.USAGE);
        assertThat(diagnostics).hasToString("usage: commentcheck <root>...\n");
        assertThat(data.toString()).isEmpty();
    }

    @Test
    void aCleanTreeExitsWithSuccess() throws IOException {
        write("lib/src/test/java/p/ThingTest.java", "class ThingTest {}\n");

        assertThat(Main.run(List.of(root.toString()), data, diagnostics)).isEqualTo(Exit.SUCCESS);
        assertThat(data.toString()).isEmpty();
    }

    @Test
    void findingsGoToDataOnePerLine() throws IOException {
        write("lib/src/test/java/p/ThingTest.java", "class ThingTest {} // why\n");

        assertThat(Main.run(List.of(root.toString()), data, diagnostics)).isEqualTo(Exit.FINDINGS);
        assertThat(data.toString())
                .startsWith("lib/src/test/java/p/ThingTest.java:1: a // comment");
        assertThat(diagnostics.toString()).isEmpty();
    }

    @Test
    void aRootWithNoSourceSetIsUsageAndSaysScanTheBuildRoot() throws IOException {
        write("lib/src/main/java/p/Thing.java", "final class Thing {} // why\n");
        write("lib/src/main/java/p/Other.java", "final class Other {} // why\n");
        Path sources = root.resolve("lib/src/main/java");

        assertThat(Main.run(List.of(sources.toString()), data, diagnostics)).isEqualTo(Exit.USAGE);
        assertThat(diagnostics)
                .hasToString(
                        "commentcheck: no file under "
                                + sources
                                + " is in a src/<set>/java: scan the build root\n");
        assertThat(data.toString()).isEmpty();
    }

    @Test
    void aRootWithNoJavaFileIsUsage() throws IOException {
        write("lib/README.md", "# lib\n");

        assertThat(Main.run(List.of(root.toString()), data, diagnostics)).isEqualTo(Exit.USAGE);
        assertThat(diagnostics)
                .hasToString(
                        "commentcheck: no file under "
                                + root
                                + " is in a src/<set>/java: scan the build root\n");
        assertThat(data.toString()).isEmpty();
    }

    @Test
    void aSymlinkedRootIsScanned() throws IOException {
        Path link = linkToSources();

        assertThat(Main.run(List.of(link.toString()), data, diagnostics)).isEqualTo(Exit.FINDINGS);
        assertThat(data.toString())
                .startsWith("lib/src/test/java/p/ThingTest.java:1: a // comment");
    }

    @Test
    void aSymlinkedRootEndingInSlashIsScanned() throws IOException {
        Path link = linkToSources();

        assertThat(Main.run(List.of(link + "/"), data, diagnostics)).isEqualTo(Exit.FINDINGS);
        assertThat(data.toString())
                .startsWith("lib/src/test/java/p/ThingTest.java:1: a // comment");
    }

    @Test
    void aSymlinkLoopIsSkippedAndTheRestIsScanned() throws IOException {
        write("lib/src/test/java/p/ThingTest.java", "class ThingTest {} // why\n");
        Files.createSymbolicLink(root.resolve("lib/up"), Path.of(".."));

        assertThat(Main.run(List.of(root.toString()), data, diagnostics)).isEqualTo(Exit.FINDINGS);
        assertThat(data)
                .hasToString(
                        "lib/src/test/java/p/ThingTest.java:1: a // comment: the book allows"
                                + " only a one-line Javadoc on public API\n");
        assertThat(diagnostics.toString()).isEmpty();
    }

    @Test
    void anAbsentRootIsNoInputAndSaysNoSuchFile() {
        Path absent = root.resolve("absent");

        assertThat(Main.run(List.of(absent.toString()), data, diagnostics))
                .isEqualTo(Exit.NO_INPUT);
        assertThat(diagnostics).hasToString("commentcheck: no such file: " + absent + "\n");
    }

    @Test
    void aBrokenSymlinkedSourceIsNoInputAndSaysNoSuchFile() throws IOException {
        Path link = root.resolve("lib/src/test/java/p/ThingTest.java");
        Files.createDirectories(link.getParent());
        Files.createSymbolicLink(link, root.resolve("gone.java"));

        assertThat(Main.run(List.of(root.toString()), data, diagnostics)).isEqualTo(Exit.NO_INPUT);
        assertThat(diagnostics).hasToString("commentcheck: no such file: " + link + "\n");
    }

    @Test
    void aSourceThatIsNoRegularFileIsNoInputAndIsNotRead() throws IOException {
        Path link = root.resolve("lib/src/test/java/p/ZeroTest.java");
        Files.createDirectories(link.getParent());
        Files.createSymbolicLink(link, Path.of("/dev/zero"));

        assertThat(Main.run(List.of(root.toString()), data, diagnostics)).isEqualTo(Exit.NO_INPUT);
        assertThat(diagnostics).hasToString("commentcheck: not a regular file: " + link + "\n");
    }

    @Test
    void anUnreadableDirectoryIsNoInputAndSaysPermissionDenied() throws IOException {
        Path locked = Files.createDirectories(root.resolve("lib/src/test/java/p"));
        Set<PosixFilePermission> before = Files.getPosixFilePermissions(locked);
        Files.setPosixFilePermissions(locked, Set.of());
        try {
            Assumptions.assumeFalse(
                    Files.isReadable(locked),
                    "the user reads a directory without permissions, as root does");
            assertThat(Main.run(List.of(root.toString()), data, diagnostics))
                    .isEqualTo(Exit.NO_INPUT);
        } finally {
            Files.setPosixFilePermissions(locked, before);
        }
        assertThat(diagnostics).hasToString("commentcheck: permission denied: " + locked + "\n");
    }

    @Test
    void anUnwritableDataStreamIsIoErrorAndSaysSo() throws IOException {
        write("lib/src/test/java/p/ThingTest.java", "class ThingTest {} // why\n");

        assertThat(Main.run(List.of(root.toString()), new ClosedPipe(), diagnostics))
                .isEqualTo(Exit.IO_ERROR);
        assertThat(diagnostics).hasToString("commentcheck: cannot write the findings: closed\n");
    }

    private Path linkToSources() throws IOException {
        write("build-root/lib/src/test/java/p/ThingTest.java", "class ThingTest {} // why\n");
        return Files.createSymbolicLink(root.resolve("link"), root.resolve("build-root"));
    }

    private void write(String relative, String text) throws IOException {
        Path file = root.resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    private static final class ClosedPipe extends Writer {
        @Override
        public void write(char[] buffer, int offset, int length) throws IOException {
            throw new IOException("closed");
        }

        @Override
        public void flush() {}

        @Override
        public void close() {}
    }
}
