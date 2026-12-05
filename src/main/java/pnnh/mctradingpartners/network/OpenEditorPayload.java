package pnnh.mctradingpartners.network;

import pnnh.mctradingpartners.MCTradingPartners;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * S2C: open editor with authoritative shop body.
 */
public record OpenEditorPayload(
        String scope,
        String ownerUuid,
        String shopId,
        String tshopText
) implements CustomPacketPayload {
    public static final Type<OpenEditorPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MCTradingPartners.MOD_ID, "open_editor"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenEditorPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, OpenEditorPayload::scope,
                    ByteBufCodecs.STRING_UTF8, OpenEditorPayload::ownerUuid,
                    ByteBufCodecs.STRING_UTF8, OpenEditorPayload::shopId,
                    ByteBufCodecs.STRING_UTF8, OpenEditorPayload::tshopText,
                    OpenEditorPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void sendTo(
            ServerPlayer player,
            String scope,
            String ownerUuid,
            String shopId,
            String tshopText
    ) {
        PacketDistributor.sendToPlayer(player, new OpenEditorPayload(
                scope == null ? "personal" : scope,
                ownerUuid == null ? "" : ownerUuid,
                shopId == null ? "" : shopId,
                tshopText == null ? "" : tshopText));
    }
}
