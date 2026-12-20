# Hollow Frost

[简体中文](README.md) · English

**Minecraft Java 1.21.1 · NeoForge 21.1.268 · Java 21 · Hollow Frost 2.11.4**

Hollow Frost is an unofficial Minecraft world generation mod inspired by *Girls’ Last Tour* by Tsukumizu. You wake up in a half-collapsed shelter with a two-seat half-track parked outside. Follow fragments of road through the snow, search abandoned districts for supplies, and find a working lift to the next level.

## World and gameplay

- **Three levels of the Overworld.** Streets start at Y=64, 304 and 544 by default. Industrial pipes run through the lower level, housing and transit hubs fill the middle level, and pale towers rise above the upper deck. The Overworld build range is Y=−64 to 2031.
- **17 equally likely city layouts.** Cities grow along rivers, around rings or across several centers. Memorial cities have ordered ranks of tall concrete monuments. Each other city has a grand library you can enter. Roads stretch hundreds of blocks beyond the outskirts before breaking up in the snow.
- **Routes above and below ground.** Explore street level, three elevated road networks, stations and underground districts. Sinkholes expose underground halls. Bring blocks to cross broken bridges and stairs. Between cities, look for abandoned villages, lattice towers and wrecks.
- **Travel between levels.** Support towers contain winding stairs and Create elevators. About 10% of lifts supply their own power, 10% need an external FE connection and the rest are wrecked. Inside a working lift, scroll to select a floor and right-click the controls to confirm.
- **Lighting.** The headlight follows the half-track. Both vehicle and stationary beams fade gradually toward their edges. Placeable searchlights have adjustable aim, a range of up to 32 blocks and a redstone shutoff.

## Installation and required mods

1. Install Minecraft Java 1.21.1, NeoForge 21.1.268 and Java 21.
2. Put `hollow-frost-neoforge-1.21.1-2.11.4.jar` and the nine JARs below in your instance’s `mods/` directory. Use matching versions on the client and server.
3. Create a new world using the Default preset. Hollow Frost sets the Overworld height and conflicts with Beyond Y. Back up existing saves before upgrading. Existing chunks and older Sable vehicles retain their original form. Existing `hollowfrost:half_track` vehicles use the updated steps and collision geometry automatically.

| Required mod | Version | File |
| --- | --- | --- |
| Copycats+ | 3.0.11+mc.1.21.1-neoforge | `copycats-3.0.11+mc.1.21.1-neoforge.jar` |
| Create | 6.0.10 | `create-1.21.1-6.0.10.jar` |
| Create Aeronautics | 1.3.3 | `create-aeronautics-bundled-1.21.1-1.3.3.jar` |
| Create: Connected | 1.3.4-mc1.21.1 | `create_connected-1.3.4-mc1.21.1.jar` |
| Create Crafts & Additions | 1.6.0 | `createaddition-1.6.0.jar` |
| Drive-By-Wire | 0.3.0 | `drivebywire-0.3.0.jar` |
| FramedBlocks | 10.6.3 | `FramedBlocks-10.6.3.jar` |
| Sable | 2.0.6 | `sable-neoforge-1.21.1-2.0.6.jar` |
| Tracks | 1.0.1 | `tracks-neoforge-1.21.1-1.0.1.jar` |

Create includes Flywheel, Ponder and Registrate. Aeronautics includes Simulated and Offroad. Use the listed versions and let each mod load its bundled libraries.

## Driving and storage

Look outside the shelter’s south door near X=−5, Z=10. Each new Overworld gets one half-track. In an older save, an operator can place one in an open area with `/summon hollowfrost:half_track ~ ~ ~`.

