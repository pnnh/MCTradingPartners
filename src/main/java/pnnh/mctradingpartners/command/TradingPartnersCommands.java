package pnnh.mctradingpartners.command;

import java.util.Optional;
import java.util.UUID;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import pnnh.mctradingpartners.config.TradingConfig;
import pnnh.mctradingpartners.network.ShopListActions;
import pnnh.mctradingpartners.shop.PlayerRefResolver;
import pnnh.mctradingpartners.shop.ServerShopCatalog;
import pnnh.mctradingpartners.shop.ShopIdRules;
import pnnh.mctradingpartners.shop.ShopPaths;
import pnnh.mctradingpartners.shop.ShopScope;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /mctp editor ...} · {@code /mctp open ...} · {@code /mctp exchange} · {@code /mctp reloadshops}
 */
public final class TradingPartnersCommands {
    private TradingPartnersCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("mctp");

        root.then(Commands.literal("editor")
                .executes(ctx -> openPersonalList(ctx.getSource()))
                .then(Commands.literal("personal")
                        .executes(ctx -> openPersonalList(ctx.getSource()))
                        .then(Commands.argument("shopOrPlayer", StringArgumentType.string())
                                .executes(ctx -> openPersonalAmbiguous(
                                        ctx.getSource(),
                                        StringArgumentType.getString(ctx, "shopOrPlayer")))
                                .then(Commands.argument("shopId", StringArgumentType.string())
                                        .executes(ctx -> openPersonalOther(
                                                ctx.getSource(),
                                                StringArgumentType.getString(ctx, "shopOrPlayer"),
                                                StringArgumentType.getString(ctx, "shopId"))))))
                .then(Commands.literal("system")
                        .executes(ctx -> openSystemList(ctx.getSource()))
                        .then(Commands.argument("shopId", StringArgumentType.string())
                                .executes(ctx -> openSystem(
                                        ctx.getSource(),
                                        StringArgumentType.getString(ctx, "shopId")))))
                .then(Commands.argument("shopId", StringArgumentType.string())
                        .executes(ctx -> openPersonalSelf(
                                ctx.getSource(),
                                StringArgumentType.getString(ctx, "shopId")))));

        root.then(Commands.literal("open")
                .executes(ctx -> tradeList(ctx.getSource(), null))
                .then(Commands.literal("personal")
                        .executes(ctx -> tradeList(ctx.getSource(), null))
                        .then(Commands.argument("shopOrPlayer", StringArgumentType.string())
                                .executes(ctx -> tradeAmbiguous(
                                        ctx.getSource(), StringArgumentType.getString(ctx, "shopOrPlayer")))
                                .then(Commands.argument("shopId", StringArgumentType.string())
                                        .executes(ctx -> tradeOther(
                                                ctx.getSource(),
                                                StringArgumentType.getString(ctx, "shopOrPlayer"),
                                                StringArgumentType.getString(ctx, "shopId"))))))
                .then(Commands.literal("system")
                        .executes(ctx -> tradeSystemList(ctx.getSource()))
                        .then(Commands.argument("shopId", StringArgumentType.string())
                                .executes(ctx -> tradeSystem(
                                        ctx.getSource(), StringArgumentType.getString(ctx, "shopId")))))
                .then(Commands.argument("shopId", StringArgumentType.string())
                        .executes(ctx -> tradeSelf(ctx.getSource(), StringArgumentType.getString(ctx, "shopId")))));

        root.then(Commands.literal("reloadshops")
                .requires(source -> source.hasPermission(TradingConfig.MANAGE_PERMISSION_LEVEL.get()))
                .executes(ctx -> reloadShops(ctx.getSource())));

        root.then(Commands.literal("exchange")
                .executes(ctx -> openExchange(ctx.getSource())));

