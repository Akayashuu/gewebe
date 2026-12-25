package io.github.akayashuu.marquetry.commentcheck;

enum Exit {
    SUCCESS(0),
    FINDINGS(1),
    USAGE(2),
    NO_INPUT(66),
    IO_ERROR(74);

    private final int code;

    Exit(int code) {
        this.code = code;
    }

    int code() {
        return code;
    }
}
