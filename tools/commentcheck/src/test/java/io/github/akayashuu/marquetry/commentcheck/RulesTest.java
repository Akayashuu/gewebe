package io.github.akayashuu.marquetry.commentcheck;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class RulesTest {
    private static final Path ROOT = Path.of("/r");
    private static final Path MAIN = Path.of("/r/lib/src/main/java/p/Thing.java");
    private static final Path TEST = Path.of("/r/lib/src/test/java/p/ThingTest.java");

    @Test
    void aLineCommentIsRefused() throws IOException, RejectedSourceException {
        assertThat(messages(MAIN, "class Thing {\n    int x; // the count\n}\n"))
                .containsExactly(
                        "2: a // comment: the book allows only a one-line Javadoc on public API");
    }

    @Test
    void aBlockCommentIsRefused() throws IOException, RejectedSourceException {
        assertThat(messages(MAIN, "/* header */\nclass Thing {}\n"))
                .singleElement()
                .asString()
                .startsWith("1: a /* */ comment");
    }

    @Test
    void commentMarkersInsideLiteralsAreText() throws IOException, RejectedSourceException {
        String source =
                """
                class Thing {
                    String url = "https://example.org/*x*/";
                    char slash = '/';
                    String block = \"""
                        // not a comment
                        \""";
                }
                """;

        assertThat(messages(MAIN, source)).isEmpty();
    }

    @Test
    void aOneLineJavadocOnPublicApiPasses() throws IOException, RejectedSourceException {
        String source =
                """
                /** A thing. */
                public final class Thing {
                    /** Counts. */
                    @Deprecated
                    public int count() {
                        return 0;
                    }

                    @Override
                    public String toString() {
                        return "";
                    }
                }
                """;

        assertThat(messages(MAIN, source)).isEmpty();
    }

    @Test
    void publicApiWithoutJavadocIsReported() throws IOException, RejectedSourceException {
        String source =
                """
                public final class Thing {
                    public int count() {
                        return 0;
                    }
                }
                """;

        assertThat(messages(MAIN, source))
                .containsExactly(
                        "1: public type Thing has no one-line Javadoc",
                        "2: public method count has no one-line Javadoc");
    }

    @Test
    void aJavadocOverSeveralLinesIsRefused() throws IOException, RejectedSourceException {
        String source = "/**\n * A thing.\n */\npublic final class Thing {}\n";

        assertThat(messages(MAIN, source))
                .containsExactly("1: a Javadoc over several lines: keep it to one");
    }

    @Test
    void javadocOnPackagePrivateTypeIsRefused() throws IOException, RejectedSourceException {
        assertThat(messages(MAIN, "/** A thing. */\nfinal class Thing {}\n"))
                .containsExactly("1: a Javadoc on type Thing, which is not public API");
    }

    @Test
    void publicMemberOfPackagePrivateTypeIsNotApi() throws IOException, RejectedSourceException {
        String source = "final class Thing {\n    /** Counts. */\n    public int count;\n}\n";

        assertThat(messages(MAIN, source))
                .containsExactly("2: a Javadoc on field count, which is not public API");
    }

    @Test
    void interfaceMembersArePublicApi() throws IOException, RejectedSourceException {
        String source =
                """
                /** Shapes. */
                public sealed interface Shape {
                    /** A circle. */
                    record Circle(int radius) implements Shape {}

                    record Square(int side) implements Shape {}
                }
                """;

        assertThat(messages(MAIN, source))
                .containsExactly("6: public type Square has no one-line Javadoc");
    }

    @Test
    void aJavadocAboveNothingIsRefused() throws IOException, RejectedSourceException {
        String source = "/** A thing. */\n\n/** Twice. */\npublic final class Thing {}\n";

        assertThat(messages(MAIN, source)).containsExactly("1: a Javadoc above no declaration");
    }

    @Test
    void aBlankLineDetachesTheJavadoc() throws IOException, RejectedSourceException {
        String source = "/** A thing. */\n\npublic final class Thing {}\n";

        assertThat(messages(MAIN, source))
                .containsExactly(
                        "1: a blank line between the Javadoc and type Thing",
                        "3: public type Thing has no one-line Javadoc");
    }

    @Test
    void testCodeCarriesNoJavadoc() throws IOException, RejectedSourceException {
        assertThat(messages(TEST, "/** Checks things. */\nclass ThingTest {}\n"))
                .containsExactly("1: a Javadoc in test code: the test name says what it checks");
    }

    @Test
    void aPackageInfoNeedsItsJavadoc() throws IOException, RejectedSourceException {
        Path packageInfo = MAIN.resolveSibling("package-info.java");

        assertThat(messages(packageInfo, "@NullMarked\npackage p;\n"))
                .containsExactly("1: public package p has no one-line Javadoc");
        assertThat(messages(packageInfo, "/** Things. */\n@NullMarked\npackage p;\n")).isEmpty();
    }

    @Test
    void aMainPackageInfoWithoutNullMarkedIsRefused() throws IOException, RejectedSourceException {
        Path packageInfo = MAIN.resolveSibling("package-info.java");

        assertThat(messages(packageInfo, "/** Things. */\n@Deprecated\npackage p;\n"))
                .containsExactly(
                        "2: a package-info.java without @NullMarked: NullAway skips the whole"
                                + " package, mark it");
    }

    @Test
    void aClientPackageInfoWithoutNullMarkedIsRefused()
            throws IOException, RejectedSourceException {
        Path packageInfo = Path.of("/r/mod/src/client/java/p/package-info.java");

        assertThat(messages(packageInfo, "/** Things. */\n@Deprecated\npackage p;\n"))
                .containsExactly(
                        "2: a package-info.java without @NullMarked: NullAway skips the whole"
                                + " package, mark it");
    }

    @Test
    void aTestFixturesPackageInfoWithoutNullMarkedIsRefused()
            throws IOException, RejectedSourceException {
        Path packageInfo = Path.of("/r/lib/src/testFixtures/java/p/package-info.java");

        assertThat(messages(packageInfo, "/** Things. */\n@Deprecated\npackage p;\n"))
                .containsExactly(
                        "2: a package-info.java without @NullMarked: NullAway skips the whole"
                                + " package, mark it");
    }

    @Test
    void aTestPackageInfoNeedsNoNullMarked() throws IOException, RejectedSourceException {
        Path packageInfo = TEST.resolveSibling("package-info.java");

        assertThat(messages(packageInfo, "@Deprecated\npackage p;\n"))
                .noneMatch(message -> message.contains("without @NullMarked"));
    }

    @Test
    void testPackageInfoUnderCloneInsideSrcMainJavaNeedsNoNullMarked()
            throws IOException, RejectedSourceException {
        Path clone = Path.of("/home/src/main/java/clone");
        Path packageInfo = clone.resolve("lib/src/test/java/p/package-info.java");

        assertThat(messages(clone, packageInfo, "@Deprecated\npackage p;\n"))
                .noneMatch(message -> message.contains("without @NullMarked"));
    }

    @Test
    void aRelativeMainPackageInfoWithoutNullMarkedIsRefused()
            throws IOException, RejectedSourceException {
        Path packageInfo = Path.of("src/main/java/p/package-info.java");

        assertThat(messages(Path.of(""), packageInfo, "/** Things. */\n@Deprecated\npackage p;\n"))
                .containsExactly(
                        "2: a package-info.java without @NullMarked: NullAway skips the whole"
                                + " package, mark it");
    }

    @Test
    void aMainPackageInfoWithNullMarkedPasses() throws IOException, RejectedSourceException {
        Path packageInfo = MAIN.resolveSibling("package-info.java");

        String simple = "/** Things. */\n@NullMarked\npackage p;\n";
        String qualified =
                """
                /** Things. */
                @org.jspecify.annotations.NullMarked
                package p;
                """;
        String among = "/** Things. */\n@Deprecated\n@NullMarked\npackage p;\n";

        assertThat(messages(packageInfo, simple)).isEmpty();
        assertThat(messages(packageInfo, qualified)).isEmpty();
        assertThat(messages(packageInfo, among)).isEmpty();
    }

    @Test
    void aSuppressWarningsIsRefusedWhateverItsValue() throws IOException, RejectedSourceException {
        String source =
                """
                final class Thing {
                    private static final String NULL_AWAY = "NullAway";

                    @SuppressWarnings("NullAway")
                    void literal() {}

                    @SuppressWarnings(NULL_AWAY)
                    void constant() {}

                    @SuppressWarnings("Null" + "Away")
                    void concatenated() {}

                    @java.lang.SuppressWarnings({"rawtypes"})
                    void qualified() {}
                }
                """;

        assertThat(messages(MAIN, source))
                .extracting(message -> message.replaceFirst(": .*", ""))
                .containsExactly("4", "7", "10", "13");
        assertThat(messages(MAIN, source))
                .allMatch(message -> message.contains("@SuppressWarnings silences a check"));
    }

    @Test
    void aNullUnmarkedIsRefused() throws IOException, RejectedSourceException {
        String source =
                """
                final class Thing {
                    @NullUnmarked
                    String unmarked() {
                        return null;
                    }

                    @org.jspecify.annotations.NullUnmarked
                    String qualified() {
                        return null;
                    }
                }
                """;

        assertThat(messages(MAIN, source))
                .extracting(message -> message.replaceFirst(": .*", ""))
                .containsExactly("2", "7");
        assertThat(messages(MAIN, source))
                .allMatch(message -> message.contains("@NullUnmarked turns NullAway off"));
    }

    @Test
    void aSuppressWarningsOnLocalVariableIsRefused() throws IOException, RejectedSourceException {
        String source =
                """
                final class Thing {
                    int count() {
                        @SuppressWarnings("unused")
                        int unused = 0;
                        return 1;
                    }
                }
                """;

        assertThat(lines(MAIN, source, "@SuppressWarnings")).containsExactly("3");
    }

    @Test
    void aSuppressWarningsInsideAnonymousClassIsRefused()
            throws IOException, RejectedSourceException {
        String source =
                """
                final class Thing {
                    Runnable task() {
                        return new Runnable() {
                            @Override
                            @SuppressWarnings("NullAway")
                            public void run() {}
                        };
                    }
                }
                """;

        assertThat(lines(MAIN, source, "@SuppressWarnings")).containsExactly("5");
    }

    @Test
    void aSuppressWarningsOnFieldIsRefused() throws IOException, RejectedSourceException {
        String source =
                """
                final class Thing {
                    @SuppressWarnings("NullAway")
                    private String name = "";
                }
                """;

        assertThat(lines(MAIN, source, "@SuppressWarnings")).containsExactly("2");
    }

    @Test
    void aSuppressWarningsOnParameterIsRefused() throws IOException, RejectedSourceException {
        String source =
                """
                final class Thing {
                    int size(@SuppressWarnings("NullAway") String text) {
                        return text.length();
                    }
                }
                """;

        assertThat(lines(MAIN, source, "@SuppressWarnings")).containsExactly("2");
    }

    @Test
    void aNullUnmarkedOnPackageIsRefused() throws IOException, RejectedSourceException {
        Path packageInfo = MAIN.resolveSibling("package-info.java");
        String source = "/** Things. */\n@NullMarked\n@NullUnmarked\npackage p;\n";

        assertThat(lines(packageInfo, source, "@NullUnmarked turns NullAway off"))
                .containsExactly("3");
    }

    private static List<String> lines(Path path, String source, String refusal)
            throws IOException, RejectedSourceException {
        return messages(path, source).stream()
                .filter(message -> message.contains(refusal))
                .map(message -> message.replaceFirst(": .*", ""))
                .toList();
    }

    private static List<String> messages(Path path, String source)
            throws IOException, RejectedSourceException {
        return messages(ROOT, path, source);
    }

    private static List<String> messages(Path root, Path path, String source)
            throws IOException, RejectedSourceException {
        return Rules.check(root, JavaSource.of(path, source)).stream()
                .map(finding -> finding.line() + ": " + finding.message())
                .toList();
    }
}