        dispatcher.register(root);
    }

    private static int openExchange(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("mctradingpartners.command.player_only"));
            return 0;
        }
        if (!pnnh.mctradingpartners.shop.SurvivalGate.allowed(player)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.survival_only"));
            return 0;
        }
        pnnh.mctradingpartners.shop.CurrencyExchangeService.open(player);
        source.sendSuccess(() -> Component.translatable("mctradingpartners.command.opening_exchange"), true);
        return 1;
    }

    private static int openPersonalList(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("mctradingpartners.command.player_only"));
            return 0;
        }
        if (!pnnh.mctradingpartners.shop.SurvivalGate.allowed(player)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.survival_only"));
            return 0;
        }
        try {
            ShopListActions.sendList(player, ShopScope.PERSONAL, player.getUUID());
            source.sendSuccess(() -> Component.translatable("mctradingpartners.command.opening_list"), true);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
            return 0;
        }
    }

    private static int openSystemList(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("mctradingpartners.command.player_only"));
            return 0;
        }
        if (!pnnh.mctradingpartners.shop.SurvivalGate.allowed(player)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.survival_only"));
            return 0;
        }
        int level = TradingConfig.MANAGE_PERMISSION_LEVEL.get();
        if (!player.hasPermissions(level)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.system_denied", level));
            return 0;
        }
        try {
            ShopListActions.sendList(player, ShopScope.SYSTEM, null);
            source.sendSuccess(() -> Component.translatable("mctradingpartners.command.opening_list"), true);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
            return 0;
        }
    }

    /**
     * Ambiguous single token after {@code personal}:
     * resolvable player → manage list (OP) / deny (non-OP);
     * else valid shopId → open own shop;
     * else fail.
     */
    private static int openPersonalAmbiguous(CommandSourceStack source, String token) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("mctradingpartners.command.player_only"));
            return 0;
        }
        if (!pnnh.mctradingpartners.shop.SurvivalGate.allowed(player)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.survival_only"));
            return 0;
        }
        Optional<UUID> asPlayer = PlayerRefResolver.resolve(source.getServer(), token);
        if (asPlayer.isPresent()) {
            if (asPlayer.get().equals(player.getUUID())) {
                return openPersonalList(source);
            }
            int level = TradingConfig.MANAGE_PERMISSION_LEVEL.get();
            if (!player.hasPermissions(level)) {
                source.sendFailure(Component.translatable("mctradingpartners.status.manage_denied", level));
                return 0;
            }
            try {
                ShopListActions.sendList(player, ShopScope.PERSONAL, asPlayer.get());
                source.sendSuccess(() -> Component.translatable("mctradingpartners.command.opening_list"), true);
                return 1;
            } catch (Exception e) {
                source.sendFailure(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
                return 0;
            }
        }
        String shopId = ShopPaths.normalizeId(token);
        if (ShopIdRules.isValid(shopId)) {
            return openPersonalSelf(source, shopId);
        }
        source.sendFailure(Component.translatable("mctradingpartners.status.player_unresolved", token));
        return 0;
    }

    private static int openPersonalSelf(CommandSourceStack source, String shopId) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("mctradingpartners.command.player_only"));
            return 0;
        }
        if (!pnnh.mctradingpartners.shop.SurvivalGate.allowed(player)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.survival_only"));
            return 0;
        }
        try {
            ShopListActions.openEditor(player, ShopScope.PERSONAL, player.getUUID(), shopId);
            source.sendSuccess(() -> Component.translatable("mctradingpartners.command.opening"), true);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
            return 0;
        }
    }

    private static int openPersonalOther(CommandSourceStack source, String playerRef, String shopId) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("mctradingpartners.command.player_only"));
            return 0;
        }
        if (!pnnh.mctradingpartners.shop.SurvivalGate.allowed(player)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.survival_only"));
            return 0;
        }
        int level = TradingConfig.MANAGE_PERMISSION_LEVEL.get();
        if (!player.hasPermissions(level)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.manage_denied", level));
            return 0;
        }
        var resolved = PlayerRefResolver.resolve(source.getServer(), playerRef);
        if (resolved.isEmpty()) {
            source.sendFailure(Component.translatable("mctradingpartners.status.player_unresolved", playerRef));
            return 0;
        }
        try {
            ShopListActions.openEditor(player, ShopScope.PERSONAL, resolved.get(), shopId);
            source.sendSuccess(() -> Component.translatable("mctradingpartners.command.opening"), true);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
            return 0;
        }
    }

    private static int openSystem(CommandSourceStack source, String shopId) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("mctradingpartners.command.player_only"));
            return 0;
        }
        if (!pnnh.mctradingpartners.shop.SurvivalGate.allowed(player)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.survival_only"));
            return 0;
        }
        int level = TradingConfig.MANAGE_PERMISSION_LEVEL.get();
        if (!player.hasPermissions(level)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.system_denied", level));
            return 0;
        }
        try {
            ShopListActions.openEditor(player, ShopScope.SYSTEM, null, shopId);
            source.sendSuccess(() -> Component.translatable("mctradingpartners.command.opening"), true);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
            return 0;
        }
    }

    private static int reloadShops(CommandSourceStack source) {
        if (source.getEntity() instanceof ServerPlayer player
                && !pnnh.mctradingpartners.shop.SurvivalGate.allowed(player)) {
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

    private static int tradeSystemList(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("mctradingpartners.command.player_only"));
            return 0;
        }
        if (!pnnh.mctradingpartners.shop.SurvivalGate.allowed(player)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.survival_only"));
            return 0;
        }
        try {
            pnnh.mctradingpartners.network.ShopListActions.sendSystemTradeList(player);
            source.sendSuccess(() -> Component.translatable("mctradingpartners.command.opening_list"), true);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
            return 0;
        }
    }

    private static int tradeSystem(CommandSourceStack source, String shopId) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("mctradingpartners.command.player_only"));
            return 0;
        }
        if (!pnnh.mctradingpartners.shop.SurvivalGate.allowed(player)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.survival_only"));
            return 0;
        }
        try {
            pnnh.mctradingpartners.network.ShopListActions.openTrade(
                    player, pnnh.mctradingpartners.shop.ShopScope.SYSTEM, null, shopId);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
            return 0;
        }
    }

    private static int tradeList(CommandSourceStack source, java.util.UUID owner) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("mctradingpartners.command.player_only"));
            return 0;
        }
        if (!pnnh.mctradingpartners.shop.SurvivalGate.allowed(player)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.survival_only"));
            return 0;
        }
        java.util.UUID target = owner == null ? player.getUUID() : owner;
        try {
            pnnh.mctradingpartners.network.ShopListActions.sendTradeList(player, target);
            source.sendSuccess(() -> Component.translatable("mctradingpartners.command.opening_list"), true);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
            return 0;
        }
    }

    private static int tradeSelf(CommandSourceStack source, String shopId) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("mctradingpartners.command.player_only"));
            return 0;
        }
        if (!pnnh.mctradingpartners.shop.SurvivalGate.allowed(player)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.survival_only"));
            return 0;
        }
        try {
            pnnh.mctradingpartners.network.ShopListActions.openTrade(player, player.getUUID(), shopId);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
            return 0;
        }
    }

    private static int tradeAmbiguous(CommandSourceStack source, String token) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("mctradingpartners.command.player_only"));
            return 0;
        }
        if (!pnnh.mctradingpartners.shop.SurvivalGate.allowed(player)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.survival_only"));
            return 0;
        }
        java.util.Optional<java.util.UUID> asPlayer = PlayerRefResolver.resolve(source.getServer(), token);
        if (asPlayer.isPresent()) {
            return tradeList(source, asPlayer.get());
        }
        if (ShopIdRules.isValid(ShopPaths.normalizeId(token))) {
            return tradeSelf(source, token);
        }
        source.sendFailure(Component.translatable("mctradingpartners.status.player_unresolved", token));
        return 0;
    }

    private static int tradeOther(CommandSourceStack source, String playerRef, String shopId) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("mctradingpartners.command.player_only"));
            return 0;
        }
        if (!pnnh.mctradingpartners.shop.SurvivalGate.allowed(player)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.survival_only"));
            return 0;
        }
        var resolved = PlayerRefResolver.resolve(source.getServer(), playerRef);
        if (resolved.isEmpty()) {
            source.sendFailure(Component.translatable("mctradingpartners.status.player_unresolved", playerRef));
            return 0;
        }
        try {
            pnnh.mctradingpartners.network.ShopListActions.openTrade(player, resolved.get(), shopId);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
            return 0;
        }
    }
}
