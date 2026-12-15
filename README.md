# Survival Mind & Body (Fabric · Minecraft 26.4)

A single survival mod that combines **body** and **mind**:

* **Body: Advanced Sprint & Stamina.** Three movement speeds (walk, run and sprint), a stamina system validated by the server, and a minimal animated bar.
* **Mind: Mental Focus.** A **mental concentration** stat (0–100%) that drops with lack of sleep, damage, danger, long expeditions and negative effects, and recovers by sleeping and resting. The lower it gets, the more it affects your vision: vignette, haze, real world blur, camera sway, heartbeats and micro-sleeps.

Both bars share the HUD: **concentration** on top, **stamina** right below it, both above the hearts.

![Concentration and stamina bars](docs/screenshots/with_mental_focus.png)

> Version 2.0.0 merges the former mods **Advanced Sprint & Stamina 1.0.0** and **Mental Focus 1.0.0**. Saved data and config files from both are still compatible (see [Upgrading from the separate mods](#upgrading-from-the-separate-mods)).

## Requirements

| Component | Version |
|---|---|
| Minecraft | 26.4 |
| Fabric Loader | 0.20.1 or later |
| Fabric API | 0.169.4+26.4 or later |
| Java | 25 (the Minecraft 26.4 launcher already includes it) |

## Installation

1. Install Fabric Loader 0.20.1+ for Minecraft 26.4 (official installer from fabricmc.net).
2. Copy `survival-mind-body-2.0.0.jar` and Fabric API into the `mods` folder (`%APPDATA%\.minecraft\mods`).
3. Launch the Fabric profile.

**Multiplayer:** the mod must be on the **server** and on **every client**. The server controls all the logic (stamina, concentration, penalties). A client only sends whether it is holding the sprint key, and it receives its own values.

### Upgrading from the separate mods

* Remove `advanced-sprint-stamina-1.0.0.jar` and `mental-focus-1.0.0.jar` from `mods`. If you forget, nothing breaks: this mod declares that it *provides* `advanced_sprint_stamina` and `mentalfocus`, and Fabric automatically drops the old jars (tested).
* The data identifiers (`advanced_sprint_stamina:stamina`, `mentalfocus:focus`, …) and the config files have not changed, so worlds and settings carry over as they are.

---

## Body: movement and stamina

| State | How | Speed (default) | Stamina |
|---|---|---|---|
| **Walk** | `W` | Vanilla (×1.00) | Uses none, recovers |
| **Run** | Double tap `W` (vanilla, untouched) | ×1.30 over walking | Uses none, recovers |
| **Sprint** | Hold `Left Control` while moving | ×1.35 over running (≈ ×1.75 over walking) | Uses 10/s |

* Holding the sprint key while walking also starts running. Releasing it takes you back to running.
* At 0 the sprint stops and you keep **running**. You can't sprint again until you have 15%.
* Mild penalty when it runs out: 10% slower for 3 s.
* Recovery after a **1 s** delay: 12/s when moving, **24/s standing still**. No recovery while sprinting.
* Levels: high (100–75), normal (75–50), low (50–25), critical (25–10), exhausted (10–0).
* Saved with the player. Refills to full on respawn. Creative and spectator don't use stamina.
* Key: **Options → Controls → Key Binds → Advanced Sprint & Stamina → Sprint (stamina)**. By default it shares `Left Control` with the vanilla sprint key, which Minecraft 26.4 allows (the menu may flag it as duplicated; that's expected).

**Stamina bar:** 81 px wide (like the hearts), drawn with plain fills. The colour blends from green to yellow, orange and red. The fill animates smoothly, with a pale trail for stamina you just spent. While sprinting, a light sweeps across it and the border lights up. Near zero it pulses gently in red. It has notches at 25/50/75%.

## Mind: Mental Focus

**Loss** (per in-game minute values, all configurable):
- No sleep: after 1 in-game day awake (the vanilla *time since rest* stat, the same one phantoms use), 0.6%/min, rising with each extra day up to ×3.
- Damage: 0.45% per heart, +0.35% per heart if the damage is repeated (within 8 s of another hit).
- Danger: 1.2%/min while a hostile mob chases you within 16 blocks, +0.4 for each extra hostile (max 5).
- Exploration: after 12 min of continuous travel without resting, 0.5%/min (it ramps in gently).
- Negative effects: nausea, darkness, blindness, poison, wither, hunger, weakness, slowness, mining fatigue, bad omen (scales with level, capped at 4%/min).

**Recovery:**
- Sleeping through the night: +45% (at most once every 6000 ticks, to prevent bed abuse).
- In bed: +6%/min.
- Resting (still for 6 s, no damage or danger): +2.5%/min; +1.5 in a safe area (covered, lit, no hostiles); +2 next to a lit campfire; +1 seated (boat, minecart, mount).
- Eating: +0.25% per hunger point restored.
- When you die, you respawn with at least 70%.

**Penalties** (below 10%, can be turned off): −20% mining speed, −6% movement, −10% attack speed. They are temporary attribute modifiers and are never saved.

**Visual effects** (progressive, ~3 s transitions):

| Concentration | Effect |
|---|---|
| 100–75% | None |
| 75–50% | Very subtle vignette |
| 50–25% | Stronger vignette, haze at the edges, slight dimming, camera sway and FOV "breathing" |
| 25–10% | Very dark edges, real world blur (Minecraft's native blur, radius 1), visual and audible heartbeat, tunnel vision |
| 10–0% | Intense vignette, blur radius 2, disorientation, micro-sleeps (eyelids half close every 12–30 s), penalties |

The center of the screen is never covered and the HUD always stays sharp.

**Commands:** `/mentalfocus` or `/mentalfocus get` (your concentration). Operators also get `/mentalfocus get <player>`, `set <players> <0-100>`, `add <players> <±value>` and `reload` (reloads the config without restarting).

| 100% | 60% | 35% | 18% | 5% |
|---|---|---|---|---|
| ![](docs/screenshots/mentalfocus/0000_mentalfocus-100.png) | ![](docs/screenshots/mentalfocus/0001_mentalfocus-60-moderate.png) | ![](docs/screenshots/mentalfocus/0002_mentalfocus-35-low.png) | ![](docs/screenshots/mentalfocus/0003_mentalfocus-18-critical.png) | ![](docs/screenshots/mentalfocus/0004_mentalfocus-5-exhausted.png) |

---

## HUD: how the two bars stack

Both bars are Fabric API *status bars* (`HudElementRegistry` + `HudStatusBarHeightRegistry`). Neither replaces anything in the vanilla HUD:

* Stamina is attached **after the hearts** and concentration **before the armor**.
* Fabric stacks them from the bottom up: hearts → **stamina** → **concentration** → armor. The armor and other mods' bars move up instead of overlapping.
* Measured in-game: hearts at 39 px, stamina at 46 px (7 px tall), concentration at 55 px (9 px tall).

Each bar can be hidden or moved to a free anchor in its own config.

## Configuration

Two files are created on first launch, both with balanced default values. Invalid values are corrected automatically. In multiplayer, the mechanics use the server's config, and the HUD and visual effects use each client's.

### `config/advanced-sprint-stamina.json` (body)

| Option | Default | Description |
|---|---|---|
| `controls.sprintKey` | `key.keyboard.left.control` | Default key (the one set in Controls takes priority) |
| `controls.sprintKeyStartsRunning` | `true` | The key also starts running |
| `movement.walkSpeedMultiplier` / `runSpeedMultiplier` / `sprintSpeedMultiplier` | `1.0` / `1.0` / `1.35` | Speeds |
| `movement.allowSprintInWaterOrFlying` | `false` | Sprint while swimming, flying or riding |
| `stamina.maxStamina` | `100` | Maximum |
| `stamina.drainPerSecond` / `regenPerSecond` | `10` / `12` | Drain and recovery per second |
| `stamina.regenStandingMultiplier` | `2.0` | Recovery when standing still |
| `stamina.regenDelaySeconds` | `1.0` | Delay before recovery starts |
| `stamina.minPercentToStartSprint` | `15` | Minimum % to start a sprint |
| `stamina.creativeConsumesStamina` | `false` | Creative uses stamina |
| `penalties.enabled` / `exhaustedSpeedReduction` / `exhaustedDurationSeconds` | `true` / `0.10` / `3.0` | Exhaustion penalty |
| `hud.visible` / `position` | `true` / `STATUS_BAR` | Visibility and position (`STATUS_BAR` or `TOP_LEFT`, `TOP_CENTER`, `TOP_RIGHT`, `BOTTOM_LEFT`, `BOTTOM_CENTER`, `BOTTOM_RIGHT`, `ABOVE_HOTBAR`) |
| `hud.offsetX` / `offsetY` / `separation` | `0` / `0` / `1` | Offsets and gap to the concentration bar |
| `hud.width` / `height` | `81` / `5` | Size |
| `hud.hideWhenFull` / `showPercentage` / `animationSpeed` | `false` / `false` / `10` | Display |
| `hud.colors.*` | green/yellow/orange/red | `#RRGGBB` or `#AARRGGBB`: `high`, `medium`, `low`, `critical`, `background`, `border`, `sprintAccent` |

### `config/mentalfocus.json` (mind)

- `drain.*`: global multiplier and each loss source (including the `effectsPerMinute` table).
- `recovery.*`: full sleep, bed, rest, safe area, campfire, seated, food, focus on respawn, cooldown.
- `penalties.*`: `enabled`, `threshold`, `miningSpeed`, `movementSpeed`, `attackSpeed`.
- `thresholds.*`: `moderate` (75), `low` (50), `critical` (25), `exhausted` (10).
- `visuals.*`: `enabled`, `vignetteIntensity` (0–2), `blurEnabled`, `shaderBlurEnabled`, `distortionEnabled`, `distortionIntensity`, `pulseEnabled`, `soundsEnabled`.
- `hud.*`: `showBar`, `position` (`ABOVE_HOTBAR`, `TOP_LEFT`, `TOP_CENTER`, `TOP_RIGHT`, `BOTTOM_LEFT`, `BOTTOM_RIGHT`), `offsetX`, `offsetY`, `width`, `showPercentage`, `hideWhenFull`.

## Controls

| Action | Key |
|---|---|
| Walk | `W` |
| Run | `W` `W` (double tap) or the vanilla sprint key |
| Sprint (stamina) | Hold `Left Control` while moving |

## Architecture

The two systems live in separate packages inside the same mod. They share no state and only meet in the HUD stacking.

| Package | Contents |
|---|---|
| `dev.advsprint.stamina` | Pure stamina rules (`StaminaSimulation`, testable), levels, movement states, data attachment |
| `dev.advsprint.server` | Per-tick server logic: validation, a single transient `movement_speed` modifier, throttled sync |
| `dev.advsprint.network` | `sprint_intent` (client → server, only on key change) and `stamina_sync` (server → client) |
| `dev.advsprint.client` | Key binding, synced state, stamina bar |
| `dev.mentalfocus.focus` | Pure focus math, levels, data attachments (persistence and sync to the owning player) |
| `dev.mentalfocus.server` | Per-player evaluation once per second, staggered across ticks; damage, sleep and respawn events; penalties |
| `dev.mentalfocus.client` | Smoothing, effects overlay, concentration bar and 3 minimal mixins (FOV, camera sway, blur radius) |

No Minecraft files are modified. The stamina system uses no mixins.

## Building and testing

```bash
./gradlew build                # compiles + 20 unit tests -> build/libs/survival-mind-body-2.0.0.jar
./gradlew runClientGameTest    # in-game tests (opens a window): stamina + Mental Focus
```

Requires JDK 25. Mental Focus textures are generated with `java tools/GenerateTextures.java src/main/resources/assets/mentalfocus`.

### Results for 2.0.0

* **Unit tests:** 20/20 (10 stamina + 10 focus).
* **In-game tests:** both suites pass in the same run, with the combined jar.
  * **Stamina** (30 checks):
    * Singleplayer: measured walk 0.216 / run 0.281 / sprint 0.379 blocks/tick, drain and recovery, lockout, penalty, persistence and creative.
    * Dedicated server: sync, server-side validation, reconnection.
    * HUD: the concentration bar sits directly above the stamina bar.
  * **Mental Focus** (11 checks): initial value, sync at 60/35/18/5%, penalties applied and removed, damage, nausea, persistence and re-sync.
* **Dedicated server** (`runServer`): both systems load without client classes. With the old `mental-focus-1.0.0.jar` also in `mods`, Fabric drops it and the mod initializes only once.

## Known limitations

- Stamina sprint only on the ground by default (`allowSprintInWaterOrFlying`).
- Speed is applied through the `movement_speed` attribute, so the FOV opens slightly while sprinting (vanilla's "FOV effects" option reduces it).
- With high latency, the sprint kicks in after a round trip to the server (it's validated server-side).
- The real blur uses the native blur, whose radius is an integer. It appears from "critical" in two steps (1 and 2). Below 25% the haze, which is continuous, smooths the transition. It can be turned off with `shaderBlurEnabled`.
- The native blur can only be used once per frame, so it turns off while a screen is open (inventory, menus).
- Mental Focus's own multiplayer sync uses Fabric's official API (data attachments). Its in-game test covers singleplayer. The dedicated-server test in this repository covers stamina.
- On the original test machine, Minecraft 26.4's **Vulkan** backend hung with the OBS hook injected. With OpenGL everything worked. If it happens: Options → Video → Graphics API → OpenGL.

## License

[MIT](LICENSE)
