package zeaden.unveiled;

import zeaden.unveiled.energy.FlashlightEnergy;
import zeaden.unveiled.item.BatteryItem;
import zeaden.unveiled.item.FlareItem;
import zeaden.unveiled.item.FlarrowItem;
import zeaden.unveiled.item.FlashlightItem;
import zeaden.unveiled.item.HeadlampItem;
import zeaden.unveiled.item.NightVisionGogglesItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(UnveiledMod.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, UnveiledMod.MOD_ID);

    public static final DeferredItem<FlashlightItem> FLASHLIGHT =
            ITEMS.registerItem("flashlight", FlashlightItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<HeadlampItem> HEADLAMP =
            ITEMS.registerItem("headlamp", HeadlampItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<NightVisionGogglesItem> NIGHT_VISION =
            ITEMS.registerItem("night_vision_goggles", NightVisionGogglesItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<BatteryItem> BATTERY =
            ITEMS.registerItem("battery", BatteryItem::new, new Item.Properties().stacksTo(1));

    public static final DeferredItem<FlareItem> FLARE =
            ITEMS.registerItem("flare", FlareItem::new, new Item.Properties());

    public static final DeferredItem<FlarrowItem> FLARROW =
            ITEMS.registerItem("flarrow", FlarrowItem::new, new Item.Properties());

    public static final Supplier<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.unveiled"))
            .icon(ModItems::chargedFlashlight)
            .displayItems((params, output) -> {
                output.accept(FLASHLIGHT.get());
                output.accept(chargedFlashlight());
                output.accept(HEADLAMP.get());
                output.accept(charged(HEADLAMP.get()));
                output.accept(NIGHT_VISION.get());
                output.accept(charged(NIGHT_VISION.get()));
                output.accept(chargedBattery());
                output.accept(FLARE.get());
                for (DyeColor dye : DyeColor.values()) {
                    output.accept(dyedFlare(dye));
                }
                output.accept(FLARROW.get());
                for (DyeColor dye : DyeColor.values()) {
                    output.accept(dyed(FLARROW.get(), dye));
                }
            })
            .build());

    /** A flashlight with a fresh disposable battery already installed. */
    public static ItemStack chargedFlashlight() {
        return charged(FLASHLIGHT.get());
    }

    private static ItemStack charged(Item light) {
        ItemStack stack = new ItemStack(light);
        FlashlightEnergy.setBattery(stack, chargedBattery());
        return stack;
    }

    public static ItemStack dyedFlare(DyeColor dye) {
        return dyed(FLARE.get(), dye);
    }

    private static ItemStack dyed(Item item, DyeColor dye) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(FlareColors.RGB.get(dye), false));
        return stack;
    }

    public static ItemStack chargedBattery() {
        ItemStack stack = new ItemStack(BATTERY.get());
        stack.set(ModComponents.ENERGY.get(), UnveiledConfig.batteryCapacity());
        return stack;
    }

    private ModItems() {
    }
}
