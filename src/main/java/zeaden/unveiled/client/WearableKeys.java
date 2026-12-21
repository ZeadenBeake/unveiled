package zeaden.unveiled.client;

import com.mojang.blaze3d.platform.InputConstants;
import zeaden.unveiled.UnveiledMod;
import zeaden.unveiled.network.ToggleWearablePayload;
import zeaden.unveiled.network.ToggleWearablePayload.Wearable;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * The toggle keys for wearables. They're ordinary vanilla keybinds (so they show up in Controls, handle key
 * combinations through NeoForge's modifier support, and get conflict detection against other mods); pressing one only
 * asks the server to flip the item, since the server owns the on/off state and the battery.
 */
@EventBusSubscriber(modid = UnveiledMod.MOD_ID, value = Dist.CLIENT)
public final class WearableKeys {
    public static final KeyMapping TOGGLE_HEADLAMP = key("toggle_headlamp", GLFW.GLFW_KEY_H);
    public static final KeyMapping TOGGLE_NIGHT_VISION = key("toggle_night_vision", GLFW.GLFW_KEY_N);

    private static KeyMapping key(String name, int defaultKey) {
        return new KeyMapping("key.unveiled." + name, KeyConflictContext.IN_GAME, KeyModifier.NONE,
                InputConstants.Type.KEYSYM, defaultKey, "key.categories.unveiled");
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_HEADLAMP);
        event.register(TOGGLE_NIGHT_VISION);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        while (TOGGLE_HEADLAMP.consumeClick()) {
            PacketDistributor.sendToServer(new ToggleWearablePayload(Wearable.HEADLAMP));
        }
        while (TOGGLE_NIGHT_VISION.consumeClick()) {
            PacketDistributor.sendToServer(new ToggleWearablePayload(Wearable.NIGHT_VISION));
        }
    }

    private WearableKeys() {
    }
}