| Control | Action |
| --- | --- |
| Walk forward from the tail | Climb the three steps without jumping on level ground, with or without Lithium 0.15.4. |
| Right-click the front seat or front half | Take the driver’s seat. If occupied, take the free rear seat. |
| Right-click the rear seat or boarding steps | Ride as a passenger even when alone. The front seat remains available to a driver. |
| W / S | Drive forward or reverse. Release to slow down. Forward speed on level ground is about 6.73 blocks per second, 1.2× vanilla sprint speed. |
| Move the mouse left or right | Turn toward the driver’s horizontal view, even when stationary. Looking up or down and looking around from the rear seat do not steer. |
| Shift | Dismount. |
| Right-click the wooden trunk or sneak and right-click the body | Open the 27-slot trunk. Cargo is saved with the vehicle. |
| Right-click the round headlight at the front | Toggle the searchlight. |

The shelter supply chest contains a paired Create Linked Controller. Hold it and right-click the air to take control. Use W, S, A and D to drive, press Space to brake, and right-click again to stop controlling. From the driver’s seat, release the controller keys and move the mouse horizontally to steer again. The vehicle must be loaded, in the same dimension and within wireless range.

## Optional extras

### Cold Sweat temperature support

For temperature-based survival, place both `ColdSweat-2.4.5.jar` and the separate compatibility mod `hf-coldsweat-neoforge-1.21.1-1.0.0.jar` in `mods/` and restart the game. In multiplayer, install both on the server and clients. Cold Sweat provides the temperature system. The add-on registers day and night base temperatures for five Hollow Frost biomes through Cold Sweat’s data registry.

| Biome | Midnight | Noon |
| --- | ---: | ---: |
| Rocky Highland | −24 °C | −11 °C |
| Frozen Waste | −13 °C | −1 °C |
| Ruined District | −9 °C | 3 °C |
| Thaw Channel | 2 °C | 11 °C |
| Ash Barrens | 6 °C | 28 °C |

Weather, heat sources and nearby biomes affect the actual temperature. Removing the compatibility mod restores Cold Sweat’s default biome calculations.

### Frostline 32×32 resource pack

Place `Hollow-Frost-Frostline-32x-1.0.0.zip` in the client’s `resourcepacks/` directory. Keep the ZIP intact. Under **Options → Resource Packs**, enable Frostline and move it above **Mod Resources**. It adds seams, weathering and color variations to concrete, glass, snow, copper and Create industrial iron. The same blocks in other worlds also use these textures while the pack is active.

## Finding landmarks

With command permissions, type `/locate structure hollowfrost:` and press Tab to see all available locations. Results refer to positions selected during world generation.

```mcfunction
/locate structure hollowfrost:shelter
/locate structure hollowfrost:grand_library
/locate structure hollowfrost:memorial_rows
/locate structure hollowfrost:self_powered_lift
```

## Building from source

Point `JAVA_HOME` at JDK 21. Place the nine required JARs in `run/mods/` at the repository root or set `HF_MODS_DIR` to an existing mods directory. Keep the filenames listed above. The build checks the [SHA-256 manifest](gradle/dependencies.sha256). The Gradle Wrapper needs internet access on the first run.

| Environment | Run at the repository root |
| --- | --- |
| Windows PowerShell | `.\gradlew.bat clean build` |
| Linux / macOS | `sh gradlew clean build` |

ModDevGradle resolves the development dependencies by default. To reuse a local NeoForge installation, set `HF_MC_HOME` to the directory containing `versions/` and `libraries/`. The default profile is `1.21.1-NeoForge`. To use a different one, pass `-Pprofile=YourProfile`.

The build produces `build/libs/hollow-frost-neoforge-1.21.1-2.11.4.jar`. The temperature add-on and Frostline resource pack are separate releases.

## Credits and copyright

**Tsukumizu (つくみず)** created *Girls’ Last Tour* (少女終末旅行). **WHITE FOX** produced the anime adaptation. Copyright in the original work, characters, artwork and animation belongs to the original creator and respective rights holders.

Hollow Frost is an unofficial, free, non-profit fan project. Commercial use of this fan work by any person or distribution channel is prohibited.

Hollow Frost’s original code is available under the [MIT License](LICENSE). Minecraft, NeoForge and the required mods retain their respective copyrights and licenses.
