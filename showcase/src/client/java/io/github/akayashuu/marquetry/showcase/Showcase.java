package io.github.akayashuu.marquetry.showcase;

import io.github.akayashuu.marquetry.fabric.PageScreen;
import io.github.akayashuu.marquetry.fabric.Pages;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Adds a button to the title screen that opens the shop. */
public final class Showcase implements ClientModInitializer {
    private static final Identifier SHOP = Identifier.of("marquetry-showcase", "shop");
    private static final int MARGIN = 4;
    private static final int WIDTH = 60;
    private static final int HEIGHT = 20;
    private static final int COINS = 640;

    @Override
    public void onInitializeClient() {
        Pages.offer(SHOP, new Purse(COINS).functions());
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TitleScreen) {
                Screens.getButtons(screen).add(button());
            }
        });
    }

    private static ButtonWidget button() {
        return ButtonWidget.builder(
                        Text.translatable("marquetry-showcase.open"),
                        pressed -> PageScreen.show(SHOP))
                .dimensions(MARGIN, MARGIN, WIDTH, HEIGHT)
                .build();
    }
}
