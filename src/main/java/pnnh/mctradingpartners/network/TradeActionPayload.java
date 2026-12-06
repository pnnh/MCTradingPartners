package pnnh.mctradingpartners.network;

import java.util.UUID;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.shop.ShopTradeService;
import pnnh.mctradingpartners.shop.SurvivalGate;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** C2S: buy, sell, deposit, withdraw money, or withdraw received items. */
public record TradeActionPayload(
        String action,
        String ownerUuid,
        String shopId,
        String target,
        int qty,
        String copper
) implements CustomPacketPayload {
    public static final Type<TradeActionPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MCTradingPartners.MOD_ID, "trade_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TradeActionPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, TradeActionPayload::action,
                    ByteBufCodecs.STRING_UTF8, TradeActionPayload::ownerUuid,
                    ByteBufCodecs.STRING_UTF8, TradeActionPayload::shopId,
                    ByteBufCodecs.STRING_UTF8, TradeActionPayload::target,
                    ByteBufCodecs.VAR_INT, TradeActionPayload::qty,
                    ByteBufCodecs.STRING_UTF8, TradeActionPayload::copper,
                    TradeActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void send(String action, String ownerUuid, String shopId, String target, int qty, String copper) {
        PacketDistributor.sendToServer(new TradeActionPayload(action, ownerUuid, shopId, target, qty, copper));
    }

    public static void handle(TradeActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!SurvivalGate.allowed(player)) {
                player.sendSystemMessage(Component.translatable("mctradingpartners.status.survival_only"));
                return;
            }
            UUID owner;
            try {
                owner = UUID.fromString(payload.ownerUuid().trim());
            } catch (IllegalArgumentException e) {
                player.sendSystemMessage(Component.translatable("mctradingpartners.status.player_unresolved", payload.ownerUuid()));
                return;
            }
            long copper = 0L;
            try {
                if (payload.copper() != null && !payload.copper().isBlank()) {
                    copper = Long.parseLong(payload.copper().trim());
                }
            } catch (NumberFormatException e) {
                player.sendSystemMessage(Component.translatable("mctradingpartners.status.bad_quantity"));
                return;
            }
            String error = switch (payload.action()) {
                case "open" -> {
                    try {
                        ShopListActions.openTrade(player, owner, payload.shopId());
                    } catch (Exception e) {
                        player.sendSystemMessage(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
                    }
                    yield "silent";
                }
                case "list" -> {
                    try {
                        ShopListActions.sendTradeList(player, owner);
                    } catch (Exception e) {
                        player.sendSystemMessage(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
                    }
                    yield "silent";
                }
                case "buy" -> ShopTradeService.buy(player, owner, payload.shopId(), payload.target(), payload.qty());
                case "sell" -> ShopTradeService.sell(player, owner, payload.shopId(), payload.target(), payload.qty());
                case "deposit" -> ShopTradeService.depositMoney(player, owner, payload.shopId(), copper);
                case "withdraw" -> ShopTradeService.withdrawMoney(player, owner, payload.shopId(), copper);
                case "withdraw_items" -> ShopTradeService.withdrawItems(player, owner, payload.shopId(), payload.target(), payload.qty());
                case "autolist" -> ShopTradeService.toggleAutoList(player, owner, payload.shopId(), payload.target());
                case "stock" -> {
                    if (!player.getUUID().equals(owner)) {
                        yield "mctradingpartners.status.save_denied";
                    }
                    player.openMenu(new net.minecraft.world.SimpleMenuProvider(
                            (id, inventory, ignored) -> new pnnh.mctradingpartners.shop.ShopStockMenu(
                                    id, inventory, owner.toString(), payload.shopId()),
                            Component.translatable("mctradingpartners.screen.stock.title")),
                            buf -> {
                                buf.writeUtf(owner.toString());
                                buf.writeUtf(payload.shopId());
                            });
                    yield "silent";
                }
                default -> "mctradingpartners.status.missing_offer";
            };
            if ("silent".equals(error)) {
                return;
            }
            if (error == null || error.isEmpty()) {
                player.sendSystemMessage(Component.translatable("mctradingpartners.status.trade_ok"));
                try {
                    ShopListActions.openTrade(player, owner, payload.shopId());
                } catch (Exception e) {
                    player.sendSystemMessage(Component.translatable("mctradingpartners.status.load_failed", e.getMessage()));
                }
            } else if (error.endsWith("save_failed") || error.endsWith("load_failed")) {
                player.sendSystemMessage(Component.translatable(error, ""));
            } else {
                player.sendSystemMessage(Component.translatable(error));
            }
        });
    }
}
