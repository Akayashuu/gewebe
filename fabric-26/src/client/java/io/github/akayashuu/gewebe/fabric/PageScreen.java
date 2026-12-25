package io.github.akayashuu.gewebe.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.script.Json;
import io.github.akayashuu.gewebe.script.Page;
import io.github.akayashuu.gewebe.view.Stage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** A screen that shows a page of a resource pack. */
public final class PageScreen extends StageScreen {
    private final Opening opening;

    private PageScreen(Opening opening) {
        super(
                Component.translatable("gewebe.page", opening.address().page().toString()),
                opening.letters());
        this.opening = opening;
    }

    /** Shows a page: shop:main is assets/shop/pages/main.html in a resource pack or a mod. */
    public static PageScreen show(Identifier page) {
        Minecraft game = Minecraft.getInstance();
        Opening opening = new Opening(game, new Address(page));
        PageScreen screen = new PageScreen(opening);
        if (opening.scripted() && !Engines.ready()) {
            Installation.ask(game, screen);
        } else {
            game.gui.setScreen(screen);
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
    public boolean keyPressed(KeyEvent event) {
        boolean again = event.keycode() == InputConstants.KEYCODE_R && event.hasControlDown();
        if (event.key() == InputConstants.KEY_F5 || again) {
            restart();
            return true;
        }
        return super.keyPressed(event);
    }
}
