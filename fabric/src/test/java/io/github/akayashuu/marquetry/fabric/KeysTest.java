package io.github.akayashuu.marquetry.fabric;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.akayashuu.marquetry.view.Key;
import io.github.akayashuu.marquetry.view.Modifier;
import io.github.akayashuu.marquetry.view.Press;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

final class KeysTest {
    @Test
    void lettersFollowTheLayoutAndTheShiftKey() {
        assertThat(Keys.press(GLFW.GLFW_KEY_Q, "a", 0)).isEqualTo(Press.of("a"));
        assertThat(Keys.press(GLFW.GLFW_KEY_Q, "a", GLFW.GLFW_MOD_SHIFT).word()).isEqualTo("A");
    }

    @Test
    void keysThatWriteNothingHaveTheirOwnName() {
        assertThat(Keys.press(GLFW.GLFW_KEY_UP, null, 0)).isEqualTo(Press.of(Key.UP));
        assertThat(Keys.press(GLFW.GLFW_KEY_F5, null, 0).word()).isEqualTo("F5");
    }

    @Test
    void theCommandKeyOfMacsIsTheKeyOfShortcuts() {
        assertThat(Keys.held(GLFW.GLFW_MOD_SUPER | GLFW.GLFW_MOD_ALT))
                .isEqualTo(Set.of(Modifier.CONTROL, Modifier.ALT));
    }
}
