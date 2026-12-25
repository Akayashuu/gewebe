package io.github.akayashuu.gewebe.script;

import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.vector.Board;
import io.github.akayashuu.gewebe.vector.Easel;
import io.github.akayashuu.gewebe.vector.Mask;
import io.github.akayashuu.gewebe.vector.Mode;
import io.github.akayashuu.gewebe.vector.Nib;
import io.github.akayashuu.gewebe.vector.Path;
import io.github.akayashuu.gewebe.vector.Rule;
import io.github.akayashuu.gewebe.vector.Shade;
import io.github.akayashuu.gewebe.vector.Texture;
import io.github.akayashuu.gewebe.vector.Track;
import java.util.List;
import java.util.function.UnaryOperator;
import org.jspecify.annotations.Nullable;

record Way(double opacity, Mode mode, @Nullable Clip clip, Texture.Grain grain) {
    private static final double CLOSE = 0.1;

    boolean plain() {
        return opacity >= 1 && mode == Mode.OVER && clip == null;
    }

    Easel.Stroke fill(Path path, Rule rule, Shade shade) {
        return surface -> {
            Board board = surface.board();
            board.fill(tracks(path, surface), rule, look(shade, surface));
        };
    }

    Easel.Stroke line(Path path, Matrix matrix, Nib nib, Shade shade) {
        return surface -> {
            Matrix all = Matrix.grow(surface.scale(), surface.scale()).around(matrix);
            List<Track> flat = bent(path.tracks(CLOSE / surface.scale()), matrix::undo);
            List<Track> lines = bent(nib.drawn(flat), all::apply);
            Board board = surface.board();
            board.fill(lines, Rule.ALL, look(shade, surface));
        };
    }

    Easel.Stroke everywhere(Path path, Shade shade) {
        return surface -> {
            Board.Look look = look(shade, surface);
            List<Track> tracks = tracks(path, surface);
            surface.boards().forEach(board -> board.fill(tracks, Rule.ALL, look));
            surface.wipe(path.bounds());
        };
    }

    static List<Track> tracks(Path path, Easel.Surface surface) {
        Matrix grown = Matrix.grow(surface.scale(), surface.scale());
        return new Path().append(path, grown).tracks(CLOSE);
    }

    private Board.Look look(Shade shade, Easel.Surface surface) {
        Mask mask = clip == null ? null : clip.on(surface);
        Shade grown = shade.bent(Matrix.grow(surface.scale(), surface.scale()));
        return new Board.Look(grown, opacity, mode, mask);
    }

    private static List<Track> bent(List<Track> tracks, UnaryOperator<Point> change) {
        return tracks.stream()
                .map(track -> new Track(track.points().stream().map(change).toList(), track.ends()))
                .toList();
    }
}
