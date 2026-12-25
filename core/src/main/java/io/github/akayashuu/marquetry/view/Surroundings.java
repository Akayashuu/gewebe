package io.github.akayashuu.marquetry.view;

import io.github.akayashuu.marquetry.layout.Measures;

/** What a view needs from the place it is shown in. */
public record Surroundings(Measures measures, Clipboard clipboard) {
    private static final class Memory implements Clipboard {
        private String words = "";

        @Override
        public String read() {
            return words;
        }

        @Override
        public void write(String written) {
            words = written;
        }
    }

    /** Surroundings where copied words stay inside the view. */
    public static Surroundings alone(Measures measures) {
        return new Surroundings(measures, new Memory());
    }
}
