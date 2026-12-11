package pnnh.mctradingpartners.network;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.shop.ShopTradeService;
import pnnh.mctradingpartners.shop.SurvivalGate;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.server.level.ServerPlayer;

/** C2S: open, list, buy, or sell a system shop. */
public record TradeActionPayload(
        String action,
        String shopId,
        String target,
        int qty
) implements CustomPacketPayload {
    public static final Type<TradeActionPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MCTradingPartners.MOD_ID, "trade_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TradeActionPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, TradeActionPayload::action,
                    ByteBufCodecs.STRING_UTF8, TradeActionPayload::shopId,
                    ByteBufCodecs.STRING_UTF8, TradeActionPayload::target,
                    ByteBufCodecs.VAR_INT, TradeActionPayload::qty,
                    TradeActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void send(String action, String shopId, String target, int qty) {
        PacketDistributor.sendToServer(new TradeActionPayload(action, shopId, target, qty));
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
            String error = switch (payload.action()) {
                case "open" -> {
                    try {
                        ShopListActions.openTrade(player, payload.shopId());
                    } catch (Exception e) {
                        player.sendSystemMessage(Component.translatable(
                                "mctradingpartners.status.load_failed", e.getMessage()));
                    }
                    yield "silent";
                }
                case "list" -> {
                    try {
                        ShopListActions.sendTradeList(player);
                    } catch (Exception e) {
                        player.sendSystemMessage(Component.translatable(
                                "mctradingpartners.status.load_failed", e.getMessage()));
                    }
                    yield "silent";
                }
                case "buy" -> ShopTradeService.buy(
                        player, payload.shopId(), payload.target(), payload.qty());
                case "sell" -> ShopTradeService.sell(
                        player, payload.shopId(), payload.target(), payload.qty());
                default -> "mctradingpartners.status.missing_offer";
            };
            if ("silent".equals(error)) {
                return;
            }
            if (error == null || error.isEmpty()) {
                player.sendSystemMessage(Component.translatable("mctradingpartners.status.trade_ok"));
                try {
                    ShopListActions.openTrade(player, payload.shopId());
                } catch (Exception e) {
                    player.sendSystemMessage(Component.translatable(
                            "mctradingpartners.status.load_failed", e.getMessage()));
                }
            } else if (error.endsWith("save_failed") || error.endsWith("load_failed")) {
                player.sendSystemMessage(Component.translatable(error, ""));
            } else {
                player.sendSystemMessage(Component.translatable(error));
            }
        });
    }
}
