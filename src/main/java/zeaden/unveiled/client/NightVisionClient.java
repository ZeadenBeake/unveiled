package zeaden.unveiled.client;

import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.api.client.render.post.PostProcessingManager;
import foundry.veil.forge.event.ForgeVeilPostProcessingEvent;
import zeaden.unveiled.UnveiledConfig;
import zeaden.unveiled.UnveiledMod;
import zeaden.unveiled.item.NightVisionGogglesItem;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Switches the night vision post-processing pipeline on and off for the local player and feeds it its settings.
 * The pipeline is {@code pinwheel/post/night_vision.json}, the shader {@code pinwheel/shaders/program/night_vision.fsh}.
 * Only your own goggles change your own screen; other players don't see anything of them.
 */
@EventBusSubscriber(modid = UnveiledMod.MOD_ID, value = Dist.CLIENT)
public final class NightVisionClient {
    private static final ResourceLocation PIPELINE = ResourceLocation.fromNamespaceAndPath(UnveiledMod.MOD_ID, "night_vision");
    /** Runs after Veil's own pipelines, so the image it sees already has the flashlight and flare light in it. */
    private static final int PRIORITY = 100;
    /** The goggles spool up and down over about half a second rather than snapping. */
    private static final float FADE_PER_TICK = 0.1f;

    private static float intensity;
    private static float lastIntensity;
    private static boolean registered;
    private static long lastFrameNanos;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        boolean wanted = mc.player != null && !NightVisionGogglesItem.getActive(mc.player).isEmpty();
        lastIntensity = intensity;
        intensity = Mth.clamp(intensity + (wanted ? FADE_PER_TICK : -FADE_PER_TICK), 0f, 1f);

        PostProcessingManager manager = VeilRenderSystem.renderer().getPostProcessingManager();
        if (intensity > 0f && !registered) {
            manager.add(PRIORITY, PIPELINE);
            registered = true;
        } else if (intensity <= 0f && lastIntensity <= 0f && registered) {
            manager.remove(PIPELINE);
            registered = false;
        }
    }

    @SubscribeEvent
    public static void onPreProcessing(ForgeVeilPostProcessingEvent.Pre event) {
        if (!event.getName().equals(PIPELINE)) {
            return;
        }
        var pipeline = event.getPipeline();
        var target = Minecraft.getInstance().getMainRenderTarget();
        float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        pipeline.getUniformSafe("NvIntensity").setFloat(Mth.lerp(partial, lastIntensity, intensity));
        pipeline.getUniformSafe("NvGain").setFloat(UnveiledConfig.nightVisionGain());
        pipeline.getUniformSafe("NvTunnel").setFloat(UnveiledConfig.nightVisionTunnel());
        pipeline.getUniformSafe("NvGlare").setFloat(UnveiledConfig.nightVisionGlare());
        long now = System.nanoTime();
        float dt = lastFrameNanos == 0 ? 0.016f : Mth.clamp((now - lastFrameNanos) / 1_000_000_000f, 0f, 0.1f);
        lastFrameNanos = now;
        // The blindness rises fast and drains slowly (see nv_glare.fsh), at a rate that doesn't depend on the frame rate.
        pipeline.getUniformSafe("NvAttack").setFloat(1f - (float) Math.exp(-dt / 0.12f));
        pipeline.getUniformSafe("NvDt").setFloat(dt);
        pipeline.getUniformSafe("NvRecovery").setFloat(UnveiledConfig.nightVisionRecovery());
        pipeline.getUniformSafe("NvStar").setFloat(UnveiledConfig.nightVisionStarSpikes());
        pipeline.getUniformSafe("NvOverload").setFloat(UnveiledConfig.nightVisionOverload());
        pipeline.getUniformSafe("NvGrain").setFloat(UnveiledConfig.nightVisionGrain());
        pipeline.getUniformSafe("NvStarlight").setFloat(UnveiledConfig.nightVisionStarlight());
        pipeline.getUniformSafe("NvStarRange").setFloat(UnveiledConfig.nightVisionStarlightRange());
        pipeline.getUniformSafe("NvNear").setFloat(0.05f);
        pipeline.getUniformSafe("NvFar").setFloat(Minecraft.getInstance().gameRenderer.getDepthFar());
        pipeline.getUniformSafe("NvTime").setFloat((System.nanoTime() / 1_000_000L % 100_000L) / 1000f);
        pipeline.getUniformSafe("NvResolution").setVector(target.width, target.height);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        intensity = 0f;
        lastIntensity = 0f;
        if (registered) {
            VeilRenderSystem.renderer().getPostProcessingManager().remove(PIPELINE);
            registered = false;
        }
    }

    private NightVisionClient() {
    }
}
