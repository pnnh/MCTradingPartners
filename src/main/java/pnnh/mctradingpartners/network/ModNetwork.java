package pnnh.mctradingpartners.network;

import pnnh.mctradingpartners.MCTradingPartners;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModNetwork {
    private ModNetwork() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(ModNetwork::onRegisterPayloads);
    }

    private static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(MCTradingPartners.MOD_ID).versioned("9");
        registrar.playToClient(OpenEditorPayload.TYPE, OpenEditorPayload.STREAM_CODEC, ModNetwork::handleOpenEditor);
        registrar.playToServer(SaveShopPayload.TYPE, SaveShopPayload.STREAM_CODEC, SaveShopPayload::handle);
        registrar.playToClient(SaveShopResultPayload.TYPE, SaveShopResultPayload.STREAM_CODEC, SaveShopResultPayload::handle);
        registrar.playToClient(OpenTradePayload.TYPE, OpenTradePayload.STREAM_CODEC, ModNetwork::handleOpenTrade);
        registrar.playToServer(TradeActionPayload.TYPE, TradeActionPayload.STREAM_CODEC, TradeActionPayload::handle);
        registrar.playToClient(
                OpenDeleteConfirmPayload.TYPE,
                OpenDeleteConfirmPayload.STREAM_CODEC,
                ModNetwork::handleOpenDeleteConfirm);
        registrar.playToServer(ConfirmDeletePayload.TYPE, ConfirmDeletePayload.STREAM_CODEC, ConfirmDeletePayload::handle);
    }

    private static void handleOpenEditor(OpenEditorPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ClientOpenEditor.open(payload.shopId(), payload.tshopText());
            }
        });
    }

    private static void handleOpenTrade(OpenTradePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ClientOpenEditor.openTrade(payload.shopId(), payload.tshopText());
            }
        });
    }

    private static void handleOpenDeleteConfirm(OpenDeleteConfirmPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ClientOpenEditor.openDeleteConfirm(payload.shopId(), payload.offerCount());
            }
        });
    }
}
