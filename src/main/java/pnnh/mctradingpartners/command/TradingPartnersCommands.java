package pnnh.mctradingpartners.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import pnnh.mctradingpartners.config.TradingConfig;
import pnnh.mctradingpartners.network.ShopListActions;
import pnnh.mctradingpartners.shop.ServerShopCatalog;
import pnnh.mctradingpartners.shop.SurvivalGate;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /mctp editor} · {@code /mctp open} · {@code /mctp reloadshops}. System shops only.
 */
public final class TradingPartnersCommands {
    private TradingPartnersCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("mctp");

        root.then(Commands.literal("editor")
                .executes(ctx -> openEditorList(ctx.getSource()))
                .then(Commands.argument("shopId", StringArgumentType.string())
                        .executes(ctx -> openEditor(
                                ctx.getSource(),
                                StringArgumentType.getString(ctx, "shopId")))));

        root.then(Commands.literal("open")
                .executes(ctx -> openTradeList(ctx.getSource()))
                .then(Commands.argument("shopId", StringArgumentType.string())
                        .executes(ctx -> openTrade(
                                ctx.getSource(),
                                StringArgumentType.getString(ctx, "shopId")))));

        root.then(Commands.literal("reloadshops")
                .requires(source -> source.hasPermission(TradingConfig.MANAGE_PERMISSION_LEVEL.get()))
                .executes(ctx -> reloadShops(ctx.getSource())));

        dispatcher.register(root);
    }

    private static int openEditorList(CommandSourceStack source) {
        ServerPlayer player = playerOrFail(source);
        if (player == null) {
            return 0;
        }
        if (!SurvivalGate.allowed(player)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.survival_only"));
            return 0;
        }
        int level = TradingConfig.MANAGE_PERMISSION_LEVEL.get();
        if (!player.hasPermissions(level)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.system_denied", level));
            return 0;
        }
        try {
            ShopListActions.sendList(player);
            source.sendSuccess(() -> Component.translatable("mctradingpartners.command.opening_list"), true);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
            return 0;
        }
    }

    private static int openEditor(CommandSourceStack source, String shopId) {
        ServerPlayer player = playerOrFail(source);
        if (player == null) {
            return 0;
        }
        if (!SurvivalGate.allowed(player)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.survival_only"));
            return 0;
        }
        int level = TradingConfig.MANAGE_PERMISSION_LEVEL.get();
        if (!player.hasPermissions(level)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.system_denied", level));
            return 0;
        }
        try {
            ShopListActions.openEditor(player, shopId);
            source.sendSuccess(() -> Component.translatable("mctradingpartners.command.opening"), true);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
            return 0;
        }
    }

    private static int openTradeList(CommandSourceStack source) {
        ServerPlayer player = playerOrFail(source);
        if (player == null) {
            return 0;
        }
        if (!SurvivalGate.allowed(player)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.survival_only"));
            return 0;
        }
        try {
            ShopListActions.sendTradeList(player);
            source.sendSuccess(() -> Component.translatable("mctradingpartners.command.opening_list"), true);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
            return 0;
        }
    }

    private static int openTrade(CommandSourceStack source, String shopId) {
        ServerPlayer player = playerOrFail(source);
        if (player == null) {
            return 0;
        }
        if (!SurvivalGate.allowed(player)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.survival_only"));
            return 0;
        }
        try {
            ShopListActions.openTrade(player, shopId);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
            return 0;
        }
    }

    private static int reloadShops(CommandSourceStack source) {
        if (source.getEntity() instanceof ServerPlayer player && !SurvivalGate.allowed(player)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.survival_only"));
            return 0;
        }
        int count = ServerShopCatalog.reload();
        source.sendSuccess(
                () -> Component.translatable(
                        "mctradingpartners.command.reloaded_shops",
                        count,
                        ServerShopCatalog.root().toAbsolutePath().toString()),
                true);
        return count;
    }

    private static ServerPlayer playerOrFail(CommandSourceStack source) {
        if (source.getEntity() instanceof ServerPlayer player) {
            return player;
        }
        source.sendFailure(Component.translatable("mctradingpartners.command.player_only"));
        return null;
    }
}
