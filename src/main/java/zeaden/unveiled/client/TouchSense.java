package zeaden.unveiled.client;

import zeaden.unveiled.UnveiledConfig;
import zeaden.unveiled.UnveiledMod;
import zeaden.unveiled.entity.FlareBurn;
import zeaden.unveiled.item.FlashlightItem;
import zeaden.unveiled.item.HeadlampItem;
import zeaden.unveiled.item.NightVisionGogglesItem;
import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.api.client.render.light.data.PointLightData;
import foundry.veil.api.client.render.light.renderer.LightRenderHandle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * A rough sense of touch for the dark. Nothing here is a light source in the world, and nobody else sees it: a short-lived
 * pale patch (a faint client-side Veil light) where each foot comes down, where you land, where you bump into a wall or
 * knock your head, and on the surface you punch or mine. They only exist in complete darkness (see {@link #darkness}).
 */
@EventBusSubscriber(modid = UnveiledMod.MOD_ID, value = Dist.CLIENT)
public final class TouchSense {
    private static final int MAX_PULSES = 24;
    /** Veil's brightness units are large; this puts the config's 1.0 at a sensible faint level. */
    private static final float PULSE_BASE_BRIGHTNESS = 12.0f;

    /** One patch of light, fading over {@code duration} ticks. */
    private static final class Pulse {
        final Vec3 pos;
        final float peak;
        final float radius;
        final int duration;
        int age;
        LightRenderHandle<PointLightData> handle;

        Pulse(Vec3 pos, float peak, float radius, int duration) {
            this.pos = pos;
            this.peak = peak;
            this.radius = radius;
            this.duration = duration;
        }
    }

    private static final List<Pulse> PULSES = new ArrayList<>();

    /** How dark it is for the player, 0 to 1, worked out once a tick (see {@link #darkness}). */
    private static float dark;

    private static Vec3 lastPos;
    private static double stride;
    private static boolean rightFoot;
    private static boolean wasOnGround = true;
    private static float lastFall;
    private static boolean wasHorizontalCollision;
    private static boolean wasHeadBump;
    private static int bumpCooldown;
    private static int mineCooldown;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;

        for (Iterator<Pulse> it = PULSES.iterator(); it.hasNext(); ) {
            Pulse pulse = it.next();
            if (++pulse.age >= pulse.duration) {
                free(pulse);
                it.remove();
            }
        }
        if (player == null || level == null || player.isSpectator()) {
            lastPos = null;
            dark = 0f;
            return;
        }
        dark = darkness(level, player);
        float echoes = UnveiledConfig.touchEchoes();
        if (!UnveiledConfig.touchEnabled() || echoes <= 0f) {
            lastPos = player.position();
            return;
        }

        trackFootsteps(player, level, echoes);
        trackLanding(player, echoes);
        trackBumps(player, level, echoes);

        // Holding the attack key on a block (mining): a softer tap every few ticks.
        if (mc.gameMode != null && mc.gameMode.isDestroying() && mc.hitResult instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK) {
            if (--mineCooldown <= 0) {
                mineCooldown = 6;
                touchSurface(hit, 0.4f * echoes, 0.6f, 12);
            }
        } else {
            mineCooldown = 0;
        }
    }

    /** The first swing on a block you are looking at: a firm knock. */
    @SubscribeEvent
    public static void onAttack(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        float echoes = UnveiledConfig.touchEchoes();
        if (!event.isAttack() || !UnveiledConfig.touchEnabled() || echoes <= 0f || mc.player == null
                || mc.player.isSpectator()) {
            return;
        }
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            touchSurface(hit, 0.6f * echoes, 0.7f, 14);
        }
    }

    private static void trackFootsteps(LocalPlayer player, ClientLevel level, float echoes) {
        Vec3 pos = player.position();
        if (lastPos != null && player.onGround() && !player.isInWaterOrBubble() && !player.getAbilities().flying) {
            double moved = Math.hypot(pos.x - lastPos.x, pos.z - lastPos.z);
            if (moved < 1.5) { // a teleport is not a step
                stride += moved;
            }
        }
        lastPos = pos;

        double length = player.isCrouching() ? 0.9 : player.isSprinting() ? 1.8 : 1.35;
        if (stride < length) {
            return;
        }
        stride -= length;
        rightFoot = !rightFoot;
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw));
        Vec3 foot = pos.add(forward.scale(0.5)).add(right.scale(rightFoot ? 0.17 : -0.17)).add(0, 0.1, 0);
        float strength = player.isCrouching() ? 0.5f : player.isSprinting() ? 0.95f : 0.7f;
        addPulse(new Pulse(foot, strength * echoes, player.isCrouching() ? 0.6f : 0.8f, 18));
    }

    private static void trackLanding(LocalPlayer player, float echoes) {
        if (player.onGround() && !wasOnGround && lastFall > 0.6f) {
            float strength = Math.min(0.9f, 0.45f + lastFall * 0.15f);
            addPulse(new Pulse(player.position().add(0, 0.2, 0), strength * echoes, 1.1f, 22));
        }
        wasOnGround = player.onGround();
        lastFall = player.fallDistance;
    }

    private static void trackBumps(LocalPlayer player, ClientLevel level, float echoes) {
        if (bumpCooldown > 0) {
            bumpCooldown--;
        }

        boolean wall = player.horizontalCollision;
        if (wall && !wasHorizontalCollision && bumpCooldown == 0) {
            // Where you were trying to go: the same input-to-direction maths vanilla uses to move you.
            float yaw = player.getYRot() * Mth.DEG_TO_RAD;
            double x = player.input.leftImpulse * Mth.cos(yaw) - player.input.forwardImpulse * Mth.sin(yaw);
            double z = player.input.forwardImpulse * Mth.cos(yaw) + player.input.leftImpulse * Mth.sin(yaw);
            Vec3 dir = new Vec3(x, 0, z);
            if (dir.lengthSqr() > 1.0E-4) {
                dir = dir.normalize();
                for (double height : new double[]{0.9, 0.3, 1.5}) {
                    Vec3 from = player.position().add(0, height, 0);
                    BlockHitResult hit = level.clip(new ClipContext(from, from.add(dir.scale(0.9)),
                            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                    if (hit.getType() == HitResult.Type.BLOCK) {
                        touchSurface(hit, 0.6f * echoes, 0.8f, 20);
                        bumpCooldown = 10;
                        break;
                    }
                }
            }
        }
        wasHorizontalCollision = wall;

        // Knocking your head on a ceiling while jumping.
        boolean head = player.verticalCollision && !player.verticalCollisionBelow && !player.onGround();
        if (head && !wasHeadBump && bumpCooldown == 0) {
            addPulse(new Pulse(player.position().add(0, player.getBbHeight() + 0.05, 0), 0.5f * echoes, 0.8f, 20));
            bumpCooldown = 10;
        }
        wasHeadBump = head;
    }

    /** A patch of light just off the face of the block that was touched. */
    private static void touchSurface(BlockHitResult hit, float strength, float radius, int duration) {
        Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
        addPulse(new Pulse(hit.getLocation().add(normal.scale(0.1)), strength, radius, duration));
    }

    private static void addPulse(Pulse pulse) {
        if (PULSES.size() >= MAX_PULSES) {
            free(PULSES.remove(0));
        }
        PULSES.add(pulse);
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null || !UnveiledConfig.touchEnabled()) {
            freeAll();
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);

        for (Pulse pulse : PULSES) {
            float t = (pulse.age + partialTick) / pulse.duration;
            // A quick rise and a long fade: the knock, then the dark closing back in.
            float curve = t < 0.12f ? t / 0.12f : (float) Math.pow((1f - t) / 0.88f, 1.6);
            float brightness = pulse.peak * PULSE_BASE_BRIGHTNESS * Mth.clamp(curve, 0f, 1f) * dark;
            if (brightness <= 0.002f) {
                free(pulse);
                continue;
            }
            if (pulse.handle == null || !pulse.handle.isValid()) {
                pulse.handle = VeilRenderSystem.renderer().getLightRenderer().addLight(new PointLightData());
            }
            pulse.handle.getLightData()
                    .setPosition(pulse.pos.x, pulse.pos.y, pulse.pos.z)
                    .setColor(0.9f, 0.95f, 1.0f)
                    .setBrightness(brightness)
                    .setRadius(pulse.radius * (0.7f + 0.3f * Mth.clamp(curve, 0f, 1f)))
                    .setOcclusionEnabled(false);
        }
    }

    /**
     * 1 in complete darkness, 0 as soon as there is any light to see by. Worn, switched-on night vision goggles count as
     * light (the patches would only blow the sensors out), and so does your own flashlight or headlamp and any burning
     * flare nearby, none of which show up in the vanilla light level because they are Veil lights.
     */
    private static float darkness(ClientLevel level, LocalPlayer player) {
        if (!NightVisionGogglesItem.getActive(player).isEmpty()
                || FlashlightItem.getEmittingHand(player) != null
                || !HeadlampItem.getEmitting(player).isEmpty()) {
            return 0f;
        }
        Vec3 eye = player.getEyePosition();
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof FlareBurn burn && !entity.isRemoved() && entity.distanceToSqr(eye) < 24.0 * 24.0
                    && FlareBurn.brightnessAt(burn.getAgeTicks(0f), false, entity.getId()) > 0.05f) {
                return 0f;
            }
        }
        int light = Math.max(level.getMaxLocalRawBrightness(player.blockPosition()),
                level.getMaxLocalRawBrightness(BlockPos.containing(eye)));
        return Mth.clamp(1f - light / 3f, 0f, 1f);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        freeAll();
        PULSES.clear();
        lastPos = null;
        stride = 0;
    }

    private static void free(Pulse pulse) {
        if (pulse.handle != null) {
            pulse.handle.free();
            pulse.handle = null;
        }
    }

    private static void freeAll() {
        for (Pulse pulse : PULSES) {
            free(pulse);
        }
    }

    private TouchSense() {
    }
}
