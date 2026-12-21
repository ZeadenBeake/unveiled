package zeaden.unveiled.compat;

import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.slot.SlotEntryReference;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Accessories-facing half of {@link AccessoriesCompat}. Load only when Accessories is present. */
final class AccessoriesLink {
    /**
     * The stack is the live one in the Accessories container: changing its components (toggling, draining) is picked
     * up and synced by Accessories, which compares the stacks every tick.
     */
    static ItemStack find(Player player, Item item) {
        AccessoriesCapability capability = AccessoriesCapability.get(player);
        if (capability == null) {
            return ItemStack.EMPTY;
        }
        SlotEntryReference entry = capability.getFirstEquipped(item);
        return entry == null ? ItemStack.EMPTY : entry.stack();
    }

    private AccessoriesLink() {
    }
}
