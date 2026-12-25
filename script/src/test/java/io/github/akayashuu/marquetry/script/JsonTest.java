package io.github.akayashuu.marquetry.script;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import io.github.akayashuu.marquetry.source.SyntaxException;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class JsonTest {
    private static final int MANY = 2000;

    private static Json any(Random chance, int depth) {
        int kind = chance.nextInt(depth > 3 ? 4 : 6);
        return switch (kind) {
            case 0 -> Json.of(chance.nextGaussian() * chance.nextInt(1_000_000));
            case 1 -> Json.of(words(chance));
            case 2 -> Json.of(chance.nextBoolean());
            case 3 -> Json.Literal.NOTHING;
            case 4 -> Json.of(many(chance, depth));
            default -> Json.of(Map.of(words(chance), any(chance, depth + 1)));
        };
    }

    private static List<Json> many(Random chance, int depth) {
        return IntStream.range(0, chance.nextInt(4))
                .mapToObj(at -> any(chance, depth + 1))
                .toList();
    }

    private static String words(Random chance) {
        StringBuilder words = new StringBuilder();
        for (int letter = chance.nextInt(8); letter > 0; letter--) {
            words.append((char) chance.nextInt(Character.MAX_VALUE));
        }
        return words.toString();
    }

    @Test
    void whateverIsWrittenIsReadBack() throws SyntaxException {
        Random chance = new Random(7);
        for (int round = 0; round < MANY; round++) {
            Json value = any(chance, 0);

            assertThat(Json.parse(value.written())).isEqualTo(value);
        }
    }

    @ParameterizedTest
    @ValueSource(
            strings = {"", "[1", "{\"a\" 1}", "\"a", "\"\\x\"", "\"\\u12", "1 2", "--1", "nul"})
    void refusesWhatIsNotJson(String wrong) {
        assertThatExceptionOfType(SyntaxException.class).isThrownBy(() -> Json.parse(wrong));
    }
}
