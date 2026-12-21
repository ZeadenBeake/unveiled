package zeaden.unveiled.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A lamp worn on the head. It sits in the vanilla head slot (right-click to put it on, like any helmet) and is
 * toggled with a keybind, see {@code HeadlampKey} and {@code ToggleHeadlampPayload}. It only shines while worn.
 */
public class HeadlampItem extends PoweredLightItem implements Equipable {
    public HeadlampItem(Properties properties) {
        super(properties);
    }

    /** The lit headlamp on this player's head, or {@link ItemStack#EMPTY}. */
    public static ItemStack getEmitting(Player player) {
        ItemStack worn = player.getItemBySlot(EquipmentSlot.HEAD);
        return worn.getItem() instanceof HeadlampItem && isOn(worn) ? worn : ItemStack.EMPTY;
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
