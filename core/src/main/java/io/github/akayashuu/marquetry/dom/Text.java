package io.github.akayashuu.marquetry.dom;

import java.util.Optional;
import org.jspecify.annotations.Nullable;

/** Words written directly inside an element; changing them refreshes the interface. */
public final class Text implements Node {
    private String words;
    private @Nullable Element parent;

    private Text(String words) {
        this.words = words;
    }

    /** Words taken as they are, tags included. */
    public static Text of(String words) {
        return new Text(words);
    }

    @Override
    public String words() {
        return words;
    }

    /** Replaces the words. */
    public void write(String written) {
        if (!words.equals(written)) {
            words = written;
            parent().ifPresent(Element::touch);
        }
    }

    @Override
    public Optional<Element> parent() {
        return Optional.ofNullable(parent);
    }

    @Override
    public void detach() {
        parent().ifPresent(former -> former.drop(this));
    }

    @Override
    public Text copy() {
        return new Text(words);
    }

    void belong(@Nullable Element element) {
        parent = element;
    }
}
