package pnnh.mctradingpartners.network;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.shop.SurvivalGate;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** C2S: refresh the system shop editor list. */
public record RequestShopListPayload() implements CustomPacketPayload {
    public static final Type<RequestShopListPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MCTradingPartners.MOD_ID, "request_shop_list"));

    public static final RequestShopListPayload INSTANCE = new RequestShopListPayload();

    public static final StreamCodec<RegistryFriendlyByteBuf, RequestShopListPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void send() {
        PacketDistributor.sendToServer(INSTANCE);
    }

    public static void handle(RequestShopListPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!SurvivalGate.allowed(player)) {
                player.sendSystemMessage(Component.translatable("mctradingpartners.status.survival_only"));
                return;
            }
            try {
                ShopListActions.sendList(player);
            } catch (Exception e) {
                MCTradingPartners.LOGGER.warn("Request shop list failed: {}", e.toString());
                player.sendSystemMessage(Component.translatable(
                        "mctradingpartners.status.load_failed", e.getMessage()));
            }
        });
    }
}
