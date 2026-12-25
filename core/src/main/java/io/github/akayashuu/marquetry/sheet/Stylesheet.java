package io.github.akayashuu.marquetry.sheet;

import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.source.SyntaxException;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** The rules and the key frames of a style sheet. */
public final class Stylesheet {
    /** A style sheet that decides nothing. */
    public static final Stylesheet EMPTY = new Stylesheet(List.of(), Map.of(), List.of());

    record Rule(Chain chain, Predicate<Size> media, Declaration.Block block) {}

    record Frame(double at, List<Declaration> declarations) {}

    private final List<Rule> rules;
    private final Map<String, List<Frame>> frames;
    private final List<Problem> problems;

    Stylesheet(List<Rule> rules, Map<String, List<Frame>> frames, List<Problem> problems) {
        this.rules = List.copyOf(rules);
        this.frames = Map.copyOf(frames);
        this.problems = List.copyOf(problems);
    }

    /** Reads a style sheet, leaving out what it does not know. */
    public static Stylesheet parse(String text) throws SyntaxException {
        return new SheetReader(text).read();
    }

    /** What was left out, in the order it was written. */
    public List<Problem> problems() {
        return problems;
    }

    List<Rule> rules() {
        return rules;
    }

    Map<String, List<Frame>> frames() {
        return frames;
    }
}
