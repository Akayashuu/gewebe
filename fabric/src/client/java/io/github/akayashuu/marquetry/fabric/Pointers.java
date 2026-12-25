package io.github.akayashuu.marquetry.fabric;

import io.github.akayashuu.marquetry.view.Cursor;
import java.util.EnumMap;
import java.util.Map;
import org.lwjgl.glfw.GLFW;

final class Pointers {
    private static final Map<Cursor, Long> MADE = new EnumMap<>(Cursor.class);

    private final long window;
    private Cursor shown = Cursor.ARROW;

    Pointers(long window) {
        this.window = window;
    }

    void show(Cursor wanted) {
        if (wanted != shown) {
            shown = wanted;
            GLFW.glfwSetCursor(window, MADE.computeIfAbsent(wanted, Pointers::made));
        }
    }

    private static long made(Cursor cursor) {
        return GLFW.glfwCreateStandardCursor(
                switch (cursor) {
                    case ARROW -> GLFW.GLFW_ARROW_CURSOR;
                    case HAND -> GLFW.GLFW_POINTING_HAND_CURSOR;
                    case BAR -> GLFW.GLFW_IBEAM_CURSOR;
                    case REFUSAL -> GLFW.GLFW_NOT_ALLOWED_CURSOR;
                });
    }
}
