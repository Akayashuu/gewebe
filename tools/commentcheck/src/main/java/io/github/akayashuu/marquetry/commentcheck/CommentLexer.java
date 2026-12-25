package io.github.akayashuu.marquetry.commentcheck;

import java.util.ArrayList;
import java.util.List;

final class CommentLexer {
    private static final String TEXT_BLOCK = "\"\"\"";

    private final String text;
    private final List<Comment> comments = new ArrayList<>();
    private int at;

    private CommentLexer(String text) {
        this.text = text;
    }

    static List<Comment> scan(String text) {
        CommentLexer lexer = new CommentLexer(text);
        while (lexer.at < text.length()) {
            lexer.step();
        }
        return List.copyOf(lexer.comments);
    }

    private void step() {
        if (text.startsWith(TEXT_BLOCK, at)) {
            skipTextBlock();
        } else if (text.startsWith("//", at)) {
            lineComment();
        } else if (text.startsWith("/*", at)) {
            blockComment();
        } else if (current() == '"' || current() == '\'') {
            skipQuoted(current());
        } else {
            at++;
        }
    }

    private void skipTextBlock() {
        at += TEXT_BLOCK.length();
        while (at < text.length() && !text.startsWith(TEXT_BLOCK, at)) {
            at += current() == '\\' ? 2 : 1;
        }
        at += TEXT_BLOCK.length();
    }

    private void skipQuoted(char quote) {
        at++;
        while (at < text.length() && current() != quote && current() != '\n') {
            at += current() == '\\' ? 2 : 1;
        }
        at++;
    }

    private void lineComment() {
        int newline = text.indexOf('\n', at);
        int end = newline < 0 ? text.length() : newline;
        comments.add(new Comment(Comment.Kind.LINE, at, end));
        at = end;
    }

    private void blockComment() {
        int close = text.indexOf("*/", at + 2);
        int end = close < 0 ? text.length() : close + 2;
        boolean javadoc = text.startsWith("/**", at) && !text.startsWith("/**/", at);
        comments.add(new Comment(javadoc ? Comment.Kind.JAVADOC : Comment.Kind.BLOCK, at, end));
        at = end;
    }

    private char current() {
        return text.charAt(at);
    }
}
