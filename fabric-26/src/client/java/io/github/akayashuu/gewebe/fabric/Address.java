package io.github.akayashuu.gewebe.fabric;

import java.net.URI;
import java.util.Optional;
import net.minecraft.resources.Identifier;

record Address(Identifier page) {
    static final String FOLDER = "pages";
    static final String KIND = ".html";

    static Address of(Identifier file) {
        String path = file.getPath();
        return new Address(
                file.withPath(path.substring(FOLDER.length() + 1, path.length() - KIND.length())));
    }

    Identifier file() {
        return page.withPath(path -> FOLDER + "/" + path + KIND);
    }

    Optional<Identifier> file(String name) {
        if (name.contains(":")) {
            return Optional.ofNullable(Identifier.tryParse(name));
        }
        try {
            String path = URI.create(file().getPath()).resolve(name).normalize().getPath();
            boolean outside = path.startsWith("..") || path.startsWith("/");
            return outside
                    ? Optional.empty()
                    : Optional.ofNullable(Identifier.tryBuild(page.getNamespace(), path));
        } catch (IllegalArgumentException odd) {
            return Optional.empty();
        }
    }
}
