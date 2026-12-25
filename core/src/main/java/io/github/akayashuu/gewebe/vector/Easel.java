package io.github.akayashuu.gewebe.vector;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Size;
import java.util.ArrayList;
import java.util.List;

/** What scripts drew, drawn again whenever the screen gets denser. */
public final class Easel {
    private static final int MOST_KEPT = 20_000;
    private static final int MOST_LAYERS = 64;
    private static final int LARGEST = 4096;

    /** Something drawn. */
    @FunctionalInterface
    public interface Stroke {
        /** Draws it. */
        void on(Surface surface);
    }

    /** The layers strokes are drawn on. */
    public static final class Surface {
        private final Size size;
        private final double scale;
        private final List<Layer> layers = new ArrayList<>();
        private Board board;

        private Surface(Size size, double density) {
            this.size = size;
            double most = Math.max(size.width(), size.height()) * density;
            this.scale = density * Math.min(1, LARGEST / Math.max(1, most));
            this.board = next();
        }

        /** How many pixels one unit covers. */
        public double scale() {
            return scale;
        }

        /** Where shapes go now. */
        public Board board() {
            boolean covered = !(layers.getLast() instanceof Layer.Pixels);
            if (covered && layers.size() < MOST_LAYERS) {
                board = next();
            }
            return board;
        }

        /** Every layer that holds pixels, from the back to the front. */
        public List<Board> boards() {
            List<Board> boards = new ArrayList<>();
            for (Layer layer : layers) {
                if (layer instanceof Layer.Pixels pixels) {
                    boards.add(new Board(pixels.sprite()));
                }
            }
            return boards;
        }

        /** Puts words or an image over the rest. */
        public void add(Layer layer) {
            layers.add(layer);
        }

        /** Takes away the words that start in this box and the images inside it. */
        public void wipe(Box box) {
            layers.removeIf(layer ->
                    switch (layer) {
                        case Layer.Words words ->
                                box.contains(words.look().matrix().apply(words.start()));
                        case Layer.Image image -> {
                            Box seen = image.look().matrix().around(image.seen());
                            yield box.shared(seen).equals(seen);
                        }
                        default -> false;
                    });
        }

        /** Everything drawn as pixels, on one sprite. */
        public Sprite flat() {
            List<Board> boards = boards();
            Sprite first = boards.getFirst().sprite();
            Board whole = new Board(new Sprite(first.width(), first.height()));
            for (Board one : boards) {
                whole.merge(one.sprite(), Board.Look.plain(Shade.even(0), 1));
            }
            return whole.sprite();
        }

        private void clear() {
            layers.subList(1, layers.size()).clear();
            board = boards().getFirst();
            board.clear();
        }

        private Board next() {
            Sprite sprite =
                    new Sprite(
                            Math.max(1, (int) Math.ceil(size.width() * scale)),
                            Math.max(1, (int) Math.ceil(size.height() * scale)));
            layers.add(new Layer.Pixels(sprite));
            return new Board(sprite);
        }
    }

    private final List<Stroke> strokes = new ArrayList<>();
    private Size size;
    private Surface surface;
    private double density;
    private int done;
    private int dropped;

    /** An empty easel of this size. */
    public Easel(Size size) {
        this.size = size;
        this.surface = new Surface(size, 1);
        this.density = 1;
    }

    /** The size it was given. */
    public Size size() {
        return size;
    }

    /** Clears everything and takes another size. */
    public void size(Size wanted) {
        size = wanted;
        surface = new Surface(size, density);
        clear();
    }

    /** Clears everything. */
    public void clear() {
        strokes.clear();
        done = 0;
        dropped = 0;
        surface.clear();
    }

    /** Draws something more. */
    public void add(Stroke stroke) {
        strokes.add(stroke);
        if (strokes.size() > MOST_KEPT) {
            finish();
            dropped += strokes.size();
            strokes.clear();
            done = 0;
        }
    }

    /** Everything drawn, for the last screen it was drawn on. */
    public Surface seen() {
        finish();
        return surface;
    }

    /** Everything drawn, from the back to the front, for a screen this dense. */
    public Surface seen(double wanted) {
        if (wanted != density && dropped == 0) {
            density = wanted;
            surface = new Surface(size, wanted);
            done = 0;
        }
        finish();
        return surface;
    }

    /** The layers for a screen this dense. */
    public List<Layer> layers(double wanted) {
        return List.copyOf(seen(wanted).layers);
    }

    private void finish() {
        while (done < strokes.size()) {
            strokes.get(done).on(surface);
            done++;
        }
    }
}
