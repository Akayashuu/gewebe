package io.github.akayashuu.gewebe.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.akayashuu.gewebe.view.Key;
import io.github.akayashuu.gewebe.view.Modifier;
import io.github.akayashuu.gewebe.view.Press;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;

final class Keys {
    private static final int LATER = 13;
    private static final int FIRST_PRINTED = 0x20;
    private static final int LAST_PRINTED = Character.MAX_CODE_POINT;
    private static final Map<Integer, Key> KNOWN =
            Map.ofEntries(
                    Map.entry(InputConstants.KEY_BACKSPACE, Key.BACKSPACE),
                    Map.entry(InputConstants.KEY_DELETE, Key.DELETE),
                    Map.entry(InputConstants.KEY_LEFT, Key.LEFT),
                    Map.entry(InputConstants.KEY_RIGHT, Key.RIGHT),
                    Map.entry(InputConstants.KEY_UP, Key.UP),
                    Map.entry(InputConstants.KEY_DOWN, Key.DOWN),
                    Map.entry(InputConstants.KEY_HOME, Key.HOME),
                    Map.entry(InputConstants.KEY_END, Key.END),
                    Map.entry(InputConstants.KEY_PAGEUP, Key.PAGE_UP),
                    Map.entry(InputConstants.KEY_PAGEDOWN, Key.PAGE_DOWN),
                    Map.entry(InputConstants.KEY_RETURN, Key.ENTER),
                    Map.entry(InputConstants.KEY_NUMPADENTER, Key.ENTER),
                    Map.entry(InputConstants.KEY_TAB, Key.TAB),
                    Map.entry(InputConstants.KEY_ESCAPE, Key.ESCAPE));

    private Keys() {}

    static Press press(KeyEvent event) {
        Set<Modifier> held = held(event);
        Key key = KNOWN.getOrDefault(event.key(), Key.OTHER);
        return new Press(key, key == Key.OTHER ? word(event, held) : key.word(), held);
    }

    static Set<Modifier> held(InputWithModifiers event) {
        Set<Modifier> held = EnumSet.noneOf(Modifier.class);
        if (event.hasShiftDown()) {
            held.add(Modifier.SHIFT);
        }
        if (event.hasControlDown() || (event.modifiers() & InputConstants.MOD_SUPER) != 0) {
            held.add(Modifier.CONTROL);
        }
        if (event.hasAltDown()) {
            held.add(Modifier.ALT);
        }
        return held;
    }

    private static String word(KeyEvent event, Set<Modifier> held) {
        int key = event.key();
        if (key >= InputConstants.KEY_F1 && key <= InputConstants.KEY_F12) {
            return "F" + (key - InputConstants.KEY_F1 + 1);
        }
        if (key >= InputConstants.KEY_F13 && key <= InputConstants.KEY_F24) {
            return "F" + (key - InputConstants.KEY_F13 + LATER);
        }
        if (event.keycode() < FIRST_PRINTED || event.keycode() > LAST_PRINTED) {
            return "";
        }
        String printed = Character.toString(event.keycode());
        return held.contains(Modifier.SHIFT) ? printed.toUpperCase(Locale.ROOT) : printed;
    }
}
