package io.github.akayashuu.gewebe.sheet;

import io.github.akayashuu.gewebe.source.Cursor;
import io.github.akayashuu.gewebe.source.SyntaxException;
import io.github.akayashuu.gewebe.style.Areas;
import io.github.akayashuu.gewebe.style.Length;
import io.github.akayashuu.gewebe.style.Placement;
import io.github.akayashuu.gewebe.style.Track;
import io.github.akayashuu.gewebe.style.Tracks;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class Columns {
    private static final int MOST = 100;

    private final Cursor cursor;
    private final Scale scale;
    private final Map<String, Integer> names = new HashMap<>();
    private Tracks.Again again = Tracks.Again.NEVER;

    private Columns(Cursor cursor, Scale scale) {
        this.cursor = cursor;
        this.scale = scale;
    }

    static Tracks read(Cursor cursor, Scale scale) throws SyntaxException {
        if (cursor.takeWord("none")) {
            return Tracks.NONE;
        }
        Columns columns = new Columns(cursor, scale);
        List<Track> all = columns.list();
        return new Tracks(all, columns.again, columns.names);
    }

    static Placement placement(Cursor cursor) throws SyntaxException {
        if (cursor.takeWord("auto")) {
            return Placement.FREE;
        }
        boolean spans = cursor.takeWord("span");
        cursor.skipBlanks();
        if (spans) {
            return new Placement(0, count(cursor), "");
        }
        if (cursor.sees(letter -> Character.isDigit(letter) || letter == '-')) {
            return new Placement((int) Lengths.number(cursor), 0, "");
        }
        return new Placement(0, 0, cursor.name());
    }

    static Areas areas(Cursor cursor) throws SyntaxException {
        if (cursor.takeWord("none")) {
            return Areas.NONE;
        }
        List<List<String>> rows = new ArrayList<>();
        while (!cursor.done()) {
            String quote = cursor.sees("'") ? "'" : "\"";
            cursor.expect(quote);
            rows.add(Shorthand.parts(cursor.takeUntil(quote)));
            cursor.skipBlanks();
        }
        return new Areas(rows);
    }

    private static int count(Cursor cursor) throws SyntaxException {
        double count = Lengths.number(cursor);
        if (count < 1 || count > MOST) {
            throw cursor.fault("expected a number from 1 to " + MOST);
        }
        return (int) count;
    }

    private List<Track> list() throws SyntaxException {
        List<Track> tracks = new ArrayList<>();
        cursor.skipBlanks();
        while (!cursor.done() && !cursor.sees(")")) {
            if (cursor.take("[")) {
                for (String name : Shorthand.parts(cursor.takeUntil("]"))) {
                    names.putIfAbsent(name, tracks.size() + 1);
                }
            } else {
                tracks.addAll(cursor.take("repeat(") ? repeated(tracks.size()) : List.of(track()));
            }
            cursor.skipBlanks();
        }
        if (tracks.isEmpty()) {
            throw cursor.fault("expected a column");
        }
        return tracks;
    }

    private List<Track> repeated(int before) throws SyntaxException {
        cursor.skipBlanks();
        int times = 1;
        Tracks.Repeat repeat = Tracks.Repeat.ONCE;
        if (cursor.takeWord("auto-fill")) {
            repeat = Tracks.Repeat.FILL;
        } else if (cursor.takeWord("auto-fit")) {
            repeat = Tracks.Repeat.FIT;
        } else {
            times = count(cursor);
        }
        cursor.skipBlanks();
        cursor.expect(",");
        List<Track> once = list();
        cursor.expect(")");
        if (repeat != Tracks.Repeat.ONCE) {
            again = new Tracks.Again(repeat, before, before + once.size());
        }
        List<Track> all = new ArrayList<>();
        Collections.nCopies(times, once).forEach(all::addAll);
        return all;
    }

    private Track track() throws SyntaxException {
        if (cursor.take("minmax(")) {
            cursor.skipBlanks();
            Length least = content() ? Length.Linear.AUTO : Lengths.read(cursor, scale);
            cursor.skipBlanks();
            cursor.expect(",");
            cursor.skipBlanks();
            Track most = track();
            cursor.skipBlanks();
            cursor.expect(")");
            return new Track.Between(least, most);
        }
        if (content()) {
            return Track.Sized.AUTO;
        }
        String written = cursor.takeOutside(" \t\n,)");
        Cursor part = Cursor.over(written);
        if (written.endsWith("fr")) {
            return new Track.Part(Lengths.number(part));
        }
        try {
            return new Track.Sized(Lengths.read(part, scale));
        } catch (SyntaxException inside) {
            throw cursor.fault(inside);
        }
    }

    private boolean content() {
        return cursor.takeWord("auto")
                || cursor.takeWord("min-content")
                || cursor.takeWord("max-content");
    }
}
