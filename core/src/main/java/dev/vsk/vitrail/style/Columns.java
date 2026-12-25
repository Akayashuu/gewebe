package dev.vsk.vitrail.style;

import dev.vsk.vitrail.source.Cursor;
import dev.vsk.vitrail.source.SyntaxException;
import java.util.ArrayList;
import java.util.List;

final class Columns {
    private static final int MOST = 100;

    private Columns() {}

    static Tracks read(Cursor cursor, Scale scale) throws SyntaxException {
        if (cursor.take("repeat(auto-fill,")) {
            cursor.skipBlanks();
            Track.Sized column = new Track.Sized(Lengths.read(cursor, scale));
            cursor.expect(")");
            return new Tracks(List.of(column), Tracks.Repeat.FILL);
        }
        List<Track> columns = new ArrayList<>();
        while (!cursor.done()) {
            columns.addAll(cursor.take("repeat(") ? repeated(cursor, scale) : list(cursor, scale));
        }
        return new Tracks(columns, Tracks.Repeat.ONCE);
    }

    private static List<Track> repeated(Cursor cursor, Scale scale) throws SyntaxException {
        double times = Lengths.number(cursor);
        if (times < 1 || times > MOST) {
            throw cursor.fault("a grid has 1 to " + MOST + " columns");
        }
        cursor.expect(",");
        cursor.skipBlanks();
        List<Track> once = list(cursor, scale);
        cursor.expect(")");
        cursor.skipBlanks();
        List<Track> all = new ArrayList<>();
        for (int time = 0; time < (int) times; time++) {
            all.addAll(once);
        }
        return all;
    }

    private static List<Track> list(Cursor cursor, Scale scale) throws SyntaxException {
        List<Track> tracks = new ArrayList<>();
        do {
            tracks.add(track(cursor, scale));
            cursor.skipBlanks();
        } while (!cursor.done() && !cursor.sees(")") && !cursor.sees("repeat("));
        return tracks;
    }

    private static Track track(Cursor cursor, Scale scale) throws SyntaxException {
        if (cursor.sees("auto") || cursor.sees("calc(")) {
            return new Track.Sized(Lengths.read(cursor, scale));
        }
        String written = cursor.takeWhile(letter -> letter != ')' && letter != ' ');
        Cursor part = Cursor.over(written);
        double weight = Lengths.number(part);
        return part.take("fr")
                ? new Track.Part(weight)
                : new Track.Sized(Lengths.read(Cursor.over(written), scale));
    }
}
