package io.github.akayashuu.marquetry.sheet;

import io.github.akayashuu.marquetry.source.Cursor;
import io.github.akayashuu.marquetry.source.SyntaxException;
import io.github.akayashuu.marquetry.style.Length;
import io.github.akayashuu.marquetry.style.Placement;
import io.github.akayashuu.marquetry.style.Track;
import io.github.akayashuu.marquetry.style.Tracks;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class Columns {
    private static final int MOST = 100;

    private final Cursor cursor;
    private final Scale scale;
    private Tracks.Repeat repeat = Tracks.Repeat.ONCE;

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
        return new Tracks(all, columns.repeat);
    }

    static Placement placement(Cursor cursor) throws SyntaxException {
        if (cursor.takeWord("auto")) {
            return Placement.FREE;
        }
        int line = 0;
        int span = 1;
        if (cursor.takeWord("span")) {
            cursor.skipBlanks();
            span = count(cursor);
        } else {
            line = (int) Lengths.number(cursor);
        }
        cursor.skipBlanks();
        if (cursor.take("/")) {
            cursor.skipBlanks();
            span = cursor.takeWord("span") ? spanned(cursor) : end(cursor, line);
        }
        return new Placement(line, span);
    }

    private static int spanned(Cursor cursor) throws SyntaxException {
        cursor.skipBlanks();
        return count(cursor);
    }

    private static int end(Cursor cursor, int line) throws SyntaxException {
        if (cursor.takeWord("auto")) {
            return 1;
        }
        int end = (int) Lengths.number(cursor);
        return end < 0 ? end : Math.max(1, end - line);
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
            tracks.addAll(cursor.take("repeat(") ? repeated() : List.of(track()));
            cursor.skipBlanks();
        }
        if (tracks.isEmpty()) {
            throw cursor.fault("expected a column");
        }
        return tracks;
    }

    private List<Track> repeated() throws SyntaxException {
        cursor.skipBlanks();
        int times = 1;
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
