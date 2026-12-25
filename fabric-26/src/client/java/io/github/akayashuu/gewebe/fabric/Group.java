package io.github.akayashuu.gewebe.fabric;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.paint.Outline;
import io.github.akayashuu.gewebe.style.Colour;
import org.joml.Vector2f;

sealed interface Group {
    Colour SEEN = Colour.unpacked(0xFFFFFFFF);
    Group CUT = new Cut();

    record Cut() implements Group {}

    record Laid(Sheet sheet, Shape shape) implements Group {}

    sealed interface Shape {}

    record Straight(Box box, double opacity) implements Shape {}

    record Curved(Outline outline) implements Shape {}

    record Lens(Vertices vertices, double width, double height) {
        private static final int OPAQUE = 255;
        private static final int EACH = 0x01010101;

        void add(Vector2f place, Colour colour) {
            add(place, colour.alpha());
        }

        void rectangle(Box box, double opacity) {
            int alpha = (int) Math.round(OPAQUE * opacity);
            add(new Vector2f((float) box.x(), (float) box.y()), alpha);
            add(new Vector2f((float) box.x(), (float) box.bottom()), alpha);
            add(new Vector2f((float) box.right(), (float) box.bottom()), alpha);
            add(new Vector2f((float) box.right(), (float) box.y()), alpha);
        }

        private void add(Vector2f place, int alpha) {
            Vector2f source =
                    new Vector2f((float) (place.x / width), (float) (1 - place.y / height));
            vertices.add(place, source, alpha * EACH);
        }
    }
}
