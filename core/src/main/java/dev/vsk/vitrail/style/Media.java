package dev.vsk.vitrail.style;

import dev.vsk.vitrail.geometry.Size;
import dev.vsk.vitrail.source.Cursor;
import dev.vsk.vitrail.source.SyntaxException;

record Media(double narrowest, double widest) {
    static final Media ANY = new Media(0, Double.POSITIVE_INFINITY);

    static Media read(Cursor cursor) throws SyntaxException {
        Media media = ANY;
        do {
            cursor.skipBlanks();
            cursor.expect("(");
            String side = cursor.name();
            cursor.expect(":");
            cursor.skipBlanks();
            double width = Lengths.number(cursor);
            cursor.expect("px)");
            cursor.skipBlanks();
            media =
                    switch (side) {
                        case "min-width" -> new Media(width, media.widest);
                        case "max-width" -> new Media(media.narrowest, width);
                        default -> throw cursor.fault("expected min-width or max-width");
                    };
        } while (cursor.take("and"));
        cursor.expect("{");
        return media;
    }

    boolean fits(Size viewport) {
        return viewport.width() >= narrowest && viewport.width() <= widest;
    }
}
