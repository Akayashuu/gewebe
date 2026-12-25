package io.github.akayashuu.gewebe.style;

import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Size;
import java.util.ArrayList;
import java.util.List;

/** Moves, turns and scales a box once it is placed. */
public record Transform(List<Step> steps) implements Value {
    /** No change. */
    public static final Transform NONE = new Transform(List.of());

    /** One change, applied inside the ones before it. */
    public sealed interface Step {
        /** The step of the same kind that changes nothing. */
        Step still();

        /** Moves by a distance, a share being one of the box itself. */
        record Move(Length across, Length down) implements Step {
            @Override
            public Step still() {
                return new Move(Length.Linear.ZERO, Length.Linear.ZERO);
            }
        }

        /** Turns clockwise. */
        record Turn(double degrees) implements Step {
            @Override
            public Step still() {
                return new Turn(0);
            }
        }

        /** Grows. */
        record Grow(double across, double down) implements Step {
            @Override
            public Step still() {
                return new Grow(1, 1);
            }
        }

        /** Leans. */
        record Lean(double across, double down) implements Step {
            @Override
            public Step still() {
                return new Lean(0, 0);
            }
        }

        /** Changes everything at once. */
        record Whole(Matrix matrix) implements Step {
            @Override
            public Step still() {
                return new Whole(Matrix.NONE);
            }
        }
    }

    /** Copies the steps. */
    public Transform {
        steps = List.copyOf(steps);
    }

    /** The whole change for a box of this size, from its corner. */
    public Matrix matrix(Size size) {
        Matrix all = Matrix.NONE;
        for (Step step : steps) {
            all =
                    all.around(
                            switch (step) {
                                case Step.Move move ->
                                        Matrix.move(
                                                move.across.within(size.width(), 0),
                                                move.down.within(size.height(), 0));
                                case Step.Turn turn -> Matrix.turn(turn.degrees);
                                case Step.Grow grow -> Matrix.grow(grow.across, grow.down);
                                case Step.Lean lean -> Matrix.lean(lean.across, lean.down);
                                case Step.Whole whole -> whole.matrix;
                            });
        }
        return all;
    }

    @Override
    public Value toward(Value goal, double progress) {
        if (!(goal instanceof Transform other)) {
            return goal;
        }
        List<Step> between = new ArrayList<>();
        for (int index = 0; index < Math.max(steps.size(), other.steps.size()); index++) {
            Step from = index < steps.size() ? steps.get(index) : other.steps.get(index).still();
            Step to = index < other.steps.size() ? other.steps.get(index) : from.still();
            between.add(mixed(from, to, progress));
        }
        return new Transform(between);
    }

    private static Step mixed(Step from, Step to, double progress) {
        return switch (from) {
            case Step.Move one when to instanceof Step.Move two ->
                    new Step.Move(
                            mixed(one.across, two.across, progress),
                            mixed(one.down, two.down, progress));
            case Step.Turn one when to instanceof Step.Turn two ->
                    new Step.Turn(mixed(one.degrees, two.degrees, progress));
            case Step.Grow one when to instanceof Step.Grow two ->
                    new Step.Grow(
                            mixed(one.across, two.across, progress),
                            mixed(one.down, two.down, progress));
            case Step.Lean one when to instanceof Step.Lean two ->
                    new Step.Lean(
                            mixed(one.across, two.across, progress),
                            mixed(one.down, two.down, progress));
            case Step.Whole one when to instanceof Step.Whole two ->
                    new Step.Whole(one.matrix.mixed(two.matrix, progress));
            default -> progress < Easing.HALFWAY ? from : to;
        };
    }

    private static Length mixed(Length from, Length to, double progress) {
        return from.times(1 - progress).plus(to.times(progress));
    }

    private static double mixed(double from, double to, double progress) {
        return from + (to - from) * progress;
    }
}
