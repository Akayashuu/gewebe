package io.github.akayashuu.gewebe.fabric;

import io.github.akayashuu.gewebe.script.BunRelease;
import io.github.akayashuu.gewebe.script.EngineException;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.MessageScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.toast.SystemToast;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

final class Installation {
    private Installation() {}

    static void ask(MinecraftClient game, Screen next) {
        Screen before = game.currentScreen;
        game.setScreen(
                new ConfirmScreen(
                        agreed -> {
                            if (agreed) {
                                begin(game, before, next);
                            } else {
                                game.setScreen(before);
                            }
                        },
                        Text.translatable("gewebe.install.title"),
                        Text.translatable("gewebe.install.message", BunRelease.VERSION)));
    }

    private static void begin(MinecraftClient game, @Nullable Screen before, Screen next) {
        game.setScreen(new MessageScreen(Text.translatable("gewebe.install.running")));
        Util.getIoWorkerExecutor().execute(() -> install(game, before, next));
    }

    private static void install(MinecraftClient game, @Nullable Screen before, Screen next) {
        try {
            Engines.install();
            game.execute(() -> game.setScreen(next));
        } catch (EngineException broken) {
            game.execute(() -> {
                game.setScreen(before);
                complain(game, broken);
            });
        }
    }

    private static void complain(MinecraftClient game, EngineException broken) {
        SystemToast.add(
                game.getToastManager(),
                SystemToast.Type.PACK_LOAD_FAILURE,
                Text.translatable("gewebe.install.failed"),
                Text.literal(String.valueOf(broken.getMessage())));
    }
}
