package io.github.akayashuu.gewebe.fabric;

import io.github.akayashuu.gewebe.script.Bun;
import io.github.akayashuu.gewebe.script.BunRelease;
import io.github.akayashuu.gewebe.script.EngineException;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

final class Engines {
    private Engines() {}

    static Path folder() {
        return FabricLoader.getInstance().getGameDir().resolve("gewebe");
    }

    static Bun bun() throws EngineException {
        BunRelease release = BunRelease.current();
        return release.installed(place()) ? release.install(place()) : Bun.find();
    }

    static boolean ready() {
        try {
            bun();
            return true;
        } catch (EngineException missing) {
            return false;
        }
    }

    static void install() throws EngineException {
        BunRelease.current().install(place());
    }

    private static Path place() {
        return folder().resolve("bun");
    }
}
