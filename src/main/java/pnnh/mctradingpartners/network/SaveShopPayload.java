package pnnh.mctradingpartners.network;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.config.TradingConfig;
import pnnh.mctradingpartners.shop.ServerShopCatalog;
import pnnh.mctradingpartners.shop.ServerShopStore;
import pnnh.mctradingpartners.shop.ShopAccess;
import pnnh.mctradingpartners.shop.ShopIdRules;
import pnnh.mctradingpartners.shop.ShopLedgerMerge;
import pnnh.mctradingpartners.shop.ShopPaths;
import pnnh.mctradingpartners.shop.ShopPriceRules;
import pnnh.mctradingpartners.shop.SurvivalGate;
import pnnh.mctradingpartners.shop.codec.TshopCodec;
import pnnh.mctradingpartners.shop.model.SystemShop;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * C2S: save the open system shop to authoritative storage.
 */
public record SaveShopPayload(String shopId, String tshopText) implements CustomPacketPayload {
    public static final Type<SaveShopPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MCTradingPartners.MOD_ID, "save_shop"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SaveShopPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, SaveShopPayload::shopId,
                    ByteBufCodecs.STRING_UTF8, SaveShopPayload::tshopText,
                    SaveShopPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void send(String shopId, String tshopText) {
        PacketDistributor.sendToServer(new SaveShopPayload(
                shopId == null ? "" : shopId,
                tshopText == null ? "" : tshopText));
    }

    public static void handle(SaveShopPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!SurvivalGate.allowed(player)) {
                SaveShopResultPayload.sendTo(player, false,
                        Component.translatable("mctradingpartners.status.survival_only").getString());
                return;
            }
            String shopId = ShopPaths.normalizeId(payload.shopId());
            if (!ShopIdRules.isValid(shopId)) {
                SaveShopResultPayload.sendTo(player, false,
                        Component.translatable("mctradingpartners.status.invalid_shop_id").getString());
                return;
            }
            boolean manage = player.hasPermissions(TradingConfig.MANAGE_PERMISSION_LEVEL.get());
            if (!ShopAccess.canEdit(player.getUUID(), manage)) {
                SaveShopResultPayload.sendTo(player, false,
                        Component.translatable("mctradingpartners.status.save_denied").getString());
                return;
            }
            try {
                SystemShop incoming = TshopCodec.parse(payload.tshopText());
                String violation = ShopPriceRules.violation(incoming);
                if (!violation.isEmpty()) {
                    SaveShopResultPayload.sendTo(player, false, Component.translatable(violation).getString());
                    return;
                }
                SystemShop toSave;
                if (ServerShopStore.exists(shopId)) {
                    toSave = ShopLedgerMerge.merge(ServerShopStore.load(shopId), incoming);
                    violation = ShopPriceRules.violation(toSave);
                    if (!violation.isEmpty()) {
                        SaveShopResultPayload.sendTo(player, false, Component.translatable(violation).getString());
                        return;
                    }
                } else {
                    toSave = incoming;
                    toSave.setId(shopId);
                    toSave.setCashierCopper(0L);
                    toSave.setSchemaVersion(SystemShop.LEDGER_VERSION);
                }
                ServerShopStore.save(shopId, toSave);
                ServerShopCatalog.reload();
                MCTradingPartners.LOGGER.info(
                        "Save system shop ok id={} by={}",
                        shopId, player.getGameProfile().getName());
                SaveShopResultPayload.sendTo(player, true,
                        Component.translatable("mctradingpartners.status.saved_remote", shopId).getString());
            } catch (Exception e) {
                MCTradingPartners.LOGGER.warn("Save shop failed id={}: {}", shopId, e.toString());
                SaveShopResultPayload.sendTo(player, false,
                        Component.translatable("mctradingpartners.status.save_failed", e.getMessage()).getString());
            }
        });
    }
}
