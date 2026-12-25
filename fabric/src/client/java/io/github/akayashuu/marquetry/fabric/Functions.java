package io.github.akayashuu.marquetry.fabric;

import io.github.akayashuu.marquetry.script.HostFunction;
import io.github.akayashuu.marquetry.script.Json;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

final class Functions {
    private final MinecraftClient game;

    Functions(MinecraftClient game) {
        this.game = game;
    }

    Map<String, HostFunction> with(Map<String, HostFunction> others) {
        Map<String, HostFunction> all = new HashMap<>();
        all.put("close", given -> done(() -> game.setScreen(null)));
        all.put("open", given -> named(given, PageScreen::show));
        all.put("play", given -> named(given, this::play));
        all.put("pages", given -> Json.of(names()));
        all.put("translate", Functions::translate);
        all.putAll(others);
        return all;
    }

    private static Json translate(List<Json> given) {
        Object[] parts = given.stream().skip(1).map(Json::text).toArray();
        return Json.of(I18n.translate(text(given), parts));
    }

    private Json named(List<Json> given, Consumer<Identifier> action) {
        return Optional.ofNullable(Identifier.tryParse(text(given)))
                .map(name -> done(() -> action.accept(name)))
                .orElse(Json.Literal.NOTHING);
    }

    private Json done(Runnable action) {
        game.send(action);
        return Json.Literal.NOTHING;
    }

    private void play(Identifier sound) {
        game.getSoundManager().play(PositionedSoundInstance.master(SoundEvent.of(sound), 1));
    }

    private List<Json> names() {
        return Pages.all(game).stream().map(Identifier::toString).map(Json::of).toList();
    }

    private static String text(List<Json> given) {
        return given.isEmpty() ? "" : given.getFirst().text();
    }
}
