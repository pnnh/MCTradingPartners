package pnnh.mctradingpartners.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import pnnh.mctradingpartners.config.TradingConfig;
import pnnh.mctradingpartners.network.ShopListActions;
import pnnh.mctradingpartners.shop.ServerShopCatalog;
import pnnh.mctradingpartners.shop.ServerShopStore;
import pnnh.mctradingpartners.shop.ShopIdRules;
import pnnh.mctradingpartners.shop.ShopPaths;
import pnnh.mctradingpartners.shop.SurvivalGate;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /mctp open <shopId>} · {@code /mctp editor <shopId>} · {@code /mctp delete <shopId>} ·
 * {@code /mctp reloadshops}.
 */
public final class TradingPartnersCommands {
    private TradingPartnersCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("mctp");

        root.then(Commands.literal("editor")
                .then(Commands.argument("shopId", StringArgumentType.string())
                        .executes(ctx -> openEditor(
                                ctx.getSource(),
                                StringArgumentType.getString(ctx, "shopId")))));

        root.then(Commands.literal("open")
                .then(Commands.argument("shopId", StringArgumentType.string())
                        .executes(ctx -> openTrade(
                                ctx.getSource(),
                                StringArgumentType.getString(ctx, "shopId")))));

        root.then(Commands.literal("delete")
                .then(Commands.argument("shopId", StringArgumentType.string())
                        .executes(ctx -> deleteShop(
                                ctx.getSource(),
                                StringArgumentType.getString(ctx, "shopId"),
                                false))
                        .then(Commands.literal("confirm")
                                .executes(ctx -> deleteShop(
                                        ctx.getSource(),
                                        StringArgumentType.getString(ctx, "shopId"),
                                        true)))));

        root.then(Commands.literal("reloadshops")
                .requires(source -> source.hasPermission(TradingConfig.MANAGE_PERMISSION_LEVEL.get()))
                .executes(ctx -> reloadShops(ctx.getSource())));

        dispatcher.register(root);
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
            if (!ShopListActions.openEditor(player, shopId)) {
                return 0;
            }
            source.sendSuccess(() -> Component.translatable("mctradingpartners.command.opening"), true);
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
            if (!ShopListActions.openTrade(player, shopId)) {
                return 0;
            }
            source.sendSuccess(
                    () -> Component.translatable("mctradingpartners.command.opening_trade", shopId),
                    false);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
            return 0;
        }
    }

    private static int deleteShop(CommandSourceStack source, String shopId, boolean confirmed) {
        int level = TradingConfig.MANAGE_PERMISSION_LEVEL.get();
        if (!source.hasPermission(level)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.system_denied", level));
            return 0;
        }
        String id = ShopPaths.normalizeId(shopId);
        if (!ShopIdRules.isValid(id)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.invalid_shop_id"));
            return 0;
        }
        ServerPlayer player = source.getEntity() instanceof ServerPlayer serverPlayer ? serverPlayer : null;
        if (player != null && !SurvivalGate.allowed(player)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.survival_only"));
            return 0;
        }
        if (!ServerShopStore.exists(id)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.shop_not_found", id));
            return 0;
        }
        if (player != null && !confirmed) {
            try {
                ShopListActions.openDeleteConfirm(player, id);
                return 1;
            } catch (Exception e) {
                source.sendFailure(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
                return 0;
            }
        }
        if (!confirmed) {
            source.sendFailure(Component.translatable("mctradingpartners.command.delete_needs_confirm", id));
            return 0;
        }
        try {
            if (!ServerShopStore.delete(id)) {
                source.sendFailure(Component.translatable("mctradingpartners.status.shop_not_found", id));
                return 0;
            }
            ServerShopCatalog.reload();
            source.sendSuccess(() -> Component.translatable("mctradingpartners.status.shop_deleted", id), true);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.translatable("mctradingpartners.status.delete_failed", e.getMessage()));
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
