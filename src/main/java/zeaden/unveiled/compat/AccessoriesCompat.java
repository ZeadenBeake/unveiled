package zeaden.unveiled.compat;

import net.minecraft.world.entity.player.Player;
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

    /** The headlamp in the player's Accessories hat slot, or {@link ItemStack#EMPTY}. */
    public static ItemStack findHeadlamp(Player player) {
        return isLoaded() ? AccessoriesLink.findHeadlamp(player) : ItemStack.EMPTY;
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
