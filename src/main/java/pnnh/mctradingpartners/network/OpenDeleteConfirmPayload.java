package pnnh.mctradingpartners.network;

import pnnh.mctradingpartners.MCTradingPartners;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** S2C: ask the player to confirm deleting a system shop. */
public record OpenDeleteConfirmPayload(String shopId, int offerCount) implements CustomPacketPayload {
    public static final Type<OpenDeleteConfirmPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MCTradingPartners.MOD_ID, "open_delete_confirm"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenDeleteConfirmPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, OpenDeleteConfirmPayload::shopId,
                    ByteBufCodecs.VAR_INT, OpenDeleteConfirmPayload::offerCount,
                    OpenDeleteConfirmPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void sendTo(ServerPlayer player, String shopId, int offerCount) {
        PacketDistributor.sendToPlayer(player, new OpenDeleteConfirmPayload(
                shopId == null ? "" : shopId,
                Math.max(0, offerCount)));
    }
}
