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

/** C2S: refresh / reopen shop list for a context. */
public record RequestShopListPayload(String scope, String ownerUuid) implements CustomPacketPayload {
    public static final Type<RequestShopListPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MCTradingPartners.MOD_ID, "request_shop_list"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RequestShopListPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, RequestShopListPayload::scope,
                    ByteBufCodecs.STRING_UTF8, RequestShopListPayload::ownerUuid,
                    RequestShopListPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void send(String scope, String ownerUuid) {
        PacketDistributor.sendToServer(new RequestShopListPayload(
                scope == null ? "personal" : scope,
                ownerUuid == null ? "" : ownerUuid));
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
                ShopScope scope = ShopScope.fromWire(payload.scope());
                UUID owner = ShopListActions.resolveOwnerForWrite(player, scope, payload.ownerUuid());
                ShopListActions.sendList(player, scope, owner);
            } catch (IllegalArgumentException e) {
                player.sendSystemMessage(Component.translatable(
                        "mctradingpartners.status.player_unresolved", payload.ownerUuid()));
            } catch (Exception e) {
                MCTradingPartners.LOGGER.warn("Request shop list failed: {}", e.toString());
                player.sendSystemMessage(Component.translatable(
                        "mctradingpartners.status.load_failed", e.getMessage()));
            }
        });
    }
}
