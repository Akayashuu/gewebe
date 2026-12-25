package io.github.akayashuu.gewebe.commentcheck;

import java.nio.file.Path;

final class NoSourceSetException extends Exception {
    NoSourceSetException(Path root) {
        super("no file under " + root + " is in a src/<set>/java: scan the build root");
    }
}
