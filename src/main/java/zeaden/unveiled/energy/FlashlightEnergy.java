package zeaden.unveiled.energy;

import zeaden.unveiled.UnveiledConfig;
import zeaden.unveiled.ModComponents;
import zeaden.unveiled.item.BatteryItem;
import zeaden.unveiled.item.PoweredLightItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.List;

/**
 * All of the power bookkeeping for the flashlight and headlamp. They have no power of their own: they run on the
 * installed battery, which is any item exposing the standard FE item capability. With no battery they are dead.
 */
public final class FlashlightEnergy {
    private FlashlightEnergy() {
    }

    // ---- installed battery --------------------------------------------------------------------------------------

    /** @return a copy of the installed battery, or {@link ItemStack#EMPTY}. Mutating it does not affect the flashlight. */
    public static ItemStack getBattery(ItemStack flashlight) {
        ItemContainerContents contents = flashlight.get(ModComponents.BATTERY.get());
        return contents == null ? ItemStack.EMPTY : contents.copyOne();
    }

    public static void setBattery(ItemStack flashlight, ItemStack battery) {
        if (battery.isEmpty()) {
            flashlight.remove(ModComponents.BATTERY.get());
        } else {
            flashlight.set(ModComponents.BATTERY.get(), ItemContainerContents.fromItems(List.of(battery)));
        }
    }

    /** Anything that can hand out FE through the standard item capability (and isn't a flashlight itself). */
    public static boolean isValidBattery(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() instanceof PoweredLightItem) {
            return false;
        }
        IEnergyStorage storage = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        return storage != null && storage.canExtract() && storage.getMaxEnergyStored() > 0;
    }

    public static int batteryStored(ItemStack battery) {
        IEnergyStorage storage = battery.isEmpty() ? null : battery.getCapability(Capabilities.EnergyStorage.ITEM);
        return storage == null ? 0 : storage.getEnergyStored();
    }

    public static int batteryCapacity(ItemStack battery) {
        IEnergyStorage storage = battery.isEmpty() ? null : battery.getCapability(Capabilities.EnergyStorage.ITEM);
        return storage == null ? 0 : storage.getMaxEnergyStored();
    }

    // ---- totals -------------------------------------------------------------------------------------------------

    public static int stored(ItemStack light) {
        return batteryStored(getBattery(light));
    }

    public static int capacity(ItemStack light) {
        return batteryCapacity(getBattery(light));
    }

    // ---- transfer -----------------------------------------------------------------------------------------------

    /**
     * Consumes up to {@code amount} FE from the installed battery.
     *
     * @return the FE actually consumed
     */
    public static int drain(ItemStack light, int amount) {
        ItemStack battery = getBattery(light);
        IEnergyStorage storage = amount <= 0 || battery.isEmpty() ? null : battery.getCapability(Capabilities.EnergyStorage.ITEM);
        if (storage == null) {
            return 0;
        }
        int drained = storage.extractEnergy(amount, false);
        if (drained > 0) {
            // A spent disposable battery is used up; rechargeable ones from other mods stay installed.
            boolean spent = battery.getItem() instanceof BatteryItem && batteryStored(battery) <= 0;
            setBattery(light, spent ? ItemStack.EMPTY : battery); // write the modified copy back
        }
        return drained;
    }

    /**
     * Charges the installed battery, if it can be recharged.
     *
     * @return the FE actually accepted
     */
    public static int charge(ItemStack light, int amount, boolean simulate) {
        ItemStack battery = getBattery(light);
        IEnergyStorage storage = amount <= 0 || battery.isEmpty() ? null : battery.getCapability(Capabilities.EnergyStorage.ITEM);
        if (storage == null || !storage.canReceive()) {
            return 0;
        }
        int accepted = storage.receiveEnergy(Math.min(amount, UnveiledConfig.batteryTransfer()), simulate);
        if (accepted > 0 && !simulate) {
            setBattery(light, battery);
        }
        return accepted;
    }
}
