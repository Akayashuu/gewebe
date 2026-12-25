package io.github.akayashuu.gewebe.fabric;

import io.github.akayashuu.gewebe.script.BunRelease;
import io.github.akayashuu.gewebe.script.EngineException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

final class Installation {
    private Installation() {}

    static void ask(Minecraft game, Screen next) {
        Screen before = game.gui.screen();
        game.gui.setScreen(
                new ConfirmScreen(
                        agreed -> {
                            if (agreed) {
                                begin(game, before, next);
                            } else {
                                game.gui.setScreen(before);
                            }
                        },
                        Component.translatable("gewebe.install.title"),
                        Component.translatable("gewebe.install.message", BunRelease.VERSION)));
    }

    private static void begin(Minecraft game, @Nullable Screen before, Screen next) {
        game.gui.setScreen(
                new GenericMessageScreen(Component.translatable("gewebe.install.running")));
        Util.ioPool().execute(() -> install(game, before, next));
    }

    private static void install(Minecraft game, @Nullable Screen before, Screen next) {
        try {
            Engines.install();
            game.execute(() -> game.gui.setScreen(next));
        } catch (EngineException broken) {
            game.execute(() -> {
                game.gui.setScreen(before);
                complain(game, broken);
            });
        }
    }

    private static void complain(Minecraft game, EngineException broken) {
        SystemToast.add(
                game.gui.toastManager(),
                SystemToast.SystemToastId.PACK_LOAD_FAILURE,
                Component.translatable("gewebe.install.failed"),
                Component.literal(String.valueOf(broken.getMessage())));
    }
}
