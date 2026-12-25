package io.github.akayashuu.gewebe.fabric;

import static org.assertj.core.api.Assertions.assertThat;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.akayashuu.gewebe.view.Key;
import io.github.akayashuu.gewebe.view.Modifier;
import io.github.akayashuu.gewebe.view.Press;
import java.util.Set;
import net.minecraft.client.input.KeyEvent;
import org.junit.jupiter.api.Test;

final class KeysTest {
    private static final boolean REPEATED = false;

    @Test
    void lettersFollowTheLayoutAndTheShiftKey() {
        assertThat(press(InputConstants.KEY_Q, 'a', 0)).isEqualTo(Press.of("a"));
        assertThat(press(InputConstants.KEY_Q, 'a', InputConstants.MOD_SHIFT).word())
                .isEqualTo("A");
    }

    @Test
    void keysThatWriteNothingHaveTheirOwnName() {
        assertThat(press(InputConstants.KEY_UP, InputConstants.KEYCODE_UP, 0))
                .isEqualTo(Press.of(Key.UP));
        assertThat(press(InputConstants.KEY_F5, InputConstants.KEYCODE_F5, 0).word())
                .isEqualTo("F5");
        assertThat(press(InputConstants.KEY_LCONTROL, InputConstants.KEYCODE_LCONTROL, 0).word())
                .isEmpty();
    }

    @Test
    void theCommandKeyOfMacsIsTheKeyOfShortcuts() {
        int both = InputConstants.MOD_SUPER | InputConstants.MOD_ALT;
        assertThat(press(InputConstants.KEY_C, 'c', both).held())
                .isEqualTo(Set.of(Modifier.CONTROL, Modifier.ALT));
    }

    private static Press press(int key, int keycode, int modifiers) {
        return Keys.press(new KeyEvent(key, keycode, modifiers, REPEATED));
    }
}
