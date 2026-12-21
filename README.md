# Unveiled

A Minecraft **1.21.1 / NeoForge** mod about lighting and sight tech built on [Veil](https://github.com/FoundryMC/Veil).
It currently adds a flashlight powered by Forge Energy (FE), flares and flarrows. Wearables and shader-based
sight (night vision and friends) are planned. This mod replaces the older `flashlight-mod`, and its ids are not
compatible with it.

The flashlight:
The beam is a [Veil](https://github.com/FoundryMC/Veil) deferred **spot light**. No light-level tricks or invisible
light blocks are involved, so it's a real directional cone that follows your hand, and other players see it too.

## Features

- **Flashlight**: right-click to toggle. Drains FE while lit (default 2 FE/tick) and clicks off when it runs dry.
  In your hand it tips forward to point down the beam when it's on. A hand-held light isn't rock steady: the beam
  trails your camera a little when you turn and drifts gently when you don't, and the model in your hand follows it.
  Client config `beam.sway` scales that (0 holds it steady). Other players see the sway too.
- **Needs an external battery.** The flashlight and headlamp store no power of their own. They run on an installed
  battery: **any item exposing the standard NeoForge FE item capability** (`Capabilities.EnergyStorage.ITEM`). That's
  the common interface tech mods use, so Mekanism energy tablets and other mods' rechargeable batteries just work
  (tested against Mekanism 10.7.19) and stay installed as they drain. Without a battery they do nothing.
- **Disposable Flashlight Battery**: a craftable, pre-charged (default 50,000 FE) battery so the mod works on its own.
  It is not rechargeable and is used up when empty.
- **Charge it with anything that speaks FE.** The flashlight exposes an FE item capability that passes charge on to the
  installed rechargeable battery. It can't be drained from the outside.
- **Bundle-style battery slot** (no GUI): in any inventory screen, right-click a battery onto the flashlight (or the
  flashlight onto a battery) to install it. Right-click the flashlight with an empty cursor to take the battery out.
- Energy bar on the item, tooltip with charge and battery info.
- Creative players don't consume power.

### Headlamp

A lamp worn on the head: a wider, shorter-range beam than the flashlight (55° cone, 14 blocks by default) from your
forehead. Right-click to wear it in the head slot like a helmet, then toggle it with the **Toggle Headlamp** key
(default `H`; rebind it, with modifiers if you like, in Controls under Unveiled). It uses the same battery slot as the
flashlight, at half the drain by default.

- **Accessories (optional):** if [Accessories](https://modrinth.com/mod/accessories) is installed, the headlamp also
  fits its `hat` slot and works from there. Nothing is required; without it only the head slot is used.
- **Both slots at once:** if you wear one in the head slot and another in the hat slot, the head-slot one is the
  headlamp: only it shines, drains and answers the key.
- Recipe: leather ×3 on top, then iron ingot, glass pane, iron ingot, with redstone below.

### Night vision goggles

A Veil post-processing shader that turns the dark into a bright green picture, so you can see a long way without
carrying a light. Worn in the head slot (or the Accessories `face` slot) and toggled with the **Toggle Night Vision**
key (default `N`). Only you see the effect.

Every sight tech here has a flaw, and the goggles' are:
- **Monochrome:** it's all green; colour is gone.
- **Glare:** bright things clip to white and bloom into a halo, so flares, flashlight beams, lava and daylight wash the
  view out. Standing near a flare is worse than the dark.
  If the pure white is too much, `overloadBrightness` in the client config caps the whiteout at a tamer gray. Bright cores, even a distant flare, also throw star spikes
  (`starSpikes`) whose arms grow longer as the light gets closer and bigger, and the whiteout comes on fast but fades slowly (about 10 seconds at the default), the longer the harder you were
  hit, like burnt sensors: an afterimage stays on screen where you were looking while it fades (`recoverySeconds`).
- **Tunnel vision:** the picture is a circle with black round it, and it's grainy.
- **Starved:** it amplifies the light that's there. With no light at all (the True Darkness mod, say) it has only a
  faint outline-and-shapes picture built from depth: no textures, and it fades out within a few dozen blocks.
- **Hungry:** 4 FE/tick by default, four times the headlamp.

Same battery slot as the other lights. Recipe: leather ×3, then amethyst shard / glow ink sac / amethyst shard, then
iron / redstone / iron. If you wear a pair in both the head slot and an Accessories slot, the head-slot pair counts.
Tuning (client config `night_vision`): `gain`, `tunnelRadius`, `glare`, `overloadBrightness`, `starSpikes`, `recoverySeconds`, `grain`, `starlight`, `starlightRange`; server `nightVisionEnergyPerTick`.

### Sense of touch

Even with no light at all, you can feel your way around. In the dark, brief pale patches (grayscale, a second or so)
show up where each foot comes down, where you land, where you bump into a wall or knock your head, and on the surface
you punch or mine. It is a client-only effect (nobody else sees it), and only for complete darkness: any light at all
turns it off, including your own flashlight or headlamp, a burning flare nearby, and night vision goggles that are on
(they would just be blown out by it). Client config `touch`: `enabled` and `echoes` (brightness, 0 turns the patches
off).

### Flarrows

A flare on an arrow. Fire it from **any bow or crossbow** (it's in the `minecraft:arrows` tag, so modded bows work
too, and dispensers can shoot it). Unlike thrown flares it **sticks**: in blocks, and in the entities it hits, riding
along with them. It deals a fixed 1 point of damage (draw strength, Power and the like don't matter), burns on the same
one-minute timeline with the same light, colors and sputter as a flare, and can't be picked up.

- **Craft** 8 at a time like flares, with an arrow in place of the stick: gunpowder + paper + arrow (+ a dye).
- **Or** put 1 arrow and 8 flares in the grid for 8 flarrows. If the 8 flares are all one color the flarrows keep it;
  mixed colors give undyed flarrows. (This recipe is code-defined, so recipe viewers like JEI may not list it.)
- **Recolor** like flares: 8 flarrows + one dye = 8 flarrows in that color.

### Flares

Disposable throwable lights, and a Veil point light that follows each one.

- **Throw** with right-click (dispensers can fire them too). They bounce, roll and fall off edges rather than sticking,
  can't be picked back up, and deal **1 point of damage** to the first entity they hit.
- **Craft** 8 at a time: gunpowder + paper + a stick for undyed (warm white) flares, adding **a dye** for dyed ones. Any vanilla dye tints both the item and the light (black gives a blacklight violet). To **recolor**,
  put 8 flares of any colors plus one dye in the grid to get 8 flares in that dye's color. (The stick keeps the undyed
  recipe from clashing with vanilla's firework rocket recipes, which also use gunpowder + paper.)
- **Lifetime: exactly one minute.** Full brightness for 45 s, dimming to half over the next 12 s, then a 3 s sputter
  as it dies. If flashing lights bother you, set `sputter = false` in the client config for a smooth, flicker-free fade
  (half brightness, then a one second fade to nothing) instead.
- Like the flashlight beam, flare light is visual only: it doesn't change the block light level or mob spawning.

### Recipes

| Item | Pattern |
|------|---------|
| Headlamp | leather ×3, then iron / glass pane / iron, redstone below |
| Night vision goggles | leather ×3, then amethyst shard / glow ink sac / amethyst shard, iron / redstone / iron |
| Flashlight | glass pane / iron, redstone, iron / iron (`" G "`, `"IRI"`, `" I "`) |
| Flarrows | gunpowder + paper + arrow: 8 (+ dye for dyed); 1 arrow + 8 flares: 8; 8 flarrows + dye: recolor |
| Flares | gunpowder + paper + stick: 8 flares; add a dye for 8 dyed flares; 8 flares + dye: recolor |
| Disposable Flashlight Battery | copper ingot on top, then two rows of iron, redstone, iron (crafted fully charged) |

## Requirements

- Minecraft 1.21.1, NeoForge 21.1.x
- [Veil](https://modrinth.com/mod/veil) 4.6.0+ (**client only**; dedicated servers don't need it)

Veil's deferred lighting is also what other Veil lights use, so shader packs follow Veil's own compatibility rules.
If you use Iris, see Veil's notes on its light compat.

## Configuration

- `unveiled-server.toml` (synced to clients): `batteryCapacity`, `transferRate`,
  `energyPerTick`, `headlampEnergyPerTick`.
- `unveiled-client.toml`: beam `range`, `coneAngle`, `edgeSoftness`, `brightness`, `blockShadows` (Veil's cheap
  block-based occlusion), `beamVisibility` (in-air volumetric haze; 0 = off); headlamp `range`, `coneAngle`,
  `edgeSoftness`, `brightness`; flare `radius`, `brightness`, `sputter` and `maxLights`.

## Building

```bash
./gradlew build        # jar in build/libs
./gradlew runClient    # dev client with Veil on the classpath
```

Java 21 is required.

### Branches and releases

- `indev` is where development happens. Every push to it builds and refreshes a rolling **Indev build** pre-release
  with the jar attached. Unstable; expect breakage.
- `main` only receives finished releases, merged from `indev`. Pushes to `main` build but never publish.
- A tag such as `v0.1.0` publishes a permanent release. The tag must be on a commit that is already on `main`, and
  `mod_version` in `gradle.properties` must match it (it names the jar). The `## 0.1.0` section of `CHANGELOG.md`
  becomes the release notes.

## Design notes

- Power drain is billed server-side in 10-tick chunks. Every change to a stack's components is synced to the owner
  and all nearby players, so draining every tick would resend the stack 20 times a second.
- State lives in data components: `unveiled:energy`, `unveiled:active`, `unveiled:battery` (a one-slot
  `ItemContainerContents`, chosen because it has proper `equals`; a raw `ItemStack` component would not).
- Everything Veil-specific is in `zeaden.unveiled.client.BeamManager`, which is only ever loaded on the client.

## Assets & licensing

- Code: [MIT](LICENSE).
- Models and textures are **original work** made for this project, released under the same MIT license
  (CC0-equivalent for practical purposes). They are plain vanilla JSON cuboid models plus 16x16 palette textures,
  regenerated by `tools/gen_assets.py`; no third-party artwork is included, so there is nothing to attribute.
- Veil is LGPL-3.0 and is used as an unmodified runtime dependency (not bundled in this repository or jar).
