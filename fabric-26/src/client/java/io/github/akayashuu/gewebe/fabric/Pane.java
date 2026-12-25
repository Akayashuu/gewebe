package io.github.akayashuu.gewebe.fabric;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.geometry.Point;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.joml.Matrix3x2fStack;
import org.joml.Vector2f;
import org.jspecify.annotations.Nullable;

final class Pane {
    private final GuiGraphicsExtractor target;
    private Vertices waiting = new Vertices();

    Pane(GuiGraphicsExtractor target) {
        this.target = target;
    }

    Pane on(Sheet sheet, ScreenRectangle area) {
        GuiGraphicsExtractor nested =
                new GuiGraphicsExtractor(
                        Minecraft.getInstance(), sheet.content(), target.mouseX(), target.mouseY());
        nested.pose().set(target.pose());
        nested.scissorStack.push(area);
        return new Pane(nested);
    }

    GuiGraphicsExtractor target() {
        flush();
        return target;
    }

    Matrix3x2fStack pose() {
        return target.pose();
    }

    Mesh mesh() {
        return new Mesh((point, colour) -> waiting.add(placed(point), colour.packed()));
    }

    Vector2f placed(Point point) {
        return target.pose()
                .transformPosition((float) point.x(), (float) point.y(), new Vector2f());
    }

    @Nullable ScreenRectangle scissor() {
        return target.scissorStack.peek();
    }

    void cut(ScreenRectangle area) {
        flush();
        target.scissorStack.push(area);
    }

    void uncut() {
        flush();
        target.scissorStack.pop();
    }

    void show(GuiElementRenderState element) {
        flush();
        target.guiRenderState.addGuiElement(element);
    }

    void show(PictureInPictureRenderState picture) {
        flush();
        target.guiRenderState.addPicturesInPictureState(picture);
    }

    void flush() {
        if (!waiting.empty()) {
            Vertices ready = waiting;
            waiting = new Vertices();
            target.guiRenderState.addGuiElement(Drawn.colours(ready, scissor()));
        }
    }

    static ScreenRectangle around(Box box) {
        int left = (int) Math.floor(box.x());
        int top = (int) Math.floor(box.y());
        return new ScreenRectangle(
                left,
                top,
                (int) Math.ceil(box.right()) - left,
                (int) Math.ceil(box.bottom()) - top);
    }
}
