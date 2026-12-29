# Flex Client

A small client-side utility mod for Minecraft 26.3 (Fabric).

## Build

Needs JDK 25.

    ./gradlew build        (Windows: gradlew.bat build)

The mod jar lands in `build/libs/` (use the one without `-sources`). Put it in your
`mods` folder along with Fabric API. To try it straight from the project: `./gradlew runClient`.

## Use

- **Right Alt** opens and closes the menu (rebindable under Options > Controls).
- Left-click a module to toggle it. Right-click a module with settings to open its settings.
- Settings are saved to `config/flex-client.json`.

## Adding a module

Subclass `Module` and add it to `Modules.ALL`; it appears in the menu automatically.
Saved settings and a settings page are specific to Highlighter, so extend `Config`
and `ClickGuiScreen.drawSettings` if a new module needs its own.

## License

CC0.


## NPC Assist

NPC Assist is disabled by default. When enabled, it only runs while an integrated single-player server is active. It checks the entity under the crosshair, requires a player entity within 4.5 blocks and a sword in the main hand, and invokes Minecraft's normal client attack input when attack strength is between 90% and 100%. It does not construct or send custom attack packets. The module does nothing in multiplayer.


## Aim Assist

Aim Assist is disabled by default. When enabled, it only runs while an integrated single-player server is active. It targets the closest-to-crosshair living player entity inside the configured range (default 3.5 blocks) and within a configurable total view cone (default 120 degrees, adjustable from 10 to 360 degrees). Its settings include **Legit**, **Smooth**, and **Instant** modes, an aim-speed slider, an aim-range slider, an adjustable **Aim FOV** slider (10°–360°, default 120°), and **Silent Aim**. Smooth is the default and preserves the original reaction delay and eased acceleration/deceleration. Legit uses a longer reaction delay and slower movement; Instant snaps directly to the target. Aim speed affects Legit and Smooth; Instant intentionally ignores it. Silent Aim leaves the first-person camera unchanged while rotating the player model's head/body toward the target; this is a visual/model-only mode and does not redirect Minecraft's crosshair hit result. It does nothing in multiplayer or while a GUI is open.


## NPC Assist settings

Right-click the NPC Assist module row to open its settings; left-click always toggles the module. Attack range is adjustable from 1.0 to 6.0 blocks, and the minimum vanilla attack-strength charge can be adjusted from 90% to 100%. The range is an additional distance limit and does not extend Minecraft's own entity interaction reach. The module does not implement a separate attack timer or alter item attack-speed attributes: Minecraft's native attack-strength cooldown is used directly, so cooldown timing follows the held item's vanilla attack speed automatically. Settings are persisted in `config/flex-client.json`.


## Hitbox

Hitbox is disabled by default. When enabled, it scales the bounding boxes of other player entities in an integrated single-player world only. The size multiplier ranges from 1.00x (vanilla) to 3.00x and is saved in `config/flex-client.json`. It does not change the local player's hitbox and is inactive in multiplayer.


### Glass UI and entity targeting

The click GUI uses a wider frosted-glass visual treatment with translucent layered panels, soft edges, a clearer module list, and more spacious settings pages. Combat settings include a shared entity-category selector: Players (enabled by default), Hostile Mobs, Passive Mobs, Ambient Mobs, Aquatic Mobs, and Other Living Entities. Aim Assist, Hitbox, and NPC Assist each save their own target selection. Combat modules remain restricted to an active integrated single-player world.
