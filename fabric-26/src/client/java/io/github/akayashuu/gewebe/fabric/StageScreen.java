package io.github.akayashuu.gewebe.fabric;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.view.Button;
import io.github.akayashuu.gewebe.view.Cursor;
import io.github.akayashuu.gewebe.view.Stage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** A screen of the game that shows a stage and hands it the pointer and the keyboard. */
public abstract class StageScreen extends Screen {
    private static final double NOTCH = 14;

    private final GameLetters letters;
    private @Nullable Stage stage;
    private FrameClock clock = new FrameClock();
    private boolean listening;

    /** A screen with a title for the narrator. */
    protected StageScreen(Component title, GameLetters letters) {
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
            clock = new FrameClock();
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
        listen(false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor target) {
        super.extractRenderState(target);
        Stage shown = stage();
        shown.advance(clock.passed());
        GameCanvas.draw(target, letters, shown.view());
        target.requestCursor(cursor(shown.view().cursor()));
        listen(shown.view().focused().filter(StageScreen::written).isPresent());
    }

    @Override
    public void mouseMoved(double x, double y) {
        stage().view().move(new Point(x, y));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        stage().view().move(new Point(event.x(), event.y()));
        stage().view().press(button(event), Keys.held(event));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        stage().view().release(button(event), Keys.held(event));
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double across, double down) {
        Point turned =
                minecraft.hasShiftDown()
                        ? new Point(-down * NOTCH, 0)
                        : new Point(-across * NOTCH, -down * NOTCH);
        return stage().view().wheel(turned);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return stage().view().type(event.codepointAsString());
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return stage().view().press(Keys.press(event)) || super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        stage().view().release(Keys.press(event));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void listen(boolean wanted) {
        if (wanted != listening) {
            listening = wanted;
            minecraft.onTextInputFocusChange(this, wanted);
        }
    }

    private static boolean written(Element element) {
        return element.tag().equals("input") || element.tag().equals("textarea");
    }

    private static Button button(MouseButtonEvent event) {
        return event.isRightMouse() ? Button.SECOND : Button.MAIN;
    }

    private static CursorType cursor(Cursor cursor) {
        return switch (cursor) {
            case ARROW -> CursorTypes.ARROW;
            case HAND -> CursorTypes.POINTING_HAND;
            case BAR -> CursorTypes.IBEAM;
            case REFUSAL -> CursorTypes.NOT_ALLOWED;
        };
    }
}
