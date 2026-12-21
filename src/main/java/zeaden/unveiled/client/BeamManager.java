package zeaden.unveiled.client;

import zeaden.unveiled.UnveiledConfig;
import zeaden.unveiled.UnveiledMod;
import zeaden.unveiled.item.FlashlightItem;
import zeaden.unveiled.item.HeadlampItem;
import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.api.client.render.light.data.SpotLightData;
import foundry.veil.api.client.render.light.renderer.LightRenderHandle;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Owns one Veil {@link SpotLightData} per lit flashlight (held) and per lit headlamp (worn), and keeps each glued to
 * its player every frame. No vanilla light sources (or light-level tricks) are involved: it's all Veil's deferred lighting.
 */
@EventBusSubscriber(modid = UnveiledMod.MOD_ID, value = Dist.CLIENT)
public final class BeamManager {
    /** Don't bother lighting up flashlights that are further away than this (squared). */
    private static final double MAX_DISTANCE_SQ = 96.0 * 96.0;

    /** A player can have a flashlight and a headlamp lit at once, so each gets its own light. */
    private record BeamKey(UUID player, boolean head) {
    }

    private static final Map<BeamKey, LightRenderHandle<SpotLightData>> BEAMS = new HashMap<>();
    private static long lastFrameNanos;

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        // Veil draws its lights later in the frame; AFTER_SKY is the first stage, so every beam is current by then.
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            freeAll();
            return;
        }

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Camera camera = event.getCamera();
        Vec3 cameraPos = camera.getPosition();
        Set<BeamKey> seen = new HashSet<>();
        Set<UUID> swaying = new HashSet<>();

        long now = System.nanoTime();
        float dt = lastFrameNanos == 0 ? 0f : Mth.clamp((now - lastFrameNanos) / 1_000_000_000f, 0f, 0.1f);
        lastFrameNanos = now;
        double seconds = now / 1_000_000_000.0;

        for (AbstractClientPlayer player : level.players()) {
            if (player.isSpectator() || player.distanceToSqr(cameraPos) > MAX_DISTANCE_SQ) {
                continue;
            }
            boolean firstPerson = player == mc.player && mc.options.getCameraType().isFirstPerson();

            InteractionHand hand = FlashlightItem.getEmittingHand(player);
            if (hand != null) {
                boolean rightSide = (hand == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT);
                float side = rightSide ? 1f : -1f;
                SpotLightData light = lightFor(new BeamKey(player.getUUID(), false), seen);
                configure(light, UnveiledConfig.beamAngleDegrees(), UnveiledConfig.beamSoftnessDegrees(),
                        UnveiledConfig.beamBrightness(), UnveiledConfig.beamRange());
                // A hand-held light trails the camera and drifts; the first-person model follows the same offset.
                swaying.add(player.getUUID());
                FlashlightSway.Offset sway = FlashlightSway.update(player, player.getViewYRot(partialTick),
                        player.getViewXRot(partialTick), dt, seconds);
                if (firstPerson) {
                    placeFromCamera(light, camera, side, sway);
                } else {
                    placeFromEntity(light, player, partialTick, side, sway);
                }
            }

            if (!HeadlampItem.getEmitting(player).isEmpty()) {
                SpotLightData light = lightFor(new BeamKey(player.getUUID(), true), seen);
                configure(light, UnveiledConfig.headlampAngleDegrees(), UnveiledConfig.headlampSoftnessDegrees(),
                        UnveiledConfig.headlampBrightness(), UnveiledConfig.headlampRange());
                if (firstPerson) {
                    placeHeadFromCamera(light, camera);
                } else {
                    placeHeadFromEntity(light, player, partialTick);
                }
            }
        }

        FlashlightSway.retainOnly(swaying);

        for (Iterator<Map.Entry<BeamKey, LightRenderHandle<SpotLightData>>> it = BEAMS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BeamKey, LightRenderHandle<SpotLightData>> entry = it.next();
            if (!seen.contains(entry.getKey())) {
                entry.getValue().free();
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        freeAll();
    }

    private static void freeAll() {
        FlashlightSway.clear();
        for (LightRenderHandle<SpotLightData> handle : BEAMS.values()) {
            handle.free();
        }
        BEAMS.clear();
    }

    /** The live light for {@code key} (created on first use), marked as still wanted this frame. */
    private static SpotLightData lightFor(BeamKey key, Set<BeamKey> seen) {
        LightRenderHandle<SpotLightData> handle = BEAMS.get(key);
        if (handle == null || !handle.isValid()) {
            handle = VeilRenderSystem.renderer().getLightRenderer().addLight(new SpotLightData());
            BEAMS.put(key, handle);
        }
        seen.add(key);
        return handle.getLightData();
    }

    private static void configure(SpotLightData light, float angleDegrees, float softnessDegrees, float brightness,
                                  float range) {
        // Veil spot light: `size` is the outer half-angle of the cone, `angle` the width of the soft edge inside it.
        float outer = (float) Math.toRadians(angleDegrees);
        float soft = Mth.clamp((float) Math.toRadians(softnessDegrees), 0.01f, outer);
        light.setColor(1.0f, 0.94f, 0.82f)
                .setBrightness(brightness)
                .setSize(outer)
                .setAngle(soft)
                .setDistance(range)
                .setOcclusionEnabled(UnveiledConfig.beamShadows())
                .setInscatteringStrength(UnveiledConfig.beamVisibility());
    }

    /** Your own flashlight in first person: aim exactly where the camera looks, emit from near the held item. */
    private static void placeFromCamera(SpotLightData light, Camera camera, float side, FlashlightSway.Offset sway) {
        Vector3f look = new Vector3f(camera.getLookVector());
        Vector3f left = new Vector3f(camera.getLeftVector());
        Vector3f up = new Vector3f(camera.getUpVector());
        Vec3 pos = camera.getPosition();
        light.getPositionMutable().set(
                pos.x + look.x * 0.35 - left.x * 0.28 * side - up.x * 0.22,
                pos.y + look.y * 0.35 - left.y * 0.28 * side - up.y * 0.22,
                pos.z + look.z * 0.35 - left.z * 0.28 * side - up.z * 0.22);
        // Knock the aim off the camera direction: right is a turn clockwise seen from above (about -up), down is a
        // turn about the camera's left axis.
        look.rotateAxis(-sway.yaw() * Mth.DEG_TO_RAD, up.x, up.y, up.z);
        left.rotateAxis(-sway.yaw() * Mth.DEG_TO_RAD, up.x, up.y, up.z);
        look.rotateAxis(sway.pitch() * Mth.DEG_TO_RAD, left.x, left.y, left.z);
        up.rotateAxis(sway.pitch() * Mth.DEG_TO_RAD, left.x, left.y, left.z);
        aim(light, look, up);
    }

    /** Everyone else (and yourself in third person): interpolated head orientation, emitting from about hand height. */
    private static void placeFromEntity(SpotLightData light, AbstractClientPlayer player, float partialTick, float side,
                                        FlashlightSway.Offset sway) {
        float yaw = (player.getViewYRot(partialTick) + sway.yaw()) * Mth.DEG_TO_RAD;
        float pitch = Mth.clamp(player.getViewXRot(partialTick) + sway.pitch(), -90f, 90f) * Mth.DEG_TO_RAD;
        float sy = Mth.sin(yaw), cy = Mth.cos(yaw), sp = Mth.sin(pitch), cp = Mth.cos(pitch);
        Vector3f look = new Vector3f(-sy * cp, -sp, cy * cp);
        Vector3f up = new Vector3f(-sy * sp, cp, cy * sp);
        Vector3f right = new Vector3f(-cy, 0, -sy);

        Vec3 eye = player.getEyePosition(partialTick);
        light.getPositionMutable().set(
                eye.x + look.x * 0.35 + right.x * 0.3 * side - up.x * 0.3,
                eye.y + look.y * 0.35 + right.y * 0.3 * side - up.y * 0.3,
                eye.z + look.z * 0.35 + right.z * 0.3 * side - up.z * 0.3);
        aim(light, look, up);
    }

    /** Your own headlamp in first person: a little above the eyes, aimed where the camera looks. */
    private static void placeHeadFromCamera(SpotLightData light, Camera camera) {
        Vector3f look = new Vector3f(camera.getLookVector());
        Vector3f up = new Vector3f(camera.getUpVector());
        Vec3 pos = camera.getPosition();
        light.getPositionMutable().set(
                pos.x + look.x * 0.3 + up.x * 0.18,
                pos.y + look.y * 0.3 + up.y * 0.18,
                pos.z + look.z * 0.3 + up.z * 0.18);
        aim(light, look, up);
    }

    /** Everyone else (and yourself in third person): from the forehead, along the interpolated head orientation. */
    private static void placeHeadFromEntity(SpotLightData light, AbstractClientPlayer player, float partialTick) {
        float yaw = player.getViewYRot(partialTick) * Mth.DEG_TO_RAD;
        float pitch = player.getViewXRot(partialTick) * Mth.DEG_TO_RAD;
        float sy = Mth.sin(yaw), cy = Mth.cos(yaw), sp = Mth.sin(pitch), cp = Mth.cos(pitch);
        Vector3f look = new Vector3f(-sy * cp, -sp, cy * cp);
        Vector3f up = new Vector3f(-sy * sp, cp, cy * sp);

        Vec3 eye = player.getEyePosition(partialTick);
        light.getPositionMutable().set(
                eye.x + look.x * 0.3 + up.x * 0.18,
                eye.y + look.y * 0.3 + up.y * 0.18,
                eye.z + look.z * 0.3 + up.z * 0.18);
        aim(light, look, up);
    }

    /** Same convention as {@link SpotLightData#setTo(Camera)}: the cone points along {@code look}. */
    private static void aim(SpotLightData light, Vector3f look, Vector3f up) {
        light.getOrientationMutable().identity().lookAlong(-look.x, -look.y, -look.z, up.x, up.y, up.z);
    }

    private BeamManager() {
    }
}
