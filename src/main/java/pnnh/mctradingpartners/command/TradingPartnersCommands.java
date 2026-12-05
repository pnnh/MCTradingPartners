package pnnh.mctradingpartners.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;

import pnnh.mctradingpartners.network.OpenEditorPayload;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Early entry: {@code /mctp editor [shopId]} opens the client listing UI.
 */
public final class TradingPartnersCommands {
    private TradingPartnersCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("mctp")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("editor")
                        .executes(ctx -> openEditor(ctx.getSource(), ""))
                        .then(Commands.argument("shop", StringArgumentType.greedyString())
                                .executes(ctx -> openEditor(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "shop"))))));
    }

    private static int openEditor(CommandSourceStack source, String shopId) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("mctradingpartners.command.player_only"));
            return 0;
        }
        OpenEditorPayload.sendTo(player, shopId);
        source.sendSuccess(() -> Component.translatable("mctradingpartners.command.opening"), true);
        return 1;
    }
}
