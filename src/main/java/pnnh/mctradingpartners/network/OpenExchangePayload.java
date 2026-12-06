package pnnh.mctradingpartners.network;

import pnnh.mctradingpartners.MCTradingPartners;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** S2C: open the currency exchange screen with the player's available copper. */
public record OpenExchangePayload(long availableCopper) implements CustomPacketPayload {
    public static final Type<OpenExchangePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MCTradingPartners.MOD_ID, "open_exchange"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenExchangePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_LONG, OpenExchangePayload::availableCopper,
                    OpenExchangePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void sendTo(ServerPlayer player, long availableCopper) {
        PacketDistributor.sendToPlayer(player, new OpenExchangePayload(availableCopper));
    }
}
