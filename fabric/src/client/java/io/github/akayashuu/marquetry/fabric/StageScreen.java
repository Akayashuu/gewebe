package io.github.akayashuu.marquetry.fabric;

import io.github.akayashuu.marquetry.geometry.Point;
import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.view.Button;
import io.github.akayashuu.marquetry.view.Cursor;
import io.github.akayashuu.marquetry.view.Stage;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/** A screen of the game that shows a stage and hands it the pointer and the keyboard. */
public abstract class StageScreen extends Screen {
    private static final double NOTCH = 14;
    private static final double LONGEST_FRAME = 100;

    private final GameLetters letters;
    private final Pointers pointers =
            new Pointers(MinecraftClient.getInstance().getWindow().getHandle());
    private @Nullable Stage stage;
    private long before;

    /** A screen with a title for the narrator. */
    protected StageScreen(Text title, GameLetters letters) {
        super(title);
        this.letters = letters;
    }

    /** Makes what the screen shows, each time the game comes to it. */
    protected abstract Stage open(Size size);

    /** What the screen shows, opened when it was not. */
    protected final Stage stage() {
        Stage shown = stage;
        if (shown == null) {
            shown = open(new Size(width, height));
            stage = shown;
            before = Util.getMeasuringTimeMs();
        }
        return shown;
    }

    /** Closes what the screen shows; the next frame opens it again. */
    protected final void restart() {
        Stage shown = stage;
        stage = null;
        if (shown != null) {
            shown.close();
        }
    }

    @Override
    protected void init() {
        stage().view().resize(new Size(width, height));
    }

    @Override
    public void removed() {
        restart();
        pointers.show(Cursor.ARROW);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        Stage shown = stage();
        long now = Util.getMeasuringTimeMs();
        shown.advance(Math.min(LONGEST_FRAME, (double) (now - before)));
        before = now;
        GameCanvas.draw(context, letters, shown.view());
        pointers.show(shown.view().cursor());
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        stage().view().move(new Point(mouseX, mouseY));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        stage().view().move(new Point(mouseX, mouseY));
        stage().view().press(button(button), Keys.held(modifiers()));
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        stage().view().release(button(button), Keys.held(modifiers()));
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double across, double down) {
        Point turned =
                hasShiftDown()
                        ? new Point(-down * NOTCH, 0)
                        : new Point(-across * NOTCH, -down * NOTCH);
        return stage().view().wheel(turned);
    }

    @Override
    public boolean charTyped(char typed, int modifiers) {
        return stage().view().type(Character.toString(typed));
    }

    @Override
    public boolean keyPressed(int code, int scancode, int modifiers) {
        boolean used =
                stage().view()
                        .press(Keys.press(code, GLFW.glfwGetKeyName(code, scancode), modifiers));
        return used || super.keyPressed(code, scancode, modifiers);
    }

    @Override
    public boolean keyReleased(int code, int scancode, int modifiers) {
        stage().view().release(Keys.press(code, GLFW.glfwGetKeyName(code, scancode), modifiers));
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static Button button(int code) {
        return code == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? Button.SECOND : Button.MAIN;
    }

    private static int modifiers() {
        return (hasShiftDown() ? GLFW.GLFW_MOD_SHIFT : 0)
                | (hasControlDown() ? GLFW.GLFW_MOD_CONTROL : 0)
                | (hasAltDown() ? GLFW.GLFW_MOD_ALT : 0);
    }
}
