package pnnh.mctradingpartners.network;

import pnnh.mctradingpartners.MCTradingPartners;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** S2C: open the personal-shop trade screen. */
public record OpenTradePayload(String ownerUuid, String shopId, String tshopText, boolean ownerView)
        implements CustomPacketPayload {
    public static final Type<OpenTradePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MCTradingPartners.MOD_ID, "open_trade"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenTradePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, OpenTradePayload::ownerUuid,
                    ByteBufCodecs.STRING_UTF8, OpenTradePayload::shopId,
                    ByteBufCodecs.STRING_UTF8, OpenTradePayload::tshopText,
                    ByteBufCodecs.BOOL, OpenTradePayload::ownerView,
                    OpenTradePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void sendTo(ServerPlayer player, String ownerUuid, String shopId, String tshopText, boolean ownerView) {
        PacketDistributor.sendToPlayer(player, new OpenTradePayload(ownerUuid, shopId, tshopText, ownerView));
    }
}
