package io.github.akayashuu.marquetry.fabric;

import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.script.Json;
import io.github.akayashuu.marquetry.script.Page;
import io.github.akayashuu.marquetry.view.Stage;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** A screen that shows a page of a resource pack. */
public final class PageScreen extends StageScreen {
    private final Opening opening;

    private PageScreen(Opening opening) {
        super(
                Text.translatable("marquetry.page", opening.address().page().toString()),
                opening.letters());
        this.opening = opening;
    }

    /** Shows a page: shop:main is assets/shop/pages/main.html in a resource pack or a mod. */
    public static PageScreen show(Identifier page) {
        MinecraftClient game = MinecraftClient.getInstance();
        Opening opening = new Opening(game, new Address(page));
        PageScreen screen = new PageScreen(opening);
        if (opening.scripted() && !Engines.ready()) {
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
        return opening.stage(size);
    }

    @Override
    public boolean keyPressed(int code, int scancode, int modifiers) {
        if (code == GLFW.GLFW_KEY_F5 || (code == GLFW.GLFW_KEY_R && hasControlDown())) {
            restart();
            return true;
        }
        return super.keyPressed(code, scancode, modifiers);
    }
}
