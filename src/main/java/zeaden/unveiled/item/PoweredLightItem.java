package zeaden.unveiled.item;

import zeaden.unveiled.ModComponents;
import zeaden.unveiled.energy.FlashlightEnergy;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * An item with a Veil light that is switched on and off and runs on FE: the flashlight and the headlamp. It owns the
 * on/off state, the bundle-style battery slot and the energy bar. Subclasses decide how the light is toggled and where
 * it has to be to shine.
 * <p>
 * Batteries are installed like bundle contents: right-click a battery onto the light (or the light onto a battery) in
 * an inventory screen, and right-click the light with an empty cursor to take the battery back out.
 */
public abstract class PoweredLightItem extends Item {
    public static final int BAR_COLOR = 0xFFB000;

    protected PoweredLightItem(Properties properties) {
        super(properties);
    }

    /** Switched on <em>and</em> has power. */
    public static boolean isOn(ItemStack stack) {
        return stack.getOrDefault(ModComponents.ACTIVE.get(), false) && FlashlightEnergy.stored(stack) > 0;
    }

    /** Language key of the last tooltip line, which says how this light is switched. */
    protected abstract String usageKey();

    /** Server side: flips the light, or complains if there's no power to turn it on with. */
    public static void toggle(Level level, Player player, ItemStack stack) {
        boolean wasActive = stack.getOrDefault(ModComponents.ACTIVE.get(), false);
        if (!wasActive && FlashlightEnergy.stored(stack) <= 0) {
            player.displayClientMessage(Component.translatable("message.unveiled.no_power")
                    .withStyle(ChatFormatting.RED), true);
            level.playSound(null, player.blockPosition(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.5f, 1.4f);
        } else {
            stack.set(ModComponents.ACTIVE.get(), !wasActive);
            level.playSound(null, player.blockPosition(), SoundEvents.COMPARATOR_CLICK, SoundSource.PLAYERS,
                    0.6f, wasActive ? 0.5f : 0.6f);
        }
    }

    // ---- battery slot (bundle-style) ----------------------------------------------------------------------------

    /** The light is the carried item and was right-clicked onto {@code slot}. */
    @Override
    public boolean overrideStackedOnOther(ItemStack light, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) {
            return false;
        }
        ItemStack inSlot = slot.getItem();
        if (inSlot.isEmpty()) {
            return ejectInto(light, player, ejected -> slot.mayPlace(ejected) ? slot.safeInsert(ejected) : ejected);
        }
        if (FlashlightEnergy.isValidBattery(inSlot)) {
            return install(light, slot.remove(1), player);
        }
        return false;
    }

    /** The light is in the clicked slot and {@code carried} was right-clicked onto it. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack light, ItemStack carried, Slot slot, ClickAction action,
                                            Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) {
            return false;
        }
        if (carried.isEmpty()) {
            return ejectInto(light, player, ejected -> {
                access.set(ejected);
                return ItemStack.EMPTY;
            });
        }
        if (FlashlightEnergy.isValidBattery(carried)) {
            return install(light, carried.split(1), player);
        }
        return false;
    }

    private static boolean install(ItemStack light, ItemStack battery, Player player) {
        if (battery.isEmpty()) {
            return false;
        }
        ItemStack installed = FlashlightEnergy.getBattery(light);
        if (!installed.isEmpty()) {
            // Occupied: hand the battery back to the player instead of swallowing it.
            if (!player.getInventory().add(battery)) {
                player.drop(battery, false);
            }
            player.playSound(SoundEvents.DISPENSER_FAIL, 0.5f, 1.4f);
            return true;
        }
        FlashlightEnergy.setBattery(light, battery);
        player.playSound(SoundEvents.BUNDLE_INSERT, 0.8f, 0.8f + player.level().getRandom().nextFloat() * 0.4f);
        return true;
    }

    private static boolean ejectInto(ItemStack light, Player player, java.util.function.UnaryOperator<ItemStack> sink) {
        ItemStack battery = FlashlightEnergy.getBattery(light);
        if (battery.isEmpty()) {
            return false;
        }
        ItemStack leftover = sink.apply(battery.copy());
        if (leftover.getCount() == battery.getCount()) {
            return false; // nowhere to put it
        }
        FlashlightEnergy.setBattery(light, leftover);
        player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8f, 0.8f + player.level().getRandom().nextFloat() * 0.4f);
        return true;
    }

    // ---- display ------------------------------------------------------------------------------------------------

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return FlashlightEnergy.stored(stack) < FlashlightEnergy.capacity(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        int capacity = FlashlightEnergy.capacity(stack);
        return capacity <= 0 ? 0 : Math.round(13f * FlashlightEnergy.stored(stack) / capacity);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.unveiled.energy",
                FlashlightEnergy.stored(stack), FlashlightEnergy.capacity(stack)).withStyle(ChatFormatting.GRAY));
        ItemStack battery = FlashlightEnergy.getBattery(stack);
        if (battery.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.unveiled.no_battery").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.unveiled.battery", battery.getHoverName(),
                    FlashlightEnergy.batteryStored(battery), FlashlightEnergy.batteryCapacity(battery))
                    .withStyle(ChatFormatting.DARK_AQUA));
        }
        tooltip.add(Component.translatable(usageKey()).withStyle(ChatFormatting.DARK_GRAY));
    }

    // Draining/toggling changes components all the time; don't replay the "item swapped" hand animation for that.
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }
}
