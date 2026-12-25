package dev.vsk.vitrail.showcase;

import dev.vsk.vitrail.dom.Markup;
import dev.vsk.vitrail.fabric.GameLetters;
import dev.vsk.vitrail.fabric.ViewScreen;
import dev.vsk.vitrail.geometry.Size;
import dev.vsk.vitrail.source.SyntaxException;
import dev.vsk.vitrail.style.Stylesheet;
import dev.vsk.vitrail.view.View;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Adds a button to the title screen that opens the example. */
public final class Showcase implements ClientModInitializer {
    private static final int MARGIN = 4;
    private static final int WIDTH = 60;
    private static final int HEIGHT = 20;

    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TitleScreen) {
                Screens.getButtons(screen).add(button(client, screen));
            }
        });
    }

    private static ButtonWidget button(MinecraftClient client, Screen title) {
        return ButtonWidget.builder(Text.literal("Vitrail"), pressed -> show(client, title))
                .dimensions(MARGIN, MARGIN, WIDTH, HEIGHT)
                .build();
    }

    private static void show(MinecraftClient client, Screen title) {
        try {
            GameLetters letters =
                    new GameLetters(client.textRenderer, Identifier.ofVanilla("default"));
            View view =
                    new View(
                            Markup.parse(read("shop.html")),
                            Stylesheet.parse(read("shop.css")),
                            letters,
                            new Size(title.width, title.height));
            Shop.open(view, () -> client.setScreen(title));
            client.setScreen(new ViewScreen(Text.literal("Vitrail"), view, letters));
        } catch (SyntaxException wrong) {
            throw new IllegalStateException("the example page is wrong", wrong);
        }
    }

    private static String read(String name) {
        String path = "/assets/vitrail-showcase/" + name;
        try (InputStream stream = Showcase.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IllegalStateException(path + " is missing");
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException broken) {
            throw new UncheckedIOException(broken);
        }
    }
}
