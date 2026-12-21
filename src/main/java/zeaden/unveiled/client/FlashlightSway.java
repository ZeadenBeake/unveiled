package zeaden.unveiled.client;

import zeaden.unveiled.UnveiledConfig;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * How far a held flashlight's beam is knocked off the direction its player looks. A hand-held light doesn't track the
 * head perfectly: it trails a little behind when you turn and drifts about gently when you stand still. Both the beam
 * ({@link BeamManager}) and the first-person model ({@link FlashlightHandTransform}) read the same offsets, so the lens
 * always points where the light goes.
 *
 * <p>Offsets are in degrees, in Minecraft's own conventions: positive yaw is toward the player's right, positive pitch
 * is downward.
 */
public final class FlashlightSway {
    public record Offset(float yaw, float pitch) {
        public static final Offset NONE = new Offset(0f, 0f);
    }

    /** How much of a camera turn the beam fails to follow at first; the spring then pulls it back. */
    private static final float LAG_FOLLOW = 0.4f;
    private static final float MAX_LAG_DEGREES = 9f;
    /** Spring that pulls the lag back to zero: natural frequency (rad/s) and damping ratio (under 1 overshoots a hair). */
    private static final float SPRING_FREQUENCY = 11f;
    private static final float SPRING_DAMPING = 0.55f;
    /** Idle drift amplitude in degrees, before walking and the config multiplier. */
    private static final float DRIFT_DEGREES = 0.9f;

    private static final class State {
        boolean started;
        float lastYaw, lastPitch;
        float yaw, pitch, yawVelocity, pitchVelocity;
        final float phase;
        Offset current = Offset.NONE;

        State(UUID id) {
            // Keeps two players' flashlights from drifting in lockstep.
            this.phase = (id.hashCode() & 0xFFFF) / 10430.378f;
        }
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    /** Advances the sway of {@code player}'s flashlight by {@code dt} seconds and returns the new offset. */
    public static Offset update(Player player, float viewYaw, float viewPitch, float dt, double timeSeconds) {
        float strength = UnveiledConfig.beamSway();
        if (strength <= 0f) {
            return Offset.NONE;
        }
        State state = STATES.computeIfAbsent(player.getUUID(), State::new);
        if (!state.started) {
            state.started = true;
            state.lastYaw = viewYaw;
            state.lastPitch = viewPitch;
        }

        // The camera turned, the beam only partly followed.
        state.yaw = Mth.clamp(state.yaw - Mth.wrapDegrees(viewYaw - state.lastYaw) * LAG_FOLLOW,
                -MAX_LAG_DEGREES, MAX_LAG_DEGREES);
        state.pitch = Mth.clamp(state.pitch - (viewPitch - state.lastPitch) * LAG_FOLLOW,
                -MAX_LAG_DEGREES, MAX_LAG_DEGREES);
        state.lastYaw = viewYaw;
        state.lastPitch = viewPitch;

        // Spring it back toward the camera direction (small steps keep it stable at any frame rate).
        float remaining = Math.min(dt, 0.1f);
        while (remaining > 0f) {
            float step = Math.min(remaining, 1f / 120f);
            remaining -= step;
            float w = SPRING_FREQUENCY;
            state.yawVelocity += (-w * w * state.yaw - 2f * SPRING_DAMPING * w * state.yawVelocity) * step;
            state.pitchVelocity += (-w * w * state.pitch - 2f * SPRING_DAMPING * w * state.pitchVelocity) * step;
            state.yaw += state.yawVelocity * step;
            state.pitch += state.pitchVelocity * step;
        }

        // Slow idle drift, a little stronger while walking.
        double t = timeSeconds + state.phase;
        float walking = 1f + (float) Math.min(player.getDeltaMovement().horizontalDistance() * 6.0, 1.5);
        float amplitude = DRIFT_DEGREES * walking;
        float driftYaw = (float) (Math.sin(t * 0.9) * 0.6 + Math.sin(t * 1.9 + 1.7) * 0.4) * amplitude;
        float driftPitch = (float) (Math.sin(t * 1.1 + 0.5) * 0.6 + Math.sin(t * 2.3 + 2.9) * 0.4) * amplitude * 0.8f;

        state.current = new Offset((state.yaw + driftYaw) * strength, (state.pitch + driftPitch) * strength);
        return state.current;
    }

    /** The offset computed this frame for {@code player}, or none. */
    public static Offset get(UUID player) {
        State state = STATES.get(player);
        return state == null ? Offset.NONE : state.current;
    }

    /** Forgets everyone not in {@code keep} (they put their flashlight away), so the next time starts from rest. */
    public static void retainOnly(Set<UUID> keep) {
        STATES.keySet().retainAll(keep);
    }

    public static void clear() {
        STATES.clear();
    }

    private FlashlightSway() {
    }
}
