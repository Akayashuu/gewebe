package io.github.akayashuu.marquetry.fabric;

import io.github.akayashuu.marquetry.view.Key;
import io.github.akayashuu.marquetry.view.Modifier;
import io.github.akayashuu.marquetry.view.Press;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

final class Keys {
    private static final Map<Integer, Key> KNOWN =
            Map.ofEntries(
                    Map.entry(GLFW.GLFW_KEY_BACKSPACE, Key.BACKSPACE),
                    Map.entry(GLFW.GLFW_KEY_DELETE, Key.DELETE),
                    Map.entry(GLFW.GLFW_KEY_LEFT, Key.LEFT),
                    Map.entry(GLFW.GLFW_KEY_RIGHT, Key.RIGHT),
                    Map.entry(GLFW.GLFW_KEY_UP, Key.UP),
                    Map.entry(GLFW.GLFW_KEY_DOWN, Key.DOWN),
                    Map.entry(GLFW.GLFW_KEY_HOME, Key.HOME),
                    Map.entry(GLFW.GLFW_KEY_END, Key.END),
                    Map.entry(GLFW.GLFW_KEY_PAGE_UP, Key.PAGE_UP),
                    Map.entry(GLFW.GLFW_KEY_PAGE_DOWN, Key.PAGE_DOWN),
                    Map.entry(GLFW.GLFW_KEY_ENTER, Key.ENTER),
                    Map.entry(GLFW.GLFW_KEY_KP_ENTER, Key.ENTER),
                    Map.entry(GLFW.GLFW_KEY_TAB, Key.TAB),
                    Map.entry(GLFW.GLFW_KEY_ESCAPE, Key.ESCAPE));

    private Keys() {}

    static Press press(int code, @Nullable String printed, int modifiers) {
        Set<Modifier> held = held(modifiers);
        Key key = KNOWN.getOrDefault(code, Key.OTHER);
        return new Press(key, key == Key.OTHER ? word(code, printed, held) : key.word(), held);
    }

    static Set<Modifier> held(int modifiers) {
        Set<Modifier> held = EnumSet.noneOf(Modifier.class);
        if ((modifiers & GLFW.GLFW_MOD_SHIFT) != 0) {
            held.add(Modifier.SHIFT);
        }
        if ((modifiers & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0) {
            held.add(Modifier.CONTROL);
        }
        if ((modifiers & GLFW.GLFW_MOD_ALT) != 0) {
            held.add(Modifier.ALT);
        }
        return held;
    }

    private static String word(int code, @Nullable String printed, Set<Modifier> held) {
        if (code == GLFW.GLFW_KEY_SPACE) {
            return " ";
        }
        if (code >= GLFW.GLFW_KEY_F1 && code <= GLFW.GLFW_KEY_F25) {
            return "F" + (code - GLFW.GLFW_KEY_F1 + 1);
        }
        if (printed == null) {
            return "";
        }
        return held.contains(Modifier.SHIFT) ? printed.toUpperCase(Locale.ROOT) : printed;
    }
}
