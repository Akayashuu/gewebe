package io.github.akayashuu.marquetry.view;

/** Something a screen can show: a view alone, or a view with what moves it. */
public interface Stage extends AutoCloseable {
    /** The view to draw and to hand the pointer and the keyboard to. */
    View view();

    /** Lets time pass. */
    void advance(double milliseconds);

    @Override
    void close();
}
