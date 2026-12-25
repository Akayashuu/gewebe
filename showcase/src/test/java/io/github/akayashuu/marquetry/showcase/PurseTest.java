package io.github.akayashuu.marquetry.showcase;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.akayashuu.marquetry.script.Json;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.Test;

final class PurseTest {
    private final Purse purse = new Purse(100);

    @Test
    void payingTakesCoins() {
        assertThat(ask("pay", Json.of(30))).isEqualTo(Json.Literal.TRUE);
        assertThat(ask("coins")).isEqualTo(Json.of(70));
    }

    @Test
    void aPriceTooHighOrWrongIsRefused() {
        assertThat(ask("pay", Json.of(101))).isEqualTo(Json.Literal.FALSE);
        assertThat(ask("pay", Json.of(-5))).isEqualTo(Json.Literal.FALSE);
        assertThat(ask("pay")).isEqualTo(Json.Literal.FALSE);
        assertThat(ask("coins")).isEqualTo(Json.of(100));
    }

    private Json ask(String name, Json... given) {
        return Objects.requireNonNull(purse.functions().get(name)).answer(List.of(given));
    }
}
