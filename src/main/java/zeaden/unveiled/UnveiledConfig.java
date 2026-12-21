package zeaden.unveiled;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class UnveiledConfig {
    public static final ModConfigSpec SERVER_SPEC;
    public static final ModConfigSpec CLIENT_SPEC;

    private static final ModConfigSpec.IntValue BATTERY_CAPACITY;
    private static final ModConfigSpec.IntValue BATTERY_TRANSFER;
    private static final ModConfigSpec.IntValue ENERGY_PER_TICK;
    private static final ModConfigSpec.IntValue HEADLAMP_ENERGY_PER_TICK;
    private static final ModConfigSpec.IntValue NIGHT_VISION_ENERGY_PER_TICK;

    private static final ModConfigSpec.DoubleValue BEAM_RANGE;
    private static final ModConfigSpec.DoubleValue BEAM_ANGLE;
    private static final ModConfigSpec.DoubleValue BEAM_SOFTNESS;
    private static final ModConfigSpec.DoubleValue BEAM_BRIGHTNESS;
    private static final ModConfigSpec.BooleanValue BEAM_SHADOWS;
    private static final ModConfigSpec.DoubleValue BEAM_FOG;

    private static final ModConfigSpec.DoubleValue HEADLAMP_RANGE;
    private static final ModConfigSpec.DoubleValue HEADLAMP_ANGLE;
    private static final ModConfigSpec.DoubleValue HEADLAMP_SOFTNESS;
    private static final ModConfigSpec.DoubleValue HEADLAMP_BRIGHTNESS;

    private static final ModConfigSpec.DoubleValue NV_GAIN;
    private static final ModConfigSpec.DoubleValue NV_TUNNEL;
    private static final ModConfigSpec.DoubleValue NV_GLARE;
    private static final ModConfigSpec.DoubleValue NV_GRAIN;
    private static final ModConfigSpec.DoubleValue NV_OVERLOAD_CAP;
    private static final ModConfigSpec.DoubleValue NV_STAR;
    private static final ModConfigSpec.DoubleValue BEAM_SWAY;
    private static final ModConfigSpec.BooleanValue TOUCH_ENABLED;
    private static final ModConfigSpec.DoubleValue TOUCH_ECHOES;
    private static final ModConfigSpec.DoubleValue NV_RECOVERY;
    private static final ModConfigSpec.DoubleValue NV_STARLIGHT;
    private static final ModConfigSpec.DoubleValue NV_STARLIGHT_RANGE;

    private static final ModConfigSpec.DoubleValue FLARE_RADIUS;
    private static final ModConfigSpec.DoubleValue FLARE_BRIGHTNESS;
    private static final ModConfigSpec.BooleanValue FLARE_SPUTTER;
    private static final ModConfigSpec.IntValue FLARE_MAX_LIGHTS;

    static {
        ModConfigSpec.Builder server = new ModConfigSpec.Builder();
        server.push("energy");
        BATTERY_CAPACITY = server.comment("FE the Flashlight Battery item can store.")
                .defineInRange("batteryCapacity", 50_000, 1, Integer.MAX_VALUE);
        BATTERY_TRANSFER = server.comment("Max FE per tick the battery item accepts/gives, and max FE per tick a light passes on to its installed battery.")
                .defineInRange("transferRate", 1_000, 1, Integer.MAX_VALUE);
        ENERGY_PER_TICK = server.comment("FE drained per tick while the flashlight is on (20 ticks = 1 second).")
                .defineInRange("energyPerTick", 2, 0, 100_000);
        HEADLAMP_ENERGY_PER_TICK = server.comment("FE drained per tick while the headlamp is on.")
                .defineInRange("headlampEnergyPerTick", 1, 0, 100_000);
        NIGHT_VISION_ENERGY_PER_TICK = server.comment("FE drained per tick while the night vision goggles are on. Image intensifiers are hungry.")
                .defineInRange("nightVisionEnergyPerTick", 4, 0, 100_000);
        server.pop();
        SERVER_SPEC = server.build();

        ModConfigSpec.Builder client = new ModConfigSpec.Builder();
        client.push("beam");
        BEAM_RANGE = client.comment("How far the beam reaches, in blocks.")
                .defineInRange("range", 32.0, 4.0, 128.0);
        BEAM_ANGLE = client.comment("Outer half-angle of the cone, in degrees.")
                .defineInRange("coneAngle", 28.0, 5.0, 85.0);
        BEAM_SOFTNESS = client.comment("Width of the soft edge of the cone, in degrees (clamped to the cone angle).")
                .defineInRange("edgeSoftness", 14.0, 0.0, 85.0);
        BEAM_BRIGHTNESS = client.comment("Brightness multiplier of the beam.")
                .defineInRange("brightness", 1.6, 0.1, 10.0);
        BEAM_SWAY = client.comment("How much a held flashlight's beam lags behind your camera when you turn and drifts about when you don't.",
                        "The flashlight model in your hand follows it. 0 holds the beam rock steady.")
                .defineInRange("sway", 1.0, 0.0, 3.0);
        BEAM_SHADOWS = client.comment("Use Veil's cheap block-based occlusion so light doesn't pass through solid blocks.")
                .define("blockShadows", true);
        BEAM_FOG = client.comment("Strength of the visible beam in the air (Veil in-scattering). 0 disables it.")
                .defineInRange("beamVisibility", 0.0, 0.0, 5.0);
        client.pop();
        client.push("headlamp");
        HEADLAMP_RANGE = client.comment("How far the headlamp reaches, in blocks. Shorter than the flashlight by design.")
                .defineInRange("range", 14.0, 4.0, 128.0);
        HEADLAMP_ANGLE = client.comment("Outer half-angle of the headlamp cone, in degrees. Wider than the flashlight.")
                .defineInRange("coneAngle", 55.0, 5.0, 85.0);
        HEADLAMP_SOFTNESS = client.comment("Width of the soft edge of the headlamp cone, in degrees (clamped to the cone angle).")
                .defineInRange("edgeSoftness", 30.0, 0.0, 85.0);
        HEADLAMP_BRIGHTNESS = client.comment("Brightness multiplier of the headlamp.")
                .defineInRange("brightness", 1.3, 0.1, 10.0);
        client.pop();
        client.push("touch");
        TOUCH_ENABLED = client.comment("A rough sense of touch in the dark: brief pale patches where you step, land, bump into a wall",
                        "or knock your head, and on the surface you punch or mine.",
                        "Client-only (nobody else sees it), and it fades out wherever it isn't dark.")
                .define("enabled", true);
        TOUCH_ECHOES = client.comment("Brightness of the footstep, bump and punch patches. 0 turns them off.")
                .defineInRange("echoes", 1.0, 0.0, 3.0);
        client.pop();
        client.push("night_vision");
        NV_GAIN = client.comment("How hard the goggles amplify the image. Higher sees deeper into the dark, and washes out anything bright sooner.")
                .defineInRange("gain", 7.0, 1.0, 30.0);
        NV_TUNNEL = client.comment("Radius of the visible circle, as a fraction of the screen height. Everything outside it is black.",
                        "Around 0.5 touches the top and bottom edges; bigger opens up the sides, smaller closes in.")
                .defineInRange("tunnelRadius", 0.62, 0.3, 1.5);
        NV_GLARE = client.comment("How strongly bright lights (flares, flashlights, lava, daylight) bloom and wash out the image. 0 disables it.")
                .defineInRange("glare", 1.0, 0.0, 3.0);
        NV_OVERLOAD_CAP = client.comment("How bright the whiteout from bright lights gets: 1 is pure blinding white, lower is a tamer gray.",
                        "Like turning off a flare's flash. The image is still washed out, just not painfully.")
                .defineInRange("overloadBrightness", 1.0, 0.2, 1.0);
        NV_RECOVERY = client.comment("How long the goggles take to recover after being blinded, in seconds (a time constant: the whiteout falls to",
                        "about a third in that time after a full-strength flash; lighter flashes recover faster).",
                        "Like the sensors burning. Lower it for a quicker recovery.")
                .defineInRange("recoverySeconds", 8.0, 0.2, 30.0);
        NV_STAR = client.comment("Star spikes: long thin streaks of light that grow from anything bright, even a distant flare.", "0 turns them off.")
                .defineInRange("starSpikes", 1.0, 0.0, 1.0);
        NV_GRAIN = client.comment("Strength of the image noise.")
                .defineInRange("grain", 0.12, 0.0, 0.5);
        NV_STARLIGHT = client.comment("Where there is no light at all (the True Darkness mod, say) the goggles have nothing to amplify, so they",
                        "fall back on a faint picture built from the depth buffer: outlines and shapes, no textures.",
                        "How bright that is. 0 turns it off.")
                .defineInRange("starlight", 0.4, 0.0, 1.0);
        NV_STARLIGHT_RANGE = client.comment("How far that fallback picture reaches, in blocks. Beyond about twice this it is lost in the dark.")
                .defineInRange("starlightRange", 24.0, 2.0, 128.0);
        client.pop();
        client.push("flare");
        FLARE_RADIUS = client.comment("How far a flare's light reaches at full brightness, in blocks.")
                .defineInRange("radius", 16.0, 2.0, 64.0);
        FLARE_BRIGHTNESS = client.comment("Brightness multiplier of flare light.")
                .defineInRange("brightness", 2.0, 0.1, 10.0);
        FLARE_SPUTTER = client.comment(
                        "In its last 3 seconds a flare sputters: it flickers on and off (up to ~7 times a second) while dying.",
                        "Set this to false to replace that with a smooth, flicker-free fade: half brightness for 2 seconds,",
                        "then a one second fade to nothing. Recommended if you are sensitive to flashing lights.")
                .define("sputter", true);
        FLARE_MAX_LIGHTS = client.comment("Most flare lights drawn at once (nearest first); keeps flare spam cheap.")
                .defineInRange("maxLights", 32, 1, 256);
        client.pop();
        CLIENT_SPEC = client.build();
    }

    // Config values throw if read before the config has loaded (e.g. tooltips in the main menu), so guard.
    public static int batteryCapacity() {
        return SERVER_SPEC.isLoaded() ? BATTERY_CAPACITY.getAsInt() : 50_000;
    }

    public static int batteryTransfer() {
        return SERVER_SPEC.isLoaded() ? BATTERY_TRANSFER.getAsInt() : 1_000;
    }

    public static int energyPerTick() {
        return SERVER_SPEC.isLoaded() ? ENERGY_PER_TICK.getAsInt() : 2;
    }

    public static int headlampEnergyPerTick() {
        return SERVER_SPEC.isLoaded() ? HEADLAMP_ENERGY_PER_TICK.getAsInt() : 1;
    }

    public static int nightVisionEnergyPerTick() {
        return SERVER_SPEC.isLoaded() ? NIGHT_VISION_ENERGY_PER_TICK.getAsInt() : 4;
    }

    public static float nightVisionGain() {
        return CLIENT_SPEC.isLoaded() ? NV_GAIN.get().floatValue() : 7f;
    }

    public static float nightVisionTunnel() {
        return CLIENT_SPEC.isLoaded() ? NV_TUNNEL.get().floatValue() : 0.62f;
    }

    public static float nightVisionGlare() {
        return CLIENT_SPEC.isLoaded() ? NV_GLARE.get().floatValue() : 1f;
    }

    public static float nightVisionStarlight() {
        return CLIENT_SPEC.isLoaded() ? NV_STARLIGHT.get().floatValue() : 0.4f;
    }

    public static float nightVisionStarlightRange() {
        return CLIENT_SPEC.isLoaded() ? NV_STARLIGHT_RANGE.get().floatValue() : 24f;
    }

    public static float nightVisionRecovery() {
        return CLIENT_SPEC.isLoaded() ? NV_RECOVERY.get().floatValue() : 8f;
    }

    public static float nightVisionStarSpikes() {
        return CLIENT_SPEC.isLoaded() ? NV_STAR.get().floatValue() : 1f;
    }

    public static float nightVisionOverload() {
        return CLIENT_SPEC.isLoaded() ? NV_OVERLOAD_CAP.get().floatValue() : 1f;
    }

    public static float nightVisionGrain() {
        return CLIENT_SPEC.isLoaded() ? NV_GRAIN.get().floatValue() : 0.12f;
    }

    public static float headlampRange() {
        return CLIENT_SPEC.isLoaded() ? HEADLAMP_RANGE.get().floatValue() : 14f;
    }

    public static float headlampAngleDegrees() {
        return CLIENT_SPEC.isLoaded() ? HEADLAMP_ANGLE.get().floatValue() : 55f;
    }

    public static float headlampSoftnessDegrees() {
        return CLIENT_SPEC.isLoaded() ? HEADLAMP_SOFTNESS.get().floatValue() : 30f;
    }

    public static float headlampBrightness() {
        return CLIENT_SPEC.isLoaded() ? HEADLAMP_BRIGHTNESS.get().floatValue() : 1.3f;
    }

    public static float beamRange() {
        return CLIENT_SPEC.isLoaded() ? BEAM_RANGE.get().floatValue() : 32f;
    }

    public static float beamAngleDegrees() {
        return CLIENT_SPEC.isLoaded() ? BEAM_ANGLE.get().floatValue() : 28f;
    }

    public static float beamSoftnessDegrees() {
        return CLIENT_SPEC.isLoaded() ? BEAM_SOFTNESS.get().floatValue() : 14f;
    }

    public static boolean touchEnabled() {
        return !CLIENT_SPEC.isLoaded() || TOUCH_ENABLED.get();
    }

    public static float touchEchoes() {
        return CLIENT_SPEC.isLoaded() ? TOUCH_ECHOES.get().floatValue() : 1f;
    }

    public static float beamSway() {
        return CLIENT_SPEC.isLoaded() ? BEAM_SWAY.get().floatValue() : 1f;
    }

    public static float beamBrightness() {
        return CLIENT_SPEC.isLoaded() ? BEAM_BRIGHTNESS.get().floatValue() : 1.6f;
    }

    public static boolean beamShadows() {
        return !CLIENT_SPEC.isLoaded() || BEAM_SHADOWS.get();
    }

    public static float beamVisibility() {
        return CLIENT_SPEC.isLoaded() ? BEAM_FOG.get().floatValue() : 0f;
    }

    public static float flareRadius() {
        return CLIENT_SPEC.isLoaded() ? FLARE_RADIUS.get().floatValue() : 16f;
    }

    public static float flareBrightness() {
        return CLIENT_SPEC.isLoaded() ? FLARE_BRIGHTNESS.get().floatValue() : 2f;
    }

    public static boolean flareSputter() {
        return !CLIENT_SPEC.isLoaded() || FLARE_SPUTTER.get();
    }

    public static int flareMaxLights() {
        return CLIENT_SPEC.isLoaded() ? FLARE_MAX_LIGHTS.get() : 32;
    }

    private UnveiledConfig() {
    }
}
