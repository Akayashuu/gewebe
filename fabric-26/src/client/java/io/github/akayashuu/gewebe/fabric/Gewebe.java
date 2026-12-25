package io.github.akayashuu.gewebe.fabric;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.resources.Identifier;

/** Adds the command that opens the pages of the resource packs. */
public final class Gewebe implements ClientModInitializer {
    private static final String PAGE = "page";

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register(
                (commands, registries) -> register(commands));
        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("gewebe", "pages"), PageOverlay::draw);
        PictureInPictureRendererRegistry.register(context -> new SheetRenderer());
        PictureInPictureRendererRegistry.register(context -> new IconRenderer());
    }

    private static void register(CommandDispatcher<FabricClientCommandSource> commands) {
        commands.register(
                ClientCommands.literal("gewebe")
                        .executes(context -> open(context.getSource().getClient(), Pages.INDEX))
                        .then(
                                ClientCommands.argument(PAGE, IdentifierArgument.id())
                                        .suggests((context, builder) ->
                                                SuggestionContext.suggestResource(
                                                        Pages.all(context.getSource().getClient()),
                                                        builder))
                                        .executes(context ->
                                                open(
                                                        context.getSource().getClient(),
                                                        context.getArgument(
                                                                PAGE, Identifier.class)))));
    }

    private static int open(Minecraft game, Identifier page) {
        game.schedule(() -> PageScreen.show(page));
        return Command.SINGLE_SUCCESS;
    }
}
