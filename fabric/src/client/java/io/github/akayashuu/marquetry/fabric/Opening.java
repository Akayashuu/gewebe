package io.github.akayashuu.marquetry.fabric;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.script.Page;
import io.github.akayashuu.marquetry.source.SyntaxException;
import io.github.akayashuu.marquetry.view.Clipboard;
import io.github.akayashuu.marquetry.view.Stage;
import io.github.akayashuu.marquetry.view.Surroundings;
import io.github.akayashuu.marquetry.view.View;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.resource.language.I18n;

final class Opening {
    private static final String TRANSLATED = "data-translate";

    private final Address address;
    private final PackHost host;
    private final GameLetters letters;
    private final Surroundings surroundings;

    private record Copies(MinecraftClient game) implements Clipboard {
        @Override
        public String read() {
            return game.keyboard.getClipboard();
        }

        @Override
        public void write(String words) {
            game.keyboard.setClipboard(words);
        }
    }

    Opening(MinecraftClient game, Address address) {
        this.address = address;
        this.host =
                new PackHost(
                        game, address, new Functions(game).with(Pages.offered(address.page())));
        this.letters = new GameLetters(game, address);
        this.surroundings = new Surroundings(letters, new Copies(game));
    }

    Address address() {
        return address;
    }

    GameLetters letters() {
        return letters;
    }

    boolean scripted() {
        String markup = markup();
        return markup.contains("<script") || markup.contains(" on");
    }

    Stage stage(Size size) {
        try {
            Page page = Page.open(markup(), host, surroundings, size);
            translate(page.view().root());
            return page;
        } catch (SyntaxException wrong) {
            String place = address.file() + ":" + wrong.line() + ":" + wrong.column();
            return broken(place, wrong.problem(), size);
        }
    }

    private String markup() {
        return host.read(address.file().toString())
                .orElse("<p data-translate=\"marquetry.missing\"></p>");
    }

    private static void translate(Element root) {
        for (Element element : root.descendants()) {
            element.attribute(TRANSLATED).ifPresent(key -> element.write(I18n.translate(key)));
        }
    }

    private View broken(String place, String problem, Size size) {
        Element root = Element.of("html");
        root.append(Element.of("h2").write(I18n.translate("marquetry.failed", place)))
                .append(Element.of("p").write(problem))
                .set("style", "padding: 12px; color: #ffb4a8; background: #2b1512");
        return new View(root, List.of(), surroundings, size);
    }
}
