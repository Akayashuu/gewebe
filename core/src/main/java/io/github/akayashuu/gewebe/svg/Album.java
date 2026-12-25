package io.github.akayashuu.gewebe.svg;

import io.github.akayashuu.gewebe.source.SyntaxException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/** Finds and remembers the drawings a page names. */
public final class Album {
    private static final String WRITTEN = "data:image/svg+xml";
    private static final int MOST_KEPT = 512;

    private final Function<String, Optional<String>> files;
    private final Map<String, Optional<Svg>> kept = new HashMap<>();

    /** Drawings read from files with these contents. */
    public Album(Function<String, Optional<String>> files) {
        this.files = files;
    }

    /** The drawing with this name, or written in it as a <code>data:</code> address. */
    public synchronized Optional<Svg> find(String source) {
        if (!source.startsWith(WRITTEN) && !source.endsWith(".svg")) {
            return Optional.empty();
        }
        if (kept.size() > MOST_KEPT) {
            kept.clear();
        }
        return kept.computeIfAbsent(source, this::read);
    }

    private Optional<Svg> read(String source) {
        Optional<String> text =
                source.startsWith(WRITTEN)
                        ? Optional.of(inside(source.substring(WRITTEN.length())))
                        : files.apply(source);
        try {
            return text.isPresent() ? Optional.of(Svg.parse(text.orElseThrow())) : Optional.empty();
        } catch (SyntaxException broken) {
            return Optional.empty();
        }
    }

    private static String inside(String address) {
        int comma = address.indexOf(',');
        String kind = address.substring(0, Math.max(0, comma));
        String body = address.substring(comma + 1).replace("+", "%2B");
        try {
            String plain = URLDecoder.decode(body, StandardCharsets.UTF_8);
            return kind.endsWith("base64")
                    ? new String(Base64.getMimeDecoder().decode(plain), StandardCharsets.UTF_8)
                    : plain;
        } catch (IllegalArgumentException broken) {
            return body;
        }
    }
}
