package pnnh.mctradingpartners.network;

import java.util.UUID;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.shop.ShopScope;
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

public record DeleteShopPayload(String scope, String ownerUuid, String shopId) implements CustomPacketPayload {
    public static final Type<DeleteShopPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MCTradingPartners.MOD_ID, "delete_shop"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DeleteShopPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, DeleteShopPayload::scope,
                    ByteBufCodecs.STRING_UTF8, DeleteShopPayload::ownerUuid,
                    ByteBufCodecs.STRING_UTF8, DeleteShopPayload::shopId,
                    DeleteShopPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void send(String scope, String ownerUuid, String shopId) {
        PacketDistributor.sendToServer(new DeleteShopPayload(
                scope == null ? "personal" : scope,
                ownerUuid == null ? "" : ownerUuid,
                shopId == null ? "" : shopId));
    }

    public static void handle(DeleteShopPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!SurvivalGate.allowed(player)) {
                player.sendSystemMessage(Component.translatable("mctradingpartners.status.survival_only"));
                return;
            }
            try {
                ShopScope scope = ShopScope.fromWire(payload.scope());
                UUID owner = ShopListActions.resolveOwnerForWrite(player, scope, payload.ownerUuid());
                ShopListActions.deleteAndRefresh(player, scope, owner, payload.shopId());
            } catch (IllegalArgumentException e) {
                player.sendSystemMessage(Component.translatable(
                        "mctradingpartners.status.player_unresolved", payload.ownerUuid()));
            } catch (Exception e) {
                MCTradingPartners.LOGGER.warn("Delete shop failed: {}", e.toString());
                player.sendSystemMessage(Component.translatable(
                        "mctradingpartners.status.delete_failed", e.getMessage()));
            }
        });
    }
}
