package io.github.akayashuu.gewebe.script;

import java.io.Serial;

final class RefusalException extends Exception {
    @Serial private static final long serialVersionUID = 1L;

    RefusalException(String problem) {
        super(problem);
    }
}
