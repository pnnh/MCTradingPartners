package pnnh.mctradingpartners.network;

import pnnh.mctradingpartners.MCTradingPartners;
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

public record CreateShopPayload(String shopId) implements CustomPacketPayload {
    public static final Type<CreateShopPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MCTradingPartners.MOD_ID, "create_shop"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CreateShopPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, CreateShopPayload::shopId,
                    CreateShopPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void send(String shopId) {
        PacketDistributor.sendToServer(new CreateShopPayload(shopId == null ? "" : shopId));
    }

    public static void handle(CreateShopPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!SurvivalGate.allowed(player)) {
                player.sendSystemMessage(Component.translatable("mctradingpartners.status.survival_only"));
                return;
            }
            try {
                ShopListActions.createAndOpen(player, payload.shopId());
            } catch (Exception e) {
                MCTradingPartners.LOGGER.warn("Create shop failed: {}", e.toString());
                player.sendSystemMessage(Component.translatable(
                        "mctradingpartners.status.create_failed", e.getMessage()));
            }
        });
    }
}
