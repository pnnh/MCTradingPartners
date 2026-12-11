package pnnh.mctradingpartners.network;

import java.util.ArrayList;
import java.util.List;

import pnnh.mctradingpartners.MCTradingPartners;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * S2C: open the system shop list. {@code trade} selects the buy/sell list versus the editor list.
 */
public record OpenShopListPayload(List<Entry> entries, boolean trade) implements CustomPacketPayload {
    public record Entry(String shopId, int offerCount) {
    }

    public static final Type<OpenShopListPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MCTradingPartners.MOD_ID, "open_shop_list"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenShopListPayload> STREAM_CODEC =
            StreamCodec.of(OpenShopListPayload::write, OpenShopListPayload::read);

    private static void write(RegistryFriendlyByteBuf buf, OpenShopListPayload payload) {
        List<Entry> entries = payload.entries() == null ? List.of() : payload.entries();
        buf.writeVarInt(entries.size());
        for (Entry e : entries) {
            buf.writeUtf(e.shopId() == null ? "" : e.shopId());
            buf.writeVarInt(e.offerCount());
        }
        buf.writeBoolean(payload.trade());
    }

    private static OpenShopListPayload read(RegistryFriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<Entry> entries = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            entries.add(new Entry(buf.readUtf(), buf.readVarInt()));
        }
        return new OpenShopListPayload(List.copyOf(entries), buf.readBoolean());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void sendTo(ServerPlayer player, List<Entry> entries, boolean trade) {
        PacketDistributor.sendToPlayer(player, new OpenShopListPayload(
                entries == null ? List.of() : List.copyOf(entries),
                trade));
    }
}
