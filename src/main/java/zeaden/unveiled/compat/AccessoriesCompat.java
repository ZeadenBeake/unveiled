package zeaden.unveiled.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/**
 * The only door to the optional Accessories integration. Nothing outside {@code compat} may touch Accessories classes,
 * and {@link AccessoriesLink} is only ever loaded once Accessories is known to be present, so the mod runs without it.
 */
public final class AccessoriesCompat {
    private static Boolean loaded;

    public static boolean isLoaded() {
        if (loaded == null) {
            loaded = ModList.get() != null && ModList.get().isLoaded("accessories");
        }
        return loaded;
    }

    /**
     * The stack of {@code item} worn in any Accessories slot that accepts it (see the {@code accessories} item tags in
     * the data pack), or {@link ItemStack#EMPTY}.
     */
    public static ItemStack find(Player player, Item item) {
        return isLoaded() ? AccessoriesLink.find(player, item) : ItemStack.EMPTY;
    }

    /** Client setup: draw the headlamp on the head when worn in the hat slot. */
    public static void registerClient() {
        if (isLoaded()) {
            AccessoriesClientLink.register();
        }
    }

    private AccessoriesCompat() {
    }
}
