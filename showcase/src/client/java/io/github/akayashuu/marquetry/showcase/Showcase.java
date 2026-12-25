package io.github.akayashuu.marquetry.showcase;

import io.github.akayashuu.marquetry.fabric.PageOverlay;
import io.github.akayashuu.marquetry.fabric.PageScreen;
import io.github.akayashuu.marquetry.fabric.Pages;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/** Adds a market behind a button of the title screen, and a HUD behind a key. */
public final class Showcase implements ClientModInitializer {
    private static final Identifier MARKET = page("market");
    private static final Identifier HUD = page("hud");
    private static final int MARGIN = 4;
    private static final int WIDTH = 64;
    private static final int HEIGHT = 20;
    private static final int COINS = 640;

    private final KeyBinding key =
            new KeyBinding("marquetry-showcase.key", GLFW.GLFW_KEY_H, "marquetry-showcase.keys");
    private @Nullable PageOverlay hud;

    @Override
    public void onInitializeClient() {
        Pages.offer(MARKET, new Purse(COINS).functions());
        Pages.offer(HUD, Map.of("look", given -> Compass.look(MinecraftClient.getInstance())));
        KeyBindingHelper.registerKeyBinding(key);
        ClientTickEvents.END_CLIENT_TICK.register(game -> listen());
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TitleScreen) {
                Screens.getButtons(screen).add(button());
            }
        });
    }

    private void listen() {
        while (key.wasPressed()) {
            PageOverlay shown = hud;
            if (shown == null) {
                hud = PageOverlay.show(HUD);
            } else {
                shown.close();
                hud = null;
            }
        }
    }

    private static ButtonWidget button() {
        return ButtonWidget.builder(
                        Text.translatable("marquetry-showcase.open"),
                        pressed -> PageScreen.show(MARKET))
                .dimensions(MARGIN, MARGIN, WIDTH, HEIGHT)
                .build();
    }

    private static Identifier page(String name) {
        return Identifier.of("marquetry-showcase", name);
    }
}
