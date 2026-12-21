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
 * All of the power bookkeeping for the flashlight and headlamp. A light runs on one of two sources of FE:
 * <ol>
 *   <li>its own internal buffer (the {@code unveiled:energy} component), or</li>
 *   <li>an installed battery (any item exposing the standard FE item capability), which replaces the internal buffer
 *       while it is installed, so the light's capacity is the battery's own.</li>
 * </ol>
 */
public final class FlashlightEnergy {
    private FlashlightEnergy() {
    }

    // ---- internal buffer ----------------------------------------------------------------------------------------

    public static int internalStored(ItemStack flashlight) {
        return Math.min(flashlight.getOrDefault(ModComponents.ENERGY.get(), 0), internalCapacity());
    }

    public static int internalCapacity() {
        return UnveiledConfig.flashlightCapacity();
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
    // With a battery installed the light runs on it alone, and the internal buffer sits idle (its charge is kept and
    // comes back into use when the battery is taken out). Otherwise the light runs on its internal buffer.

    public static int stored(ItemStack flashlight) {
        ItemStack battery = getBattery(flashlight);
        return battery.isEmpty() ? internalStored(flashlight) : batteryStored(battery);
    }

    public static int capacity(ItemStack flashlight) {
        ItemStack battery = getBattery(flashlight);
        return battery.isEmpty() ? internalCapacity() : batteryCapacity(battery);
    }

    // ---- transfer -----------------------------------------------------------------------------------------------

    /**
     * Consumes up to {@code amount} FE from the installed battery, or from the internal buffer if there is none.
     *
     * @return the FE actually consumed
     */
    public static int drain(ItemStack flashlight, int amount) {
        if (amount <= 0) {
            return 0;
        }
        ItemStack battery = getBattery(flashlight);
        if (battery.isEmpty()) {
            int fromInternal = Math.min(internalStored(flashlight), amount);
            if (fromInternal > 0) {
                flashlight.set(ModComponents.ENERGY.get(), internalStored(flashlight) - fromInternal);
            }
            return fromInternal;
        }
        IEnergyStorage storage = battery.getCapability(Capabilities.EnergyStorage.ITEM);
        if (storage == null) {
            return 0;
        }
        int fromBattery = storage.extractEnergy(amount, false);
        if (fromBattery > 0) {
            // A spent disposable battery is used up; rechargeable ones from other mods stay installed.
            boolean spent = battery.getItem() instanceof BatteryItem && batteryStored(battery) <= 0;
            setBattery(flashlight, spent ? ItemStack.EMPTY : battery); // write the modified copy back
        }
        return fromBattery;
    }

    /**
     * Charges the installed battery, or the internal buffer if there is none.
     *
     * @return the FE actually accepted
     */
    public static int charge(ItemStack flashlight, int amount, boolean simulate) {
        if (amount <= 0) {
            return 0;
        }
        int limited = Math.min(amount, UnveiledConfig.batteryTransfer());
        ItemStack battery = getBattery(flashlight);
        if (battery.isEmpty()) {
            int toInternal = Math.min(limited, Math.max(0, internalCapacity() - internalStored(flashlight)));
            if (toInternal > 0 && !simulate) {
                flashlight.set(ModComponents.ENERGY.get(), internalStored(flashlight) + toInternal);
            }
            return toInternal;
        }
        IEnergyStorage storage = battery.getCapability(Capabilities.EnergyStorage.ITEM);
        if (storage == null || !storage.canReceive()) {
            return 0;
        }
        int toBattery = storage.receiveEnergy(limited, simulate);
        if (toBattery > 0 && !simulate) {
            setBattery(flashlight, battery);
        }
        return toBattery;
    }
}
