package io.github.akayashuu.marquetry.commentcheck;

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
