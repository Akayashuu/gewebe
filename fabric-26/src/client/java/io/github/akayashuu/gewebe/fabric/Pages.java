package io.github.akayashuu.gewebe.fabric;

import io.github.akayashuu.gewebe.script.HostFunction;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** The pages the resource packs and the mods bring. */
public final class Pages {
    private static final Map<Identifier, Map<String, HostFunction>> OFFERED =
            new ConcurrentHashMap<>();
    static final Identifier INDEX = Identifier.fromNamespaceAndPath("gewebe", "index");

    private Pages() {}

    /** Lets the scripts of a page call these functions, as host.name(), whoever opens it. */
    public static void offer(Identifier page, Map<String, HostFunction> functions) {
        OFFERED.put(page, Map.copyOf(functions));
    }

    static Map<String, HostFunction> offered(Identifier page) {
        return OFFERED.getOrDefault(page, Map.of());
    }

    static List<Identifier> all(Minecraft game) {
        return game
                .getResourceManager()
                .listResources(Address.FOLDER, file -> file.getPath().endsWith(Address.KIND))
                .keySet()
                .stream()
                .map(file -> Address.of(file).page())
                .filter(page -> !page.equals(INDEX))
                .sorted()
                .toList();
    }
}
