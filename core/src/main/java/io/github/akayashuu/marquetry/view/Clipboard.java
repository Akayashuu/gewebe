package io.github.akayashuu.marquetry.view;

/** Where words are copied to and pasted from. */
public interface Clipboard {
    /** The words copied last. */
    String read();

    /** Replaces the words copied last. */
    void write(String words);
}
