package io.github.akayashuu.marquetry.script;

import java.io.Serial;

/** Scripts cannot run, or no longer can. */
public final class EngineException extends Exception {
    @Serial private static final long serialVersionUID = 1L;

    EngineException(String problem) {
        super(problem);
    }

    EngineException(String problem, Throwable cause) {
        super(problem, cause);
    }
}
