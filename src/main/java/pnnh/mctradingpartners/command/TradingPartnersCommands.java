package pnnh.mctradingpartners.command;

import java.util.UUID;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import pnnh.mctradingpartners.config.TradingConfig;
import pnnh.mctradingpartners.network.OpenEditorPayload;
import pnnh.mctradingpartners.shop.PlayerRefResolver;
import pnnh.mctradingpartners.shop.ServerShopCatalog;
import pnnh.mctradingpartners.shop.ServerShopStore;
import pnnh.mctradingpartners.shop.ShopAccess;
import pnnh.mctradingpartners.shop.ShopIdRules;
import pnnh.mctradingpartners.shop.ShopPaths;
import pnnh.mctradingpartners.shop.ShopScope;
import pnnh.mctradingpartners.shop.codec.TshopCodec;
import pnnh.mctradingpartners.shop.model.SystemShop;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /mctp editor ...} · {@code /mctp reloadshops}
 */
public final class TradingPartnersCommands {
    private TradingPartnersCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("mctp");

        // /mctp editor <shopId>  → personal self
        // /mctp editor personal <shopId>
        // /mctp editor personal <player> <shopId>
        // /mctp editor system <shopId>
        root.then(Commands.literal("editor")
                .then(Commands.literal("personal")
                        .then(Commands.argument("shopOrPlayer", StringArgumentType.string())
                                .executes(ctx -> openPersonalSelfOrAmbiguous(
                                        ctx.getSource(),
                                        StringArgumentType.getString(ctx, "shopOrPlayer")))
                                .then(Commands.argument("shopId", StringArgumentType.string())
                                        .executes(ctx -> openPersonalOther(
                                                ctx.getSource(),
                                                StringArgumentType.getString(ctx, "shopOrPlayer"),
                                                StringArgumentType.getString(ctx, "shopId"))))))
                .then(Commands.literal("system")
                        .then(Commands.argument("shopId", StringArgumentType.string())
                                .executes(ctx -> openSystem(
                                        ctx.getSource(),
                                        StringArgumentType.getString(ctx, "shopId")))))
                .then(Commands.argument("shopId", StringArgumentType.string())
                        .executes(ctx -> openPersonalSelf(
                                ctx.getSource(),
                                StringArgumentType.getString(ctx, "shopId")))));

        root.then(Commands.literal("reloadshops")
                .requires(source -> source.hasPermission(TradingConfig.MANAGE_PERMISSION_LEVEL.get()))
                .executes(ctx -> reloadShops(ctx.getSource())));

        dispatcher.register(root);
    }

    private static int openPersonalSelfOrAmbiguous(CommandSourceStack source, String shopId) {
        return openPersonalSelf(source, shopId);
    }

    private static int openPersonalSelf(CommandSourceStack source, String shopId) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("mctradingpartners.command.player_only"));
            return 0;
        }
        return openAndSend(source, player, ShopScope.PERSONAL, player.getUUID(), shopId);
    }

    private static int openPersonalOther(CommandSourceStack source, String playerRef, String shopId) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("mctradingpartners.command.player_only"));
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
        return openAndSend(source, player, ShopScope.PERSONAL, resolved.get(), shopId);
    }

    private static int openSystem(CommandSourceStack source, String shopId) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("mctradingpartners.command.player_only"));
            return 0;
        }
        int level = TradingConfig.MANAGE_PERMISSION_LEVEL.get();
        if (!player.hasPermissions(level)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.system_denied", level));
            return 0;
        }
        return openAndSend(source, player, ShopScope.SYSTEM, null, shopId);
    }

    private static int openAndSend(
            CommandSourceStack source,
            ServerPlayer player,
            ShopScope scope,
            UUID ownerUuid,
            String rawShopId
    ) {
        String shopId = ShopPaths.normalizeId(rawShopId);
        if (!ShopIdRules.isValid(shopId)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.invalid_shop_id"));
            return 0;
        }
        boolean manage = player.hasPermissions(TradingConfig.MANAGE_PERMISSION_LEVEL.get());
        if (!ShopAccess.canEdit(player.getUUID(), manage, scope, ownerUuid)) {
            source.sendFailure(Component.translatable("mctradingpartners.status.open_denied"));
            return 0;
        }
        try {
            SystemShop shop = ServerShopStore.loadOrCreate(scope, ownerUuid, shopId);
            String text = TshopCodec.format(shop);
            OpenEditorPayload.sendTo(
                    player,
                    scope.wire(),
                    ownerUuid == null ? "" : ownerUuid.toString(),
                    shopId,
                    text);
            source.sendSuccess(() -> Component.translatable("mctradingpartners.command.opening"), true);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
            return 0;
        }
    }

    private static int reloadShops(CommandSourceStack source) {
        int count = ServerShopCatalog.reload();
        source.sendSuccess(
                () -> Component.translatable(
                        "mctradingpartners.command.reloaded_shops",
                        count,
                        ServerShopCatalog.root().toAbsolutePath().toString()),
                true);
        return count;
    }
}
