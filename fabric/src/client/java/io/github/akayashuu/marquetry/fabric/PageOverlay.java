package io.github.akayashuu.marquetry.fabric;

import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.script.Json;
import io.github.akayashuu.marquetry.script.Page;
import io.github.akayashuu.marquetry.view.Stage;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** A page drawn over the world, which takes neither the pointer nor the keyboard. */
public final class PageOverlay implements AutoCloseable {
    private static final List<PageOverlay> SHOWN = new CopyOnWriteArrayList<>();

    private final Opening opening;
    private final Stage stage;
    private final FrameClock clock = new FrameClock();

    private PageOverlay(Opening opening, Size size) {
        this.opening = opening;
        this.stage = opening.stage(size);
    }

    /** Shows a page until it is closed. */
    public static PageOverlay show(Identifier page) {
        MinecraftClient game = MinecraftClient.getInstance();
        PageOverlay overlay = new PageOverlay(new Opening(game, new Address(page)), room(game));
        SHOWN.add(overlay);
        return overlay;
    }

    /** Hands the scripts of the page something that happened, heard on window by this name. */
    public void send(String name, Json detail) {
        if (stage instanceof Page page) {
            page.send(name, detail);
        }
    }

    @Override
    public void close() {
        SHOWN.remove(this);
        stage.close();
    }

    static void draw(DrawContext context) {
        MinecraftClient game = MinecraftClient.getInstance();
        if (game.options.hudHidden) {
            return;
        }
        for (PageOverlay overlay : SHOWN) {
            overlay.stage.view().resize(room(game));
            overlay.stage.advance(overlay.clock.passed());
            GameCanvas.draw(context, overlay.opening.letters(), overlay.stage.view());
        }
    }

    private static Size room(MinecraftClient game) {
        var window = game.getWindow();
        return new Size(window.getScaledWidth(), window.getScaledHeight());
    }
}
