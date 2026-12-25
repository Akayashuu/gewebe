package io.github.akayashuu.marquetry.showcase;

import io.github.akayashuu.marquetry.script.Json;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;

final class Compass {
    private Compass() {}

    static Json look(MinecraftClient game) {
        var player = game.player;
        if (player == null) {
            return Json.Literal.NOTHING;
        }
        BlockPos place = player.getBlockPos();
        String biome =
                player.getWorld()
                        .getBiome(place)
                        .getKey()
                        .map(RegistryKey::getValue)
                        .map(name -> Util.createTranslationKey("biome", name))
                        .orElse("");
        float share = game.getRenderTickCounter().getTickDelta(true);
        return Json.of(
                Map.of(
                        "yaw", Json.of(player.getYaw(share)),
                        "x", Json.of(place.getX()),
                        "y", Json.of(place.getY()),
                        "z", Json.of(place.getZ()),
                        "biome", Json.of(biome),
                        "frames", Json.of(game.getCurrentFps())));
    }
}
