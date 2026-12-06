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
        PayloadRegistrar registrar = event.registrar(MCTradingPartners.MOD_ID).versioned("6");
        registrar.playToClient(OpenEditorPayload.TYPE, OpenEditorPayload.STREAM_CODEC, ModNetwork::handleOpenEditor);
        registrar.playToClient(OpenShopListPayload.TYPE, OpenShopListPayload.STREAM_CODEC, ModNetwork::handleOpenShopList);
        registrar.playToServer(SaveShopPayload.TYPE, SaveShopPayload.STREAM_CODEC, SaveShopPayload::handle);
        registrar.playToClient(SaveShopResultPayload.TYPE, SaveShopResultPayload.STREAM_CODEC, SaveShopResultPayload::handle);
        registrar.playToServer(CreateShopPayload.TYPE, CreateShopPayload.STREAM_CODEC, CreateShopPayload::handle);
        registrar.playToServer(DeleteShopPayload.TYPE, DeleteShopPayload.STREAM_CODEC, DeleteShopPayload::handle);
        registrar.playToServer(RequestShopListPayload.TYPE, RequestShopListPayload.STREAM_CODEC, RequestShopListPayload::handle);
        registrar.playToServer(OpenShopFromListPayload.TYPE, OpenShopFromListPayload.STREAM_CODEC, OpenShopFromListPayload::handle);
        registrar.playToClient(OpenTradePayload.TYPE, OpenTradePayload.STREAM_CODEC, ModNetwork::handleOpenTrade);
        registrar.playToServer(TradeActionPayload.TYPE, TradeActionPayload.STREAM_CODEC, TradeActionPayload::handle);
        registrar.playToClient(OpenExchangePayload.TYPE, OpenExchangePayload.STREAM_CODEC, ModNetwork::handleOpenExchange);
        registrar.playToServer(RequestExchangePayload.TYPE, RequestExchangePayload.STREAM_CODEC, RequestExchangePayload::handle);
        registrar.playToServer(ExchangeActionPayload.TYPE, ExchangeActionPayload.STREAM_CODEC, ExchangeActionPayload::handle);
    }

    private static void handleOpenEditor(OpenEditorPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ClientOpenEditor.open(
                        payload.scope(),
                        payload.ownerUuid(),
                        payload.shopId(),
                        payload.tshopText());
            }
        });
    }

    private static void handleOpenShopList(OpenShopListPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ClientOpenEditor.openList(payload.scope(), payload.ownerUuid(), payload.entries(), payload.trade());
            }
        });
    }

    private static void handleOpenTrade(OpenTradePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ClientOpenEditor.openTrade(payload.ownerUuid(), payload.shopId(), payload.tshopText(), payload.ownerView());
            }
        });
    }

    private static void handleOpenExchange(OpenExchangePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ClientOpenEditor.openExchange(payload.availableCopper());
            }
        });
    }
}
