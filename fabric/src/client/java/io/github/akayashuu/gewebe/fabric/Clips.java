package io.github.akayashuu.gewebe.fabric;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.akayashuu.gewebe.geometry.Box;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.util.Window;

final class Clips {
    private final Window window;
    private final Deque<Box> clips = new ArrayDeque<>();

    Clips(Window window) {
        this.window = window;
    }

    void enter(Box box) {
        Box above = clips.peek();
        clips.push(above == null ? box : above.shared(box));
        apply();
    }

    Box box() {
        Box box = clips.peek();
        return box == null ? new Box(0, 0, window.getScaledWidth(), window.getScaledHeight()) : box;
    }

    void leave() {
        clips.pop();
        apply();
    }

    private void apply() {
        Box box = clips.peek();
        if (box == null) {
            RenderSystem.disableScissor();
            return;
        }
        double scale = window.getScaleFactor();
        int left = (int) Math.round(box.x() * scale);
        int right = (int) Math.round(box.right() * scale);
        int top = (int) Math.round(box.y() * scale);
        int bottom = (int) Math.round(box.bottom() * scale);
        RenderSystem.enableScissor(
                Math.max(0, left),
                window.getFramebufferHeight() - bottom,
                Math.max(0, right - Math.max(0, left)),
                Math.max(0, bottom - top));
    }
}
