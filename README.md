# Advanced Sprint & Stamina

A Fabric mod for **Minecraft 26.4** that turns player movement into three speeds (walk, run and sprint) with a stamina system that the server validates, plus a minimal, animated stamina bar that sits directly below the **Mental Focus** concentration bar when both mods are installed.

![Stamina sprint active](docs/screenshots/sprint_active.png)

## Features

### Three movement speeds

| State | How | Speed (default) | Stamina |
|---|---|---|---|
| **Walk** | Press `W` | Vanilla walk (×1.00) | Uses none, recovers |
| **Run** | Double-tap `W` (vanilla behaviour, untouched) | Vanilla run (×1.30 over walking) | Uses none, recovers |
| **Sprint** | Hold `CONTROL` while moving | ×1.35 over running (≈ ×1.75 over walking) | Uses 10 per second |

* Double-tapping `W` stays 100% vanilla: the mod doesn't intercept it, so there are no control conflicts.
* Holding `CONTROL` while moving forward starts the sprint. If you weren't running yet, it starts running too.
* When you release `CONTROL` you go back to running (or to walking if you stopped).
* When stamina runs out, the sprint stops on its own and you keep **running**.
* You can't start a sprint with less than 15% stamina.
* The key can be rebound in **Options → Controls → Key Binds → Advanced Sprint & Stamina → Sprint (stamina)**.

### Stamina

* Starts at 100%. Sprinting uses it. Walking and running don't.
* It recovers after a **1 second delay** once the sprint stops, so the bar doesn't flicker up and down when you tap the key. It recovers at 12/s when moving and **twice as fast standing still** (24/s).
* It doesn't recover while you sprint.
* Levels: high (100–75%), normal (75–50%), low (50–25%), critical (25–10%), exhaustion (10–0%).
* **Mild penalty**: when stamina hits 0, you move 10% slower for 3 seconds. You can turn it off.
* It's saved with the player (Fabric Data Attachment). It survives leaving and re-entering the world, and refills to full when you respawn after dying.
* Creative and spectator players don't use stamina. In creative the sprint has no cost.

### HUD

* A minimal horizontal bar (81 px, the same width as the hearts), drawn with plain fills. It replaces no vanilla texture or element.
* The colour blends gradually: **green → yellow → orange → red**.
* Smooth animations: the bar glides towards its value, and a pale "trail" shows the stamina you just spent before it drains.
* While the sprint is active, a soft glint sweeps across the bar and the border lights up briefly when the sprint starts.
* At near-zero stamina (under 10%, or locked after running out), the bar pulses gently in red.
* Subtle notches at 25/50/75% mark the stamina levels.

## Compatibility with Mental Focus (concentration bar)

The two mods are **independent**: neither requires nor references the other's code, and they share no classes, identifiers, resources or mixins. This mod uses **no mixins** at all.

The stacking comes from Fabric API's standard **status bar** mechanism (`HudElementRegistry` + `HudStatusBarHeightRegistry`):

* The stamina bar registers as a status bar on the left stack, **right after the hearts** (`attachElementAfter(HEALTH_BAR)`).
* Mental Focus registers its concentration bar **before the armor** (`attachElementBefore(ARMOR_BAR)`).
* Fabric computes the stack from bottom to top: hearts → **stamina** → **concentration** → armor. The stamina bar is always directly below the concentration bar, whatever order the mods load in, and Fabric moves the armor up so nothing overlaps.
* Without Mental Focus, the stamina bar stays directly above the hearts.

The gap between the two bars can be set with `hud.separation`. If you want to place the bar somewhere else by hand, set `hud.position` to an anchor and use `offsetX`/`offsetY`.

## Requirements

* Minecraft **26.4**
* Fabric Loader **0.20.1** or newer
* Fabric API **0.169.4+26.4** or newer
* Java **25** (the Minecraft 26.4 launcher already includes it)

## Installation

1. Install Fabric Loader for Minecraft 26.4.
2. Copy `advanced-sprint-stamina-1.0.0.jar` and Fabric API into the `mods` folder.
3. (Optional) Copy Mental Focus into the same `mods` folder as well.

### Multiplayer

* The mod must be installed on the **server** and on each **client**.
* The server is in charge: it decides whether the sprint is allowed, uses up and recovers stamina, and applies the speed. A client only says whether it's holding the key, so it can't sprint forever or faster than allowed.
* Client with the mod on a server without it: plain vanilla movement, and the bar doesn't show.
* Client without the mod on a server with it: the player walks and runs normally, without the sprint.

## Configuration

File: `config/advanced-sprint-stamina.json` (created on first launch). On a server, the `movement`, `stamina` and `penalties` sections from the **server's** file apply. `controls` and `hud` are per client.

