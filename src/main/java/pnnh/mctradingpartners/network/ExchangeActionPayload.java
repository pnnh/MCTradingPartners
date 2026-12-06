package pnnh.mctradingpartners.network;

import java.util.LinkedHashMap;
import java.util.Map;

import pnnh.mctradingpartners.MCTradingPartners;
import pnnh.mctradingpartners.shop.CurrencyExchangeService;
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

/** C2S: confirm a currency exchange. */
public record ExchangeActionPayload(boolean highFirst, String coinsEncoded) implements CustomPacketPayload {
    public static final Type<ExchangeActionPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MCTradingPartners.MOD_ID, "exchange_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ExchangeActionPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, ExchangeActionPayload::highFirst,
                    ByteBufCodecs.STRING_UTF8, ExchangeActionPayload::coinsEncoded,
                    ExchangeActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void send(boolean highFirst, Map<String, Long> coins) {
        PacketDistributor.sendToServer(new ExchangeActionPayload(highFirst, encode(coins)));
    }

    public static void handle(ExchangeActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!SurvivalGate.allowed(player)) {
                player.sendSystemMessage(Component.translatable("mctradingpartners.status.survival_only"));
                return;
            }
            CurrencyExchangeService.Result result = CurrencyExchangeService.exchange(
                    player, payload.highFirst(), decode(payload.coinsEncoded()));
            player.sendSystemMessage(Component.translatable(result.messageKey()));
            if (result.success()) {
                OpenExchangePayload.sendTo(player, pnnh.mctradingpartners.shop.LcMoney.availableCopper(player));
            }
        });
    }

    static String encode(Map<String, Long> coins) {
        if (coins == null || coins.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Long> entry : coins.entrySet()) {
            if (!sb.isEmpty()) {
                sb.append(';');
            }
            sb.append(entry.getKey()).append('=').append(entry.getValue());
        }
        return sb.toString();
    }

    static Map<String, Long> decode(String encoded) {
        Map<String, Long> coins = new LinkedHashMap<>();
        if (encoded == null || encoded.isBlank()) {
            return coins;
        }
        for (String part : encoded.split(";")) {
            if (part.isBlank()) {
                continue;
            }
            int eq = part.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            try {
                coins.put(part.substring(0, eq), Long.parseLong(part.substring(eq + 1)));
            } catch (NumberFormatException ignored) {
                // skip bad segment; server validation will reject mismatch
            }
        }
        return coins;
    }
}
