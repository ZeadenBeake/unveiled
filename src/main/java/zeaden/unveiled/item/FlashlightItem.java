package zeaden.unveiled.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * The flashlight. Right-click toggles it. While on, it drains FE (see {@code ServerEvents}); the actual light is a
 * Veil spot light created on the client (see {@code BeamManager}).
 */
public class FlashlightItem extends PoweredLightItem {
    public FlashlightItem(Properties properties) {
        super(properties);
    }

    /** The hand whose flashlight is currently lit (main hand wins), or null. */
    @Nullable
    public static InteractionHand getEmittingHand(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof FlashlightItem && isOn(stack)) {
                return hand;
            }
        }
        return null;
    }

    @Override
    protected String usageKey() {
        return "tooltip.unveiled.usage";
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            toggle(level, player, stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
