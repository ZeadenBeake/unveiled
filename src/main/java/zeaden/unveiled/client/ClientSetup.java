package zeaden.unveiled.client;

import zeaden.unveiled.FlareColors;
import zeaden.unveiled.UnveiledMod;
import zeaden.unveiled.ModEntities;
import zeaden.unveiled.ModItems;
import zeaden.unveiled.compat.AccessoriesCompat;
import zeaden.unveiled.item.PoweredItem;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = UnveiledMod.MOD_ID, value = Dist.CLIENT)
public final class ClientSetup {
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // Lets the item model switch to the glowing-lens variant: see models/item/flashlight.json "overrides".
        event.enqueueWork(() -> {
            ResourceLocation active = ResourceLocation.fromNamespaceAndPath(UnveiledMod.MOD_ID, "active");
            ClampedItemPropertyFunction lit = (stack, level, entity, seed) -> PoweredItem.isOn(stack) ? 1.0f : 0.0f;
            ItemProperties.register(ModItems.FLASHLIGHT.get(), active, lit);
            ItemProperties.register(ModItems.HEADLAMP.get(), active, lit);
            ItemProperties.register(ModItems.NIGHT_VISION.get(), active, lit);
            AccessoriesCompat.registerClient();
        });
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        // The flashlight in your own hand tips forward when lit and follows the beam's sway.
        event.registerItem(new FlashlightHandTransform(), ModItems.FLASHLIGHT.get());
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // The thrown flare is drawn as its own item sprite, fullbright so the glowing head isn't shaded.
        event.registerEntityRenderer(ModEntities.FLARE.get(), ctx -> new ThrownItemRenderer<>(ctx, 0.75f, true));
        event.registerEntityRenderer(ModEntities.FLARROW.get(), FlarrowRenderer::new);
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        // Layer 1 of the flare model is the (white) head and band: tint it with the dye color.
        event.register((stack, tintIndex) -> tintIndex == 1
                        ? 0xFF000000 | DyedItemColor.getOrDefault(stack, FlareColors.UNDYED_TINT)
                        : 0xFFFFFFFF,
                ModItems.FLARE.get(), ModItems.FLARROW.get());
    }

    private ClientSetup() {
    }
}
