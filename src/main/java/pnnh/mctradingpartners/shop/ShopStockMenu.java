package pnnh.mctradingpartners.shop;

import java.util.UUID;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;

/**
 * Shift-click a stack in the player inventory to move it into the personal shop.
 */
public class ShopStockMenu extends AbstractContainerMenu {
    private final String ownerUuid;
    private final String shopId;

    public ShopStockMenu(int containerId, Inventory inventory, String ownerUuid, String shopId) {
        super(ModMenus.STOCK.get(), containerId);
        this.ownerUuid = ownerUuid;
        this.shopId = shopId;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
    }

    public static ShopStockMenu fromNetwork(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        return new ShopStockMenu(containerId, inventory, buf.readUtf(), buf.readUtf());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (!(player instanceof ServerPlayer server) || !SurvivalGate.allowed(server)) {
            return ItemStack.EMPTY;
        }
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        UUID owner;
        try {
            owner = UUID.fromString(ownerUuid);
        } catch (IllegalArgumentException e) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        String error = ShopTradeService.depositStack(server, owner, shopId, stack);
        if (!error.isEmpty()) {
            server.sendSystemMessage(net.minecraft.network.chat.Component.translatable(error));
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return player instanceof ServerPlayer server && SurvivalGate.allowed(server);
    }
}
