package zeaden.unveiled.client;

import com.mojang.blaze3d.platform.InputConstants;
import zeaden.unveiled.UnveiledMod;
import zeaden.unveiled.network.ToggleHeadlampPayload;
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
 * The headlamp toggle. It's an ordinary vanilla keybind (so it shows up in Controls, handles key combinations through
 * NeoForge's modifier support, and gets conflict detection against other mods); pressing it only asks the server to
 * flip the lamp, since the server owns the on/off state and the battery.
 */
@EventBusSubscriber(modid = UnveiledMod.MOD_ID, value = Dist.CLIENT)
public final class HeadlampKey {
    public static final KeyMapping TOGGLE = new KeyMapping("key.unveiled.toggle_headlamp",
            KeyConflictContext.IN_GAME, KeyModifier.NONE, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H,
            "key.categories.unveiled");

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        while (TOGGLE.consumeClick()) {
            PacketDistributor.sendToServer(ToggleHeadlampPayload.INSTANCE);
        }
    }

    private HeadlampKey() {
    }
}
