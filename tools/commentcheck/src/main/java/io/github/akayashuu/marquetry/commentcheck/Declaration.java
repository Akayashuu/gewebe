package io.github.akayashuu.marquetry.commentcheck;

record Declaration(String name, int start, Doc doc) {
    enum Doc {
        REQUIRED,
        ALLOWED,
        REFUSED
    }

    boolean api() {
        return doc != Doc.REFUSED;
    }
}
