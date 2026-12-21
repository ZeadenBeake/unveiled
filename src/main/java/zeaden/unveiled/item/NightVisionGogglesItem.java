package zeaden.unveiled.item;

import zeaden.unveiled.ModItems;
import zeaden.unveiled.compat.AccessoriesCompat;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Night vision goggles. Worn in the vanilla head slot, or in the Accessories "face" slot when that mod is installed,
 * and toggled with a keybind. The effect itself is a client-side Veil post-processing shader (see
 * {@code NightVisionClient}); this item only holds the on/off state and the power.
 * <p>
 * As with the headlamp, if a pair is worn in both places the head-slot one is the one that counts.
 */
public class NightVisionGogglesItem extends PoweredItem implements Equipable {
    public NightVisionGogglesItem(Properties properties) {
        super(properties);
    }

    /** The goggles this player is wearing (head slot first, then Accessories), or {@link ItemStack#EMPTY}. */
    public static ItemStack findWorn(Player player) {
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        return head.getItem() instanceof NightVisionGogglesItem
                ? head : AccessoriesCompat.find(player, ModItems.NIGHT_VISION.get());
    }

    /** The worn goggles if they are on and powered, or {@link ItemStack#EMPTY}. */
    public static ItemStack getActive(Player player) {
        ItemStack worn = findWorn(player);
        return !worn.isEmpty() && isOn(worn) ? worn : ItemStack.EMPTY;
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return swapWithEquipmentSlot(this, level, player, hand);
    }

    @Override
    protected String usageKey() {
        return "tooltip.unveiled.night_vision_usage";
    }
}
