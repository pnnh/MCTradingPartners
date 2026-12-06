package pnnh.mctradingpartners.network;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.shop.CurrencyExchangeService;
import pnnh.mctradingpartners.shop.SurvivalGate;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** C2S: request opening the currency exchange screen. */
public record RequestExchangePayload() implements CustomPacketPayload {
    public static final Type<RequestExchangePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MCTradingPartners.MOD_ID, "request_exchange"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RequestExchangePayload> STREAM_CODEC =
            StreamCodec.unit(new RequestExchangePayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void send() {
        PacketDistributor.sendToServer(new RequestExchangePayload());
    }

    public static void handle(RequestExchangePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!SurvivalGate.allowed(player)) {
                player.sendSystemMessage(Component.translatable("mctradingpartners.status.survival_only"));
                return;
            }
            CurrencyExchangeService.open(player);
        });
    }
}
