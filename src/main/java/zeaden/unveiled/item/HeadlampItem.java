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
 * A lamp worn on the head. It sits in the vanilla head slot (right-click to put it on, like any helmet), or in the
 * Accessories "hat" slot when that mod is installed, and is toggled with a keybind, see {@code WearableKeys} and
 * {@code ToggleWearablePayload}. It only shines while worn.
 * <p>
 * If one is worn in both places, the one in the head slot is <em>the</em> headlamp: it alone shines, drains and answers
 * the keybind, and the hat-slot one stays dark. Two overlapping lamps would just be a brighter, costlier one.
 */
public class HeadlampItem extends PoweredItem implements Equipable {
    public HeadlampItem(Properties properties) {
        super(properties);
    }

    /** The headlamp this player is wearing (head slot first, then the Accessories hat slot), or {@link ItemStack#EMPTY}. */
    public static ItemStack findWorn(Player player) {
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        return head.getItem() instanceof HeadlampItem ? head : AccessoriesCompat.find(player, ModItems.HEADLAMP.get());
    }

    /** The worn headlamp if it is lit, or {@link ItemStack#EMPTY}. */
    public static ItemStack getEmitting(Player player) {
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
        return "tooltip.unveiled.headlamp_usage";
    }
}
