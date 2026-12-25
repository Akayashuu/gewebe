package dev.vsk.vitrail.fabric;

import dev.vsk.vitrail.geometry.Size;
import dev.vsk.vitrail.view.Button;
import dev.vsk.vitrail.view.Key;
import dev.vsk.vitrail.view.View;
import java.util.Map;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

/** A screen of the game that shows a view and hands it the mouse and the keyboard. */
public final class ViewScreen extends Screen {
    private static final double NOTCH = 14;
    private static final double LONGEST_FRAME = 100;
    private static final Map<Integer, Key> KEYS =
            Map.of(
                    GLFW.GLFW_KEY_BACKSPACE, Key.BACKSPACE,
                    GLFW.GLFW_KEY_DELETE, Key.DELETE,
                    GLFW.GLFW_KEY_LEFT, Key.LEFT,
                    GLFW.GLFW_KEY_RIGHT, Key.RIGHT,
                    GLFW.GLFW_KEY_HOME, Key.HOME,
                    GLFW.GLFW_KEY_END, Key.END,
                    GLFW.GLFW_KEY_ENTER, Key.ENTER,
                    GLFW.GLFW_KEY_KP_ENTER, Key.ENTER,
                    GLFW.GLFW_KEY_TAB, Key.TAB);

    private final View view;
    private final GameLetters letters;
    private long before = Util.getMeasuringTimeMs();

    /** A screen with this title, read aloud by the narrator, showing this view. */
    public ViewScreen(Text title, View view, GameLetters letters) {
        super(title);
        this.view = view;
        this.letters = letters;
    }

    @Override
    protected void init() {
        view.resize(new Size(width, height));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        long now = Util.getMeasuringTimeMs();
        view.advance(Math.min(LONGEST_FRAME, (double) (now - before)));
        before = now;
        context.draw();
        view.draw(new GameCanvas(context, letters));
        context.draw();
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        view.move(mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        view.move(mouseX, mouseY);
        view.press(button == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? Button.SECOND : Button.MAIN);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            view.release();
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double across, double down) {
        return view.wheel(-down * NOTCH);
    }

    @Override
    public boolean charTyped(char typed, int modifiers) {
        return view.type(Character.toString(typed));
    }

    @Override
    public boolean keyPressed(int code, int scancode, int modifiers) {
        Key key = KEYS.get(code);
        return (key != null && view.press(key)) || super.keyPressed(code, scancode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
