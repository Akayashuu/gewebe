package io.github.akayashuu.gewebe.script;

import io.github.akayashuu.gewebe.vector.Easel;
import io.github.akayashuu.gewebe.vector.Mask;
import io.github.akayashuu.gewebe.vector.Path;
import io.github.akayashuu.gewebe.vector.Rule;
import org.jspecify.annotations.Nullable;

final class Clip {
    private final Path path;
    private final Rule rule;
    private final @Nullable Clip around;
    private @Nullable Mask mask;
    private double scale;

    Clip(Path path, Rule rule, @Nullable Clip around) {
        this.path = path;
        this.rule = rule;
        this.around = around;
    }

    Mask on(Easel.Surface surface) {
        Mask known = mask;
        if (known == null || scale != surface.scale()) {
            Mask before = around == null ? null : around.on(surface);
            known = Mask.of(surface.board().sprite(), Way.tracks(path, surface), rule, before);
            mask = known;
            scale = surface.scale();
        }
        return known;
    }
}
