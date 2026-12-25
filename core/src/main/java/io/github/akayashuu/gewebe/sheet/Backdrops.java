package io.github.akayashuu.gewebe.sheet;

import io.github.akayashuu.gewebe.source.Cursor;
import io.github.akayashuu.gewebe.source.SyntaxException;
import io.github.akayashuu.gewebe.style.Keyword;
import io.github.akayashuu.gewebe.style.Length;
import io.github.akayashuu.gewebe.style.Many;
import io.github.akayashuu.gewebe.style.Pair;
import io.github.akayashuu.gewebe.style.Picture;
import io.github.akayashuu.gewebe.style.Property;
import io.github.akayashuu.gewebe.style.Value;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class Backdrops {
    private static final String NOTHING = "none";
    private static final String MIDDLE = "center";
    private static final Set<String> ACROSS = Set.of("left", "right");
    private static final Set<String> DOWN = Set.of("top", "bottom");
    private static final Set<String> FAR = Set.of("right", "bottom");
    private static final Set<String> REPEATS =
            Set.of("repeat", "no-repeat", "repeat-x", "repeat-y", "space", "round");
    private static final Set<String> IGNORED =
            Set.of("scroll", "fixed", "local", "border-box", "padding-box", "content-box");

    private interface Reader {
        Value read(String written) throws SyntaxException;
    }

    private Backdrops() {}

    static Value images(Cursor cursor, Scale scale) throws SyntaxException {
        return each(cursor, written -> image(Cursor.over(written), scale));
    }

    static Value sizes(Cursor cursor, Scale scale) throws SyntaxException {
        return each(
                cursor,
                written -> {
                    if (written.equals("cover") || written.equals("contain")) {
                        return Keyword.named(written).orElseThrow();
                    }
                    List<String> parts = Shorthand.parts(written);
                    Length across = Lengths.read(Cursor.over(parts.getFirst()), scale);
                    return new Pair(
                            across,
                            parts.size() > 1
                                    ? Lengths.read(Cursor.over(parts.get(1)), scale)
                                    : Length.Linear.AUTO);
                });
    }

    static Value places(Cursor cursor, Scale scale) throws SyntaxException {
        return each(cursor, written -> place(Shorthand.parts(written), scale));
    }

    static Value repeats(Cursor cursor) throws SyntaxException {
        return each(
                cursor,
                written -> {
                    List<String> parts = Shorthand.parts(written);
                    if (parts.size() < 2 || parts.getFirst().equals(parts.get(1))) {
                        return repeat(cursor, parts.getFirst());
                    }
                    boolean across = !parts.getFirst().equals("no-repeat");
                    return across ? Keyword.REPEAT_X : Keyword.REPEAT_Y;
                });
    }

    static Pair place(List<String> parts, Scale scale) throws SyntaxException {
        boolean swapped = DOWN.contains(parts.getFirst()) || ACROSS.contains(parts.getLast());
        List<Length> found = new ArrayList<>();
        int at = 0;
        while (at < parts.size()) {
            String part = parts.get(at);
            at++;
            if (parts.size() > 2 && side(part) && numbered(parts, at)) {
                Length away = Lengths.read(Cursor.over(parts.get(at)), scale);
                found.add(FAR.contains(part) ? new Length.Linear(0, 1).plus(away.times(-1)) : away);
                at++;
            } else {
                found.add(side(part) || part.equals(MIDDLE) ? share(part) : read(part, scale));
            }
        }
        found.add(new Length.Linear(0, 1.0 / 2));
        Length second = found.get(1);
        return swapped ? new Pair(second, found.getFirst()) : new Pair(found.getFirst(), second);
    }

    private static boolean side(String part) {
        return ACROSS.contains(part) || DOWN.contains(part);
    }

    private static boolean numbered(List<String> parts, int at) {
        return at < parts.size() && Character.isDigit(parts.get(at).charAt(0));
    }

    static Map<Property, String> expand(String written) {
        List<String> images = new ArrayList<>();
        List<String> sizes = new ArrayList<>();
        List<String> places = new ArrayList<>();
        List<String> repeats = new ArrayList<>();
        String colour = "transparent";
        for (String layer : split(written)) {
            Layer read = new Layer(Shorthand.parts(layer));
            images.add(read.image);
            sizes.add(read.size.isEmpty() ? "auto" : String.join(" ", read.size));
            places.add(read.place.isEmpty() ? "0% 0%" : String.join(" ", read.place));
            repeats.add(read.repeat);
            colour = read.colour.isEmpty() ? colour : read.colour;
        }
        Map<Property, String> all = new EnumMap<>(Property.class);
        all.put(Property.BACKGROUND_COLOR, colour);
        all.put(Property.BACKGROUND_IMAGE, String.join(",", images));
        all.put(Property.BACKGROUND_SIZE, String.join(",", sizes));
        all.put(Property.BACKGROUND_POSITION, String.join(",", places));
        all.put(Property.BACKGROUND_REPEAT, String.join(",", repeats));
        return all;
    }

    private static final class Layer {
        private final List<String> size = new ArrayList<>();
        private final List<String> place = new ArrayList<>();
        private String image = NOTHING;
        private String repeat = "repeat";
        private String colour = "";

        Layer(List<String> parts) {
            boolean sizing = false;
            for (String part : spaced(parts)) {
                if (part.equals("/")) {
                    sizing = true;
                } else if (sizing && size.size() < 2 && (measured(part) || sized(part))) {
                    size.add(part);
                } else {
                    add(part);
                }
            }
        }

        private void add(String part) {
            if (part.startsWith("url(") || part.contains("gradient(")) {
                image = part;
            } else if (REPEATS.contains(part)) {
                repeat = part;
            } else if (measured(part) || placed(part)) {
                place.add(part);
            } else if (!part.equals(NOTHING) && !IGNORED.contains(part)) {
                colour = part;
            }
        }

        private static List<String> spaced(List<String> parts) {
            List<String> spaced = new ArrayList<>();
            for (String part : parts) {
                boolean joined = part.contains("/") && !part.contains("(") && part.length() > 1;
                if (!joined) {
                    spaced.add(part);
                    continue;
                }
                int cut = part.indexOf('/');
                spaced.add(part.substring(0, cut));
                spaced.add("/");
                spaced.add(part.substring(cut + 1));
            }
            return spaced.stream().filter(part -> !part.isEmpty()).toList();
        }

        private static boolean sized(String part) {
            return part.equals("cover") || part.equals("contain") || part.equals("auto");
        }

        private static boolean placed(String part) {
            return part.equals(MIDDLE) || ACROSS.contains(part) || DOWN.contains(part);
        }

        private static boolean measured(String part) {
            return "0123456789.-+".indexOf(part.charAt(0)) >= 0 || part.startsWith("calc(");
        }
    }

    private static Value each(Cursor cursor, Reader reader) throws SyntaxException {
        List<Value> all = new ArrayList<>();
        for (String written : split(cursor.takeOutside(""))) {
            try {
                all.add(reader.read(written.strip()));
            } catch (SyntaxException inside) {
                throw cursor.fault(inside);
            }
        }
        return new Many(all);
    }

    private static List<String> split(String written) {
        List<String> parts = new ArrayList<>();
        Cursor cursor = Cursor.over(written);
        do {
            cursor.skipBlanks();
            parts.add(cursor.takeOutside(","));
        } while (cursor.take(","));
        return parts;
    }

    private static Value image(Cursor cursor, Scale scale) throws SyntaxException {
        if (cursor.takeWord(NOTHING)) {
            return Keyword.NONE;
        }
        return cursor.take("url(")
                ? new Picture(Fills.bare(cursor.takeUntil(")")))
                : Blends.read(cursor, scale);
    }

    private static Keyword repeat(Cursor cursor, String written) throws SyntaxException {
        if (!REPEATS.contains(written)) {
            throw cursor.fault("unknown word \"" + written + "\"");
        }
        return Keyword.named(written).orElse(Keyword.REPEAT);
    }

    private static Length read(String part, Scale scale) throws SyntaxException {
        return Lengths.read(Cursor.over(part), scale);
    }

    private static Length share(String side) {
        double share = side.equals(MIDDLE) ? 1.0 / 2 : FAR.contains(side) ? 1 : 0;
        return new Length.Linear(0, share);
    }
}
