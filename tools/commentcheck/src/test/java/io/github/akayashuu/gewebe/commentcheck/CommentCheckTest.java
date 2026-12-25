package io.github.akayashuu.gewebe.commentcheck;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class CommentCheckTest {
    private static final String OUTSIDE_SOURCE_SETS =
            "lib/scripts/Gen.java:1: under no src/<set>/java: move it into a source set, the"
                    + " rules need its set";
    private static final String LINE_COMMENT =
            "a // comment: the book allows only a one-line Javadoc on public API";
    private static final String MISSING_PACKAGE_INFO =
            "missing: every main package carries a one-line Javadoc and @NullMarked here";

    @TempDir private Path root;

    @Test
    void aMainPackageWithoutPackageInfoIsReported() throws IOException, NoSourceSetException {
        write("lib/src/main/java/p/Thing.java", "final class Thing {}\n");

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(
                        "lib/src/main/java/p/package-info.java:1: missing: every main package"
                                + " carries a one-line Javadoc and @NullMarked here");
    }

    @Test
    void aClientPackageWithoutPackageInfoIsReported() throws IOException, NoSourceSetException {
        write("mod/src/client/java/p/Screen.java", "final class Screen {}\n");

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(
                        "mod/src/client/java/p/package-info.java:1: missing: every main package"
                                + " carries a one-line Javadoc and @NullMarked here");
    }

    @Test
    void aSharedFolderIsCoveredByTheFolderItIsCompiledWith()
            throws IOException, NoSourceSetException {
        write(
                "mod/src/client/java/p/package-info.java",
                "/** Things. */\n@NullMarked\npackage p;\n");
        write("mod/src/shared/java/p/Thing.java", "final class Thing {}\n");

        assertThat(CommentCheck.run(root)).isEmpty();
    }

    @Test
    void aSharedFolderIsNotCoveredByAnotherModule() throws IOException, NoSourceSetException {
        write(
                "one/src/client/java/p/package-info.java",
                "/** Things. */\n@NullMarked\npackage p;\n");
        write("mod/src/shared/java/p/Thing.java", "final class Thing {}\n");

        assertThat(CommentCheck.run(root)).hasSize(1);
    }

    @Test
    void testPackagesNeedNoPackageInfo() throws IOException, NoSourceSetException {
        write("lib/src/test/java/p/ThingTest.java", "class ThingTest {}\n");

        assertThat(CommentCheck.run(root)).isEmpty();
    }

    @Test
    void aTestFixturesPackageWithoutPackageInfoIsReported()
            throws IOException, NoSourceSetException {
        write("lib/src/testFixtures/java/p/Things.java", "final class Things {}\n");

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(
                        "lib/src/testFixtures/java/p/package-info.java:1: missing: every main"
                                + " package carries a one-line Javadoc and @NullMarked here");
    }

    @Test
    void aDefaultPackageClassNeedsNoPackageInfo() throws IOException, NoSourceSetException {
        write("lib/src/main/java/Thing.java", "final class Thing {}\n");

        assertThat(CommentCheck.run(root)).isEmpty();
    }

    @Test
    void aFileOutsideEverySourceSetGetsOnlyTheOutsideFinding()
            throws IOException, NoSourceSetException {
        write("lib/src/test/java/p/ThingTest.java", "class ThingTest {}\n");
        write(
                "lib/scripts/Gen.java",
                "// why\nfinal class Gen {\n    /** Runs. */\n    private void run() {}\n}\n");

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(OUTSIDE_SOURCE_SETS);
    }

    @Test
    void aSymlinkedModuleIsScanned(@TempDir Path elsewhere)
            throws IOException, NoSourceSetException {
        write(elsewhere, "src/test/java/p/ThingTest.java", "class ThingTest {} // why\n");
        Files.createSymbolicLink(root.resolve("lib"), elsewhere);

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(
                        "lib/src/test/java/p/ThingTest.java:1: a // comment: the book allows"
                                + " only a one-line Javadoc on public API");
    }

    @Test
    void aFileReachedThroughTwoLinksIsReportedOnceUnderItsRealPath()
            throws IOException, NoSourceSetException {
        write("h/lib/src/test/java/p/ThingTest.java", "class ThingTest {} // why\n");
        Files.createSymbolicLink(root.resolve("h/lib2"), Path.of("lib"));
        Files.createSymbolicLink(root.resolve("h/a"), Path.of("lib"));

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(
                        "h/lib/src/test/java/p/ThingTest.java:1: a // comment: the book allows"
                                + " only a one-line Javadoc on public API");
    }

    @Test
    void testLinkToMainPackageKeepsItsPackageInfoFinding()
            throws IOException, NoSourceSetException {
        write("lib/src/main/java/p/Thing.java", "final class Thing {}\n");
        linkDirectory("a/src/test/java/p", "../../../../lib/src/main/java/p");

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(
                        "lib/src/main/java/p/package-info.java:1: missing: every main package"
                                + " carries a one-line Javadoc and @NullMarked here");
    }

    @Test
    void testLinkToMainPackageInfoKeepsItsNullMarkedFinding()
            throws IOException, NoSourceSetException {
        write("lib/src/main/java/p/package-info.java", "/** Things. */\npackage p;\n");
        linkDirectory("a/src/test/java/p", "../../../../lib/src/main/java/p");

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(
                        "lib/src/main/java/p/package-info.java:2: a package-info.java without"
                                + " @NullMarked: NullAway skips the whole package, mark it");
    }

    @Test
    void testPackageLinkedIntoMainIsJudgedAsMain() throws IOException, NoSourceSetException {
        write("lib/src/test/java/p/Thing.java", "final class Thing {}\n");
        linkDirectory("lib/src/main/java/p", "../../test/java/p");

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(
                        "lib/src/main/java/p/package-info.java:1: missing: every main package"
                                + " carries a one-line Javadoc and @NullMarked here");
    }

    @Test
    void directoryLinkOutsideEverySetToTestPackageIsJudgedAsTest()
            throws IOException, NoSourceSetException {
        write("lib/src/test/java/p/ThingTest.java", "class ThingTest {}\n");
        linkDirectory("aa", "lib/src/test/java/p");

        assertThat(CommentCheck.run(root)).isEmpty();
    }

    @Test
    void fileLinkOutsideEverySetToTestIsJudgedAsTest() throws IOException, NoSourceSetException {
        write("lib/src/test/java/p/ThingTest.java", "class ThingTest {}\n");
        Files.createDirectories(root.resolve("aa"));
        Files.createSymbolicLink(
                root.resolve("aa/ThingTest.java"),
                Path.of("../lib/src/test/java/p/ThingTest.java"));

        assertThat(CommentCheck.run(root)).isEmpty();
    }

    @Test
    void aPackageOutsideTheRootIsJudgedUnderItsMainLinkFirst(@TempDir Path elsewhere)
            throws IOException, NoSourceSetException {
        write(elsewhere, "p/Thing.java", "final class Thing {}\n");
        linkDirectory("a/src/test/java/p", elsewhere.resolve("p").toString());
        linkDirectory("b/src/main/java/p", elsewhere.resolve("p").toString());

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(
                        "b/src/main/java/p/package-info.java:1: missing: every main package"
                                + " carries a one-line Javadoc and @NullMarked here");
    }

    @Test
    void aPackageOutsideTheRootIsReportedUnderItsFirstLinkOfTheSameSet(@TempDir Path elsewhere)
            throws IOException, NoSourceSetException {
        write(elsewhere, "p/ThingTest.java", "class ThingTest {} // why\n");
        linkDirectory("b/src/test/java/p", elsewhere.resolve("p").toString());
        linkDirectory("a/src/test/java/p", elsewhere.resolve("p").toString());

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(
                        "a/src/test/java/p/ThingTest.java:1: a // comment: the book allows"
                                + " only a one-line Javadoc on public API");
    }

    @Test
    void aFileIsShownUnderTheFirstPathOfItsSetTheWalkReaches(@TempDir Path elsewhere)
            throws IOException, NoSourceSetException {
        write(elsewhere, "XTest.java", "class XTest {} // why\n");
        linkDirectory("src/test/java/a-c/L", elsewhere.toString());
        linkDirectory("src/test/java/a/L", elsewhere.toString());

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(
                        "src/test/java/a/L/XTest.java:1: a // comment: the book allows"
                                + " only a one-line Javadoc on public API");
    }

    @Test
    @Timeout(5)
    void directoryReachedThroughEveryLinkOfLongChainIsEnteredOnce()
            throws IOException, NoSourceSetException {
        write("lib/src/test/java/p/ThingTest.java", "class ThingTest {} // why\n");
        for (int level = 0; level < 20; level++) {
            Path directory = Files.createDirectories(root.resolve("chain/" + level));
            Path next = Path.of("../" + (level + 1));
            Files.createSymbolicLink(directory.resolve("left"), next);
            Files.createSymbolicLink(directory.resolve("right"), next);
        }
        linkDirectory("chain/20", "../lib");

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(
                        "lib/src/test/java/p/ThingTest.java:1: a // comment: the book allows"
                                + " only a one-line Javadoc on public API");
    }

    @Test
    void outsideTreeReachedThroughLinkNamedSrcIsJudgedInItsSet(@TempDir Path elsewhere)
            throws IOException, NoSourceSetException {
        write(elsewhere, "inner/main/java/p/Thing.java", "final class Thing {}\n");
        linkDirectory("a/lib", elsewhere.resolve("inner").toString());
        linkDirectory("b/src", elsewhere.resolve("inner").toString());

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(
                        "b/src/main/java/p/package-info.java:1: missing: every main package"
                                + " carries a one-line Javadoc and @NullMarked here");
    }

    @Test
    void outsideTreeReachedThroughLinksNamedForTwoSetsIsJudgedInBoth(@TempDir Path elsewhere)
            throws IOException, NoSourceSetException {
        write(elsewhere, "set/java/p/Thing.java", "final class Thing {}\n");
        linkDirectory("a/src/test", elsewhere.resolve("set").toString());
        linkDirectory("b/src/main", elsewhere.resolve("set").toString());

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(
                        "b/src/main/java/p/package-info.java:1: missing: every main package"
                                + " carries a one-line Javadoc and @NullMarked here");
    }

    @Test
    void cloneUnderSrcJavaDirectoryKeepsItsTestCodeAsTest()
            throws IOException, NoSourceSetException {
        Path clone = root.resolve("src/github/java/clone");
        write(clone, "lib/src/test/java/p/ThingTest.java", "class ThingTest {}\n");

        assertThat(CommentCheck.run(clone)).isEmpty();
    }

    @Test
    void testPackageNamedLikeSourceSetStaysTest() throws IOException, NoSourceSetException {
        write(
                "lib/src/test/java/com/acme/src/gen/java/things/ThingTest.java",
                "class ThingTest {}\n");

        assertThat(CommentCheck.run(root)).isEmpty();
    }

    @Test
    void aFileJavacCannotParseIsReported() throws IOException, NoSourceSetException {
        write("lib/src/test/java/p/BrokenTest.java", "class BrokenTest {\n    int count = ;\n}\n");

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .isNotEmpty()
                .allMatch(line -> line.startsWith("lib/src/test/java/p/BrokenTest.java:2: javac"));
    }

    @Test
    void aFileOfExactlyFourMebibytesIsRead() throws IOException, NoSourceSetException {
        String code = "class HugeTest {} // why";
        write(
                "lib/src/test/java/p/HugeTest.java",
                code + " ".repeat(4 * 1024 * 1024 - code.length() - 1) + "\n");

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(
                        "lib/src/test/java/p/HugeTest.java:1: a // comment: the book allows"
                                + " only a one-line Javadoc on public API");
    }

    @Test
    void aFileOverFourMebibytesIsReportedUnread() throws IOException, NoSourceSetException {
        write("lib/src/test/java/p/HugeTest.java", "class HugeTest {} // why\n");
        try (RandomAccessFile huge =
                new RandomAccessFile(
                        root.resolve("lib/src/test/java/p/HugeTest.java").toFile(), "rw")) {
            huge.setLength(4 * 1024 * 1024 + 1);
        }

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(
                        "lib/src/test/java/p/HugeTest.java:1: over 4 MiB: commentcheck does not"
                                + " read it, split it");
    }

    @Test
    void aFileThatIsNotUtf8IsReportedUnread() throws IOException, NoSourceSetException {
        Path file = root.resolve("lib/src/test/java/p/CafeTest.java");
        Files.createDirectories(file.getParent());
        Files.write(file, "class CafeTest {} // caf\u00e9\n".getBytes(StandardCharsets.ISO_8859_1));

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(
                        "lib/src/test/java/p/CafeTest.java:1: not UTF-8: the build compiles"
                                + " sources as UTF-8, save it in that encoding");
    }

    @Test
    void toolDirectoriesOutsideEverySetAreNotScanned() throws IOException, NoSourceSetException {
        write("lib/src/test/java/p/ThingTest.java", "class ThingTest {}\n");
        for (String skipped : List.of("build", "out", ".git", ".gradle", ".kotlin")) {
            write("lib/" + skipped + "/src/main/java/p/Thing.java", "final class Thing {} // x\n");
            write(skipped + "/src/main/java/p/Thing.java", "final class Thing {} // x\n");
        }

        assertThat(CommentCheck.run(root)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"build", "out"})
    void aMainPackageNamedLikeBuildOutputIsChecked(String name)
            throws IOException, NoSourceSetException {
        String directory = "lib/src/main/java/p/" + name;
        write(directory + "/Thing.java", "final class Thing {} // why\n");

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(
                        directory + "/Thing.java:1: " + LINE_COMMENT,
                        directory + "/package-info.java:1: " + MISSING_PACKAGE_INFO);
    }

    @ParameterizedTest
    @ValueSource(strings = {"build", "out"})
    void aTestPackageNamedLikeBuildOutputIsChecked(String name)
            throws IOException, NoSourceSetException {
        String directory = "lib/src/test/java/p/" + name;
        write(directory + "/ThingTest.java", "class ThingTest {} // why\n");

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(directory + "/ThingTest.java:1: " + LINE_COMMENT);
    }

    @ParameterizedTest
    @CsvSource({"'', build", "'', out", "lib/, build", "lib/, out"})
    void aSourceSetNamedLikeBuildOutputIsChecked(String project, String name)
            throws IOException, NoSourceSetException {
        String directory = project + "src/" + name + "/java/p";
        write(project + "src/test/java/p/ThingTest.java", "class ThingTest {}\n");
        write(directory + "/Leak.java", "final class Leak {} // hidden\n");

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(
                        directory + "/Leak.java:1: " + LINE_COMMENT,
                        directory + "/package-info.java:1: " + MISSING_PACKAGE_INFO);
    }

    @Test
    void theBuildOutputOfProjectNamedSrcIsNotScanned() throws IOException, NoSourceSetException {
        write("lib/src/test/java/p/ThingTest.java", "class ThingTest {}\n");
        write(
                "lib/src/build/generated/sources/annotationProcessor/java/main/p/G.java",
                "final class G {} // generated\n");

        assertThat(CommentCheck.run(root)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {".gradle", ".kotlin"})
    void aToolStateDirectoryInsideOneSetIsChecked(String name)
            throws IOException, NoSourceSetException {
        String directory = "lib/src/test/java/" + name + "/p";
        write(directory + "/ThingTest.java", "class ThingTest {} // why\n");

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root))
                .containsExactly(directory + "/ThingTest.java:1: " + LINE_COMMENT);
    }

    @ParameterizedTest
    @ValueSource(strings = {"lib/src/main/java/.git/p", "lib/src/.git/java/p"})
    void aGitDirectoryIsNotScannedEvenWhereGradleCompiles(String directory)
            throws IOException, NoSourceSetException {
        write("lib/src/test/java/p/ThingTest.java", "class ThingTest {}\n");
        write(directory + "/Thing.java", "final class Thing {} // x\n");

        assertThat(CommentCheck.run(root)).isEmpty();
    }

    @Test
    void aBrokenLinkThatIsNotJavaIsIgnored() throws IOException, NoSourceSetException {
        write("lib/src/test/java/p/ThingTest.java", "class ThingTest {}\n");
        Path bin = Files.createDirectories(root.resolve("lib/node_modules/.bin"));
        Files.createSymbolicLink(bin.resolve("x"), Path.of("../x/cli.js"));

        assertThat(CommentCheck.run(root)).isEmpty();
    }

    @Test
    void aRootNamedBuildIsScanned() throws IOException, NoSourceSetException {
        Path build = root.resolve("x/build");
        write(build, "src/test/java/p/ThingTest.java", "class ThingTest {} // why\n");

        assertThat(CommentCheck.run(build))
                .extracting(finding -> finding.render(build))
                .containsExactly(
                        "src/test/java/p/ThingTest.java:1: a // comment: the book allows"
                                + " only a one-line Javadoc on public API");
    }

    @Test
    void findingsComeInPathThenLineOrder() throws IOException, NoSourceSetException {
        write("b/src/test/java/p/BTest.java", "class BTest {} // b\n");
        write("a/src/test/java/p/ATest.java", "// a\nclass ATest {} // a\n");

        assertThat(CommentCheck.run(root))
                .extracting(finding -> finding.render(root).replaceFirst(": .*", ""))
                .containsExactly(
                        "a/src/test/java/p/ATest.java:1",
                        "a/src/test/java/p/ATest.java:2",
                        "b/src/test/java/p/BTest.java:1");
    }

    private void write(String relative, String text) throws IOException {
        write(root, relative, text);
    }

    private void linkDirectory(String relative, String target) throws IOException {
        Path link = root.resolve(relative);
        Files.createDirectories(link.getParent());
        Files.createSymbolicLink(link, Path.of(target));
    }

    private static void write(Path base, String relative, String text) throws IOException {
        Path file = base.resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }
}
