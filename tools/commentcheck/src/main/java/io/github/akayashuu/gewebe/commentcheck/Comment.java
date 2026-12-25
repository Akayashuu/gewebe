package io.github.akayashuu.gewebe.commentcheck;

record Comment(Kind kind, int start, int end) {
    enum Kind {
        LINE,
        BLOCK,
        JAVADOC
    }

    String text(String source) {
        return source.substring(start, end);
    }
}
