package io.github.akayashuu.marquetry.style;

/** The size of one grid column or row. */
public sealed interface Track {
    /** The size known in advance when that much space is shared. */
    double known(double space);

    /** The least space it takes when that much is shared. */
    double least(double space);

    /** Whether it grows with its content. */
    boolean open();

    /** How much it takes of what the others leave. */
    double weight();

    /** A size known in advance, or the size of the content when automatic. */
    record Sized(Length size) implements Track {
        /** As large as its content. */
        public static final Track AUTO = new Sized(Length.Linear.AUTO);

        @Override
        public double known(double space) {
            return size.within(space, 0);
        }

        @Override
        public double least(double space) {
            return size.within(space, space);
        }

        @Override
        public boolean open() {
            return size.automatic();
        }

        @Override
        public double weight() {
            return 0;
        }
    }

    /** A part of what the others leave. */
    record Part(double weight) implements Track {
        @Override
        public double known(double space) {
            return 0;
        }

        @Override
        public double least(double space) {
            return space;
        }

        @Override
        public boolean open() {
            return true;
        }
    }

    /** A size that never goes under the first distance. */
    record Between(Length smallest, Track most) implements Track {
        @Override
        public double known(double space) {
            return Math.max(smallest.within(space, 0), most.known(space));
        }

        @Override
        public double least(double space) {
            return smallest.within(space, 0);
        }

        @Override
        public boolean open() {
            return smallest.automatic() && most.open();
        }

        @Override
        public double weight() {
            return most.weight();
        }
    }
}
