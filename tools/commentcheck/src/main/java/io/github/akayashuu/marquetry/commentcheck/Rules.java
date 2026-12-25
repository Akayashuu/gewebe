package io.github.akayashuu.marquetry.commentcheck;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class Rules {
    private static final String ALLOWED = "the book allows only a one-line Javadoc on public API";
    private static final String FIX =
            "fix the code, or exclude the check by path in the build, see the java-book";
    private static final String UNMARKED_PACKAGE =
            "a package-info.java without @NullMarked: NullAway skips the whole package, mark it";
    private static final String OUTSIDE_SOURCE_SETS =
            "under no src/<set>/java: move it into a source set, the rules need its set";
    private static final Map<String, String> SILENCERS =
            Map.of(
                    "SuppressWarnings", "@SuppressWarnings silences a check in the source: " + FIX,
                    "NullUnmarked", "@NullUnmarked turns NullAway off in the source: " + FIX);

    private final JavaSource source;
    private final SourceSet set;
    private final List<Finding> findings = new ArrayList<>();
    private final Set<Declaration> documented = new HashSet<>();

    private Rules(JavaSource source, SourceSet set) {
        this.source = source;
        this.set = set;
    }

    static List<Finding> check(Path root, JavaSource source) {
        Rules rules = new Rules(source, SourceSet.of(root, source.path()));
        for (Comment comment : CommentLexer.scan(source.text())) {
            rules.comment(comment);
        }
        rules.undocumented();
        rules.silencers();
        rules.nullMarked();
        return List.copyOf(rules.findings);
    }

    static Finding outsideSourceSets(Path file) {
        return new Finding(file, 1, OUTSIDE_SOURCE_SETS);
    }

    private void comment(Comment comment) {
        int line = source.line(comment.start());
        switch (comment.kind()) {
            case LINE -> add(line, "a // comment: " + ALLOWED);
            case BLOCK -> add(line, "a /* */ comment: " + ALLOWED);
            case JAVADOC -> javadoc(comment, line);
        }
    }

    private void javadoc(Comment comment, int line) {
        if (set == SourceSet.TEST) {
            add(line, "a Javadoc in test code: the test name says what it checks");
            return;
        }
        if (comment.text(source.text()).contains("\n")) {
            add(line, "a Javadoc over several lines: keep it to one");
        }
        Declaration target = source.declarationAt(nextToken(comment.end()));
        if (target == null) {
            add(line, "a Javadoc above no declaration");
        } else if (!target.api()) {
            add(line, "a Javadoc on " + target.name() + ", which is not public API");
        } else if (source.line(target.start()) > source.line(comment.end()) + 1) {
            add(line, "a blank line between the Javadoc and " + target.name());
        } else {
            documented.add(target);
        }
    }

    private void undocumented() {
        for (Declaration declaration : source.declarations()) {
            if (declaration.doc() == Declaration.Doc.REQUIRED
                    && !documented.contains(declaration)) {
                int line = source.line(declaration.start());
                add(line, "public " + declaration.name() + " has no one-line Javadoc");
            }
        }
    }

    private void silencers() {
        for (AnnotationUse annotation : source.annotations()) {
            String refusal = SILENCERS.get(annotation.simpleName());
            if (refusal != null) {
                add(source.line(annotation.start()), refusal);
            }
        }
    }

    private void nullMarked() {
        boolean mainPackageInfo = source.packageInfo() && set == SourceSet.MAIN;
        if (mainPackageInfo && !source.packageAnnotatedWith("NullMarked")) {
            add(source.packageLine(), UNMARKED_PACKAGE);
        }
    }

    private int nextToken(int offset) {
        String text = source.text();
        int at = offset;
        while (at < text.length() && Character.isWhitespace(text.charAt(at))) {
            at++;
        }
        return at;
    }

    private void add(int line, String message) {
        findings.add(new Finding(source.path(), line, message));
    }
}
