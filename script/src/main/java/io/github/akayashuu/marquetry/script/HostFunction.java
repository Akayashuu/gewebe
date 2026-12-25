package io.github.akayashuu.marquetry.script;

import java.util.List;

/** Something the program does when a script asks. */
@FunctionalInterface
public interface HostFunction {
    /** Answers a script. */
    Json answer(List<Json> given);
}
