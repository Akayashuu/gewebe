package io.github.akayashuu.gewebe.showcase;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.akayashuu.gewebe.fabric.PageOverlay;
import io.github.akayashuu.gewebe.fabric.PageScreen;
import io.github.akayashuu.gewebe.fabric.Pages;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** Adds a market behind a button of the title screen, and a HUD behind a key. */
public final class Showcase implements ClientModInitializer {
    private static final Identifier MARKET = name("market");
    private static final Identifier HUD = name("hud");
    private static final int MARGIN = 4;
    private static final int WIDTH = 64;
    private static final int HEIGHT = 20;
    private static final int COINS = 640;

    private final KeyMapping key =
            new KeyMapping(
                    "gewebe-showcase.key",
                    InputConstants.KEY_H,
                    KeyMapping.Category.register(name("keys")));
    private @Nullable PageOverlay hud;

    @Override
    public void onInitializeClient() {
        Pages.offer(MARKET, new Purse(COINS).functions());
        Pages.offer(HUD, Map.of("look", given -> Compass.look(Minecraft.getInstance())));
        KeyMappingHelper.registerKeyMapping(key);
        ClientTickEvents.END_CLIENT_TICK.register(game -> listen());
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TitleScreen) {
                Screens.getWidgets(screen).add(button());
            }
        });
    }

    private void listen() {
        while (key.consumeClick()) {
            PageOverlay shown = hud;
            if (shown == null) {
                hud = PageOverlay.show(HUD);
            } else {
                shown.close();
                hud = null;
            }
        }
    }

    private static Button button() {
        return Button.builder(
                        Component.translatable("gewebe-showcase.open"),
                        pressed -> PageScreen.show(MARKET))
                .bounds(MARGIN, MARGIN, WIDTH, HEIGHT)
                .build();
    }

    private static Identifier name(String name) {
        return Identifier.fromNamespaceAndPath("gewebe-showcase", name);
    }
}
