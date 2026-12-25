package io.github.akayashuu.gewebe.fabric;

import io.github.akayashuu.gewebe.dom.Element;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.script.Page;
import io.github.akayashuu.gewebe.source.SyntaxException;
import io.github.akayashuu.gewebe.view.Clipboard;
import io.github.akayashuu.gewebe.view.Stage;
import io.github.akayashuu.gewebe.view.Surroundings;
import io.github.akayashuu.gewebe.view.View;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

final class Opening {
    private static final String TRANSLATED = "data-translate";

    private final Address address;
    private final PackHost host;
    private final GameLetters letters;
    private final Surroundings surroundings;

    private record Copies(Minecraft game) implements Clipboard {
        @Override
        public String read() {
            return game.keyboardHandler.getClipboard();
        }

        @Override
        public void write(String words) {
            game.keyboardHandler.setClipboard(words);
        }
    }

    Opening(Minecraft game, Address address) {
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
                .orElse("<p data-translate=\"gewebe.missing\"></p>");
    }

    private static void translate(Element root) {
        for (Element element : root.descendants()) {
            element.attribute(TRANSLATED).ifPresent(key -> element.write(I18n.get(key)));
        }
    }

    private View broken(String place, String problem, Size size) {
        Element root = Element.of("html");
        root.append(Element.of("h2").write(I18n.get("gewebe.failed", place)))
                .append(Element.of("p").write(problem))
                .set("style", "padding: 12px; color: #ffb4a8; background: #2b1512");
        return new View(root, List.of(), surroundings, size);
    }
}