| Option | Default | Description |
|---|---|---|
| `controls.sprintKey` | `key.keyboard.left.control` | Default sprint key (the one set in Controls takes priority) |
| `controls.sprintKeyStartsRunning` | `true` | Holding the key while walking also starts running |
| `movement.walkSpeedMultiplier` | `1.0` | Walk speed |
| `movement.runSpeedMultiplier` | `1.0` | Run speed (on top of vanilla running) |
| `movement.sprintSpeedMultiplier` | `1.35` | Sprint speed (on top of running) |
| `movement.allowSprintInWaterOrFlying` | `false` | Allow the sprint while swimming, flying or riding |
| `stamina.maxStamina` | `100` | Maximum stamina |
| `stamina.drainPerSecond` | `10` | Stamina used per second of sprint |
| `stamina.regenPerSecond` | `12` | Recovery per second |
| `stamina.regenStandingMultiplier` | `2.0` | Recovery multiplier when standing still |
| `stamina.regenDelaySeconds` | `1.0` | Wait before recovery starts |
| `stamina.minPercentToStartSprint` | `15` | Minimum % needed to start a sprint |
| `stamina.creativeConsumesStamina` | `false` | Whether creative uses stamina |
| `penalties.enabled` | `true` | Penalty when stamina runs out |
| `penalties.exhaustedSpeedReduction` | `0.10` | Speed reduction (10%) |
| `penalties.exhaustedDurationSeconds` | `3.0` | How long the penalty lasts |
| `hud.visible` | `true` | Show the bar |
| `hud.position` | `STATUS_BAR` | `STATUS_BAR` (below the concentration bar) or `TOP_LEFT`, `TOP_CENTER`, `TOP_RIGHT`, `BOTTOM_LEFT`, `BOTTOM_CENTER`, `BOTTOM_RIGHT`, `ABOVE_HOTBAR` |
| `hud.offsetX` / `hud.offsetY` | `0` / `0` | Horizontal / vertical offset in pixels |
| `hud.separation` | `1` | Gap to the bar above it (concentration bar) |
| `hud.width` / `hud.height` | `81` / `5` | Bar size |
| `hud.hideWhenFull` | `false` | Hide the bar when it's full |
| `hud.showPercentage` | `false` | Show the percentage |
| `hud.animationSpeed` | `10` | Animation speed |
| `hud.colors.*` | green / yellow / orange / red | `#RRGGBB` or `#AARRGGBB` colours: `high`, `medium`, `low`, `critical`, `background`, `border`, `sprintAccent` |

## Controls

| Action | Default key |
|---|---|
| Walk | `W` |
| Run | `W` `W` (double tap) or the vanilla sprint key |
| Sprint (stamina) | Hold `Left Control` while moving |

> By default the vanilla sprint key and the stamina sprint key are both `Left Control`. Minecraft 26.4 lets several actions share one key, so pressing `CONTROL` starts running and the sprint at the same time. The Controls menu may mark the shared key as duplicated. That's expected and harmless. If you prefer, rebind either one.

## Screenshots

Taken automatically by the in-game tests, with Advanced Sprint & Stamina **and** Mental Focus installed together.

Close-up (in each pair: the Mental Focus concentration bar on top, the stamina bar right below it; first while sprinting, then exhausted):

![Concentration and stamina bars](docs/screenshots/with_mental_focus.png)

| Running (full) | Sprint active | Low stamina |
|---|---|---|
| ![](docs/screenshots/running_full.png) | ![](docs/screenshots/sprint_active.png) | ![](docs/screenshots/low_orange.png) |

| Exhausted | Recovering |
|---|---|
| ![](docs/screenshots/exhausted.png) | ![](docs/screenshots/recovering.png) |

## Building from source

```bash
./gradlew build                 # jar in build/libs + unit tests
./gradlew runClientGameTest     # in-game tests (singleplayer + dedicated server)
./gradlew runClientGameTest -PextraTestMods=/path/mental-focus.jar   # compatibility test
```

## Tests

* **Unit tests** (`src/test`, 10 tests): drain, recovery, recovery delay, faster recovery when standing still, lockout at 0, minimum to start, penalty, levels, speed multipliers, config validation.
* **In-game tests** (`src/gametest`, Fabric Client GameTest API, real Minecraft 26.4 client):
  * Singleplayer: walk with `W` (no running, no cost), run with a double tap on `W` (no cost), sprint with `CONTROL` (uses ~10/s). Measured speeds: walk 0.216, run 0.281 (×1.30) and sprint 0.379 blocks/tick (×1.35 over running). When it runs out, the sprint stops and you keep running at 91–93% speed (penalty). It recovers at 24/s standing still. Holding the key while standing still uses nothing. No modifier is left over when walking. Stamina is saved when leaving and re-entering the world. Creative mode is exempt.
  * **Dedicated server** (multiplayer): sync, server-side drain, client value = server value, a forged "sprinting" while standing still gets nothing, disconnect and reconnect with no leftover modifier.
  * HUD: the stamina bar sits right above the hearts. **With Mental Focus loaded**, the concentration bar sits directly above stamina (checked against the real Fabric status-bar offsets).
* **Dedicated server** started with `runServer`: the mod loads without client classes and the server shuts down cleanly.

## Technical design

* `StaminaSimulation`: pure stamina rules (no Minecraft dependencies), covered by unit tests.
* `StaminaServer`: runs once per server tick for each player. It checks that the player is really running, moving forward and on the ground before allowing the sprint. It applies **one** transient `movement_speed` modifier (namespaced id `advanced_sprint_stamina:movement_speed`) and only touches it when its value changes, so it fits in with other movement mods that use their own modifiers.
* Network: `sprint_intent` (client → server, only when the key changes) and `stamina_sync` (server → client, at most every 4 ticks, or right away when the state changes).
* HUD: `HudElementRegistry` + `HudStatusBarHeightRegistry` from Fabric API.

## Known limitations

* The sprint only works on the ground. Swimming, flying, gliding or riding is disabled by default (`allowSprintInWaterOrFlying`).
* Speed is applied through the `movement_speed` attribute, so the FOV opens slightly while sprinting, just like vanilla running. It can be reduced with the vanilla "FOV Effects" option.
* With high latency, the sprint kicks in after a round trip to the server (it's validated server-side).

## License

[MIT](LICENSE)
