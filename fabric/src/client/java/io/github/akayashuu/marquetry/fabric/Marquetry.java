package io.github.akayashuu.marquetry.fabric;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.util.Identifier;

/** Adds the command that opens the pages of the resource packs. */
public final class Marquetry implements ClientModInitializer {
    private static final String PAGE = "page";

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register(
                (commands, registries) -> register(commands));
        HudRenderCallback.EVENT.register((context, counter) -> PageOverlay.draw(context));
    }

    private static void register(CommandDispatcher<FabricClientCommandSource> commands) {
        commands.register(
                ClientCommandManager.literal("marquetry")
                        .executes(context -> open(context.getSource().getClient(), Pages.INDEX))
                        .then(
                                ClientCommandManager.argument(
                                                PAGE, IdentifierArgumentType.identifier())
                                        .suggests((context, builder) ->
                                                CommandSource.suggestIdentifiers(
                                                        Pages.all(context.getSource().getClient()),
                                                        builder))
                                        .executes(context ->
                                                open(
                                                        context.getSource().getClient(),
                                                        context.getArgument(
                                                                PAGE, Identifier.class)))));
    }

    private static int open(MinecraftClient game, Identifier page) {
        game.send(() -> PageScreen.show(page));
        return Command.SINGLE_SUCCESS;
    }
}
