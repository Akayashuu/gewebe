package io.github.akayashuu.gewebe.showcase;

import io.github.akayashuu.gewebe.script.Json;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Util;

final class Compass {
    private Compass() {}

    static Json look(Minecraft game) {
        var player = game.player;
        if (player == null) {
            return Json.Literal.NOTHING;
        }
        BlockPos place = player.blockPosition();
        String biome =
                player.level()
                        .getBiome(place)
                        .unwrapKey()
                        .map(key -> Util.makeDescriptionId("biome", key.identifier()))
                        .orElse("");
        float share = game.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        return Json.of(
                Map.of(
                        "yaw", Json.of(player.getYRot(share)),
                        "x", Json.of(place.getX()),
                        "y", Json.of(place.getY()),
                        "z", Json.of(place.getZ()),
                        "biome", Json.of(biome),
                        "frames", Json.of(game.getFps())));
    }
}
