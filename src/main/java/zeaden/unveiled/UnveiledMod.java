package zeaden.unveiled;

import zeaden.unveiled.energy.FlashlightEnergyStorage;
import zeaden.unveiled.energy.StackEnergyStorage;
import zeaden.unveiled.item.FlashlightItem;
import zeaden.unveiled.network.ToggleHeadlampPayload;
import net.minecraft.core.component.DataComponents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

@Mod(UnveiledMod.MOD_ID)
public final class UnveiledMod {
    public static final String MOD_ID = "unveiled";

    public UnveiledMod(IEventBus modBus, ModContainer container) {
        ModComponents.REGISTER.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModRecipes.SERIALIZERS.register(modBus);

        modBus.addListener(this::registerCapabilities);
        modBus.addListener(ToggleHeadlampPayload::register);
        modBus.addListener((FMLCommonSetupEvent e) ->
                e.enqueueWork(() -> { DispenserBlock.registerProjectileBehavior(ModItems.FLARE.get()); DispenserBlock.registerProjectileBehavior(ModItems.FLARROW.get()); }));

        // Gameplay values live in the SERVER config so they are synced to clients (tooltips, bars, beam on/off).
        container.registerConfig(ModConfig.Type.SERVER, UnveiledConfig.SERVER_SPEC);
        // Visual-only tuning of the beam.
        container.registerConfig(ModConfig.Type.CLIENT, UnveiledConfig.CLIENT_SPEC);
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        // Anything that speaks FE (cables, chargers, other mods' machines) can charge these items.
        event.registerItem(Capabilities.EnergyStorage.ITEM,
                (stack, ctx) -> new FlashlightEnergyStorage(stack), ModItems.FLASHLIGHT.get(), ModItems.HEADLAMP.get());
        event.registerItem(Capabilities.EnergyStorage.ITEM,
                // Disposable: it can be drained but never recharged.
                (stack, ctx) -> new StackEnergyStorage(stack, UnveiledConfig.batteryCapacity(),
                        0, UnveiledConfig.batteryTransfer()),
                ModItems.BATTERY.get());
    }
}
