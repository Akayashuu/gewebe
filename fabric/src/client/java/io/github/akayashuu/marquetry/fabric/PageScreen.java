package io.github.akayashuu.marquetry.fabric;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.script.Json;
import io.github.akayashuu.marquetry.script.Page;
import io.github.akayashuu.marquetry.source.SyntaxException;
import io.github.akayashuu.marquetry.view.Clipboard;
import io.github.akayashuu.marquetry.view.Stage;
import io.github.akayashuu.marquetry.view.Surroundings;
import io.github.akayashuu.marquetry.view.View;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** A screen that shows a page of a resource pack. */
public final class PageScreen extends StageScreen {
    private static final String TRANSLATED = "data-translate";

    private final Address address;
    private final PackHost host;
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

    private PageScreen(MinecraftClient game, Address address, GameLetters letters) {
        super(Text.translatable("marquetry.page", address.page().toString()), letters);
        this.address = address;
        this.host =
                new PackHost(
                        game, address, new Functions(game).with(Pages.offered(address.page())));
        this.surroundings = new Surroundings(letters, new Copies(game));
    }

    /** Shows a page: shop:main is assets/shop/pages/main.html in a resource pack or a mod. */
    public static PageScreen show(Identifier page) {
        MinecraftClient game = MinecraftClient.getInstance();
        Address address = new Address(page);
        PageScreen screen = new PageScreen(game, address, new GameLetters(game, address));
        if (screen.scripted() && !Engines.ready()) {
            Installation.ask(game, screen);
        } else {
            game.setScreen(screen);
        }
        return screen;
    }

    /** Hands the scripts of the page something that happened, heard on window by this name. */
    public void send(String name, Json detail) {
        if (stage() instanceof Page page) {
            page.send(name, detail);
        }
    }

    @Override
    protected Stage open(Size size) {
        try {
            Page page = Page.open(markup(), host, surroundings, size);
            translate(page.view().root());
            return page;
        } catch (SyntaxException wrong) {
            return broken(
                    address.file() + ":" + wrong.line() + ":" + wrong.column(),
                    wrong.problem(),
                    size);
        }
    }

    @Override
    public boolean keyPressed(int code, int scancode, int modifiers) {
        if (code == GLFW.GLFW_KEY_F5 || (code == GLFW.GLFW_KEY_R && hasControlDown())) {
            restart();
            return true;
        }
        return super.keyPressed(code, scancode, modifiers);
    }

    private boolean scripted() {
        String markup = markup();
        return markup.contains("<script") || markup.contains(" on");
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
