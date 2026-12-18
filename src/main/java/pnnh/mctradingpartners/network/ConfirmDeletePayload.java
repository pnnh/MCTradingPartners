package pnnh.mctradingpartners.network;

import pnnh.mctradingpartners.MCTradingPartners;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** C2S: player confirmed deletion of a system shop. */
public record ConfirmDeletePayload(String shopId) implements CustomPacketPayload {
    public static final Type<ConfirmDeletePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MCTradingPartners.MOD_ID, "confirm_delete"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConfirmDeletePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, ConfirmDeletePayload::shopId,
                    ConfirmDeletePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void send(String shopId) {
        PacketDistributor.sendToServer(new ConfirmDeletePayload(shopId == null ? "" : shopId));
    }

    public static void handle(ConfirmDeletePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            String error = ShopListActions.deleteShop(player, payload.shopId());
            if (error == null || error.isEmpty()) {
                player.sendSystemMessage(Component.translatable(
                        "mctradingpartners.status.shop_deleted", payload.shopId()));
            } else if (error.endsWith("shop_not_found") || error.endsWith("delete_failed")) {
                player.sendSystemMessage(Component.translatable(error, payload.shopId()));
            } else {
                player.sendSystemMessage(Component.translatable(error));
            }
        });
    }
}
