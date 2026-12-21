package zeaden.unveiled.client;

import zeaden.unveiled.item.PoweredItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * How the flashlight sits in your first-person hand: held upright while it's off, tipped forward to point down the beam
 * when it's on (eased in and out), and swung along with the beam's sway. Nothing here moves your arm; with an item in
 * hand vanilla only draws the item.
 */
public final class FlashlightHandTransform implements IClientItemExtensions {
    /** How far the lens tips from upright to point ahead, in degrees. */
    private static final float TILT_DEGREES = 75f;
    /** The tilt turns about a point a little above where the hand sits, so the grip stays in view while the lens goes forward. */
    private static final float TILT_PIVOT_Y = 0.12f;
    /** The sway turns about a point toward the player (the hand), so the lens end swings further than the grip. */
    private static final float SWAY_PIVOT_Z = 0.2f;
    /** Seconds the tilt takes to settle (the time constant of the ease). */
    private static final float TILT_EASE_SECONDS = 0.09f;

    private final float[] tilt = new float[2];
    private final long[] lastNanos = new long[2];

    @Override
    public boolean applyForgeHandTransform(PoseStack poseStack, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                           float partialTick, float equipProcess, float swingProcess) {
        // Vanilla's own pose for an ordinary held item (ItemInHandRenderer.renderArmWithItem): the swing, the spot
        // by the hip, and the swing's twist. We take it over so we can add to it afterwards.
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float swingRoot = Mth.sqrt(swingProcess);
        poseStack.translate(side * -0.4f * Mth.sin(swingRoot * Mth.PI), 0.2f * Mth.sin(swingRoot * Mth.TWO_PI),
                -0.2f * Mth.sin(swingProcess * Mth.PI));
        poseStack.translate(side * 0.56f, -0.52f + equipProcess * -0.6f, -0.72f);
        float twist = Mth.sin(swingProcess * swingProcess * Mth.PI);
        poseStack.mulPose(Axis.YP.rotationDegrees(side * (45f + twist * -20f)));
        float swing = Mth.sin(swingRoot * Mth.PI);
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * swing * -20f));
        poseStack.mulPose(Axis.XP.rotationDegrees(swing * -80f));
        poseStack.mulPose(Axis.YP.rotationDegrees(side * -45f));

        boolean on = PoweredItem.isOn(stack);
        float tipped = easeTilt(arm, on);
        FlashlightSway.Offset sway = on ? FlashlightSway.get(player.getUUID()) : FlashlightSway.Offset.NONE;
        if (tipped > 0f || sway != FlashlightSway.Offset.NONE) {
            // The sway first, about the view's own axes (the same turn the beam makes), then the tip over it.
            poseStack.translate(0f, 0f, SWAY_PIVOT_Z);
            poseStack.mulPose(Axis.YP.rotationDegrees(-sway.yaw()));
            poseStack.mulPose(Axis.XP.rotationDegrees(-sway.pitch()));
            poseStack.translate(0f, TILT_PIVOT_Y, -SWAY_PIVOT_Z);
            poseStack.mulPose(Axis.XP.rotationDegrees(-TILT_DEGREES * tipped));
            poseStack.translate(0f, -TILT_PIVOT_Y, 0f);
        }
        return true;
    }

    /** Moves the arm's tilt toward 1 while the light is on and toward 0 while it's off, independent of frame rate. */
    private float easeTilt(HumanoidArm arm, boolean on) {
        int i = arm == HumanoidArm.RIGHT ? 0 : 1;
        long now = System.nanoTime();
        float dt = lastNanos[i] == 0 ? 0f : Mth.clamp((now - lastNanos[i]) / 1_000_000_000f, 0f, 0.1f);
        lastNanos[i] = now;
        float target = on ? 1f : 0f;
        tilt[i] += (target - tilt[i]) * (1f - (float) Math.exp(-dt / TILT_EASE_SECONDS));
        if (Math.abs(target - tilt[i]) < 0.002f) {
            tilt[i] = target;
        }
        return tilt[i];
    }
}
