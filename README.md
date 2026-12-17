# Compact Machines

[![](https://img.shields.io/badge/Minecraft-1.7.10-62a34a)](https://minecraft.wiki/w/Java_Edition_1.7.10)
[![](https://img.shields.io/badge/Forge-10.13.4.1614-1e2b4f)](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.7.10.html)
[![](https://img.shields.io/badge/License-GPL--3.0-2ea44f)](COPYING)

Adds one simple game mechanic: small rooms inside of blocks. It gives you the ability to build your contraptions
inside a single block. Craft tunnels and place them on the room walls to connect each side to the outside world.

Originally written by thraaawn; this fork keeps it building and running on the GTNH Gradle ecosystem for Minecraft
1.7.10, with the optional mod integrations kept up to date against their GTNH continuations.

## What it adds

| Kind          | Content                                                                                                                   |
|---------------|---------------------------------------------------------------------------------------------------------------------------|
| Machines      | Compact Machine in six sizes (wood 3×3×3, iron 5×5×5, gold 7×7×7, obsidian 9×9×9, diamond 11×11×11, nether star 13×13×13) |
| Tunnels       | Craftable wall ports for items, fluids, RF, EU, gas, mana, bundled redstone, air, essentia and ComputerCraft wired networks |
| Tools         | Personal Shrinking Device (enter/leave a room)                                                                               |
| Crafting only | World Resizing Cube, Atom Shrinking Module, Atom Enlarging Module                                                         |

Tunnels proxy directly to the matching outside machine face. Applied Energistics channels, Project Red bundled
redstone, Mekanism gas, Botania mana, PneumaticCraft air and Thaumcraft essentia are supported through the matching
optional integrations. ComputerCraft wired networks also pass through tunnels when ComputerCraft is installed and
its wired-network bridge API is available. There are no per-side storage buffers to configure.

## Your first room

1. Craft yourself a Compact Machine and enter it with a Personal Shrinking Device.
2. Craft a Tunnel and right-click a room wall to place it. Each placed tunnel consumes one item.
3. Connect the matching outside machine face to your pipes, cables or machines.
4. Right-click the tunnel to toggle redstone input/output mode when needed.
5. Sneak-right-click or sneak-left-click a tunnel barehanded to remove it and recover the item.
6. Right-click the machine with the PSD again to leave the room.

Owners and operators can rename a machine from the Machine Name field in its GUI.

Don't lose your Personal Shrinking Device while you are inside a machine, or you might get trapped. Right-clicking it outside a machine opens the in-game guide.

## Room ownership and commands

The first player to enter a room becomes its owner. Owners can lock the room and manage an allowlist;
unlocked rooms remain open to everyone. Operators can inspect and administer all rooms.

```text
/compactmachines list
/compactmachines info <room-id>
/compactmachines view <room-id>
/compactmachines tp <room-id>
/compactmachines lock <room-id> <on|off>
/compactmachines allowlist <room-id> <add|remove> <player>
```

## API

The public API lives in `org.dave.CompactMachines.api` and is published as a separate `-api.jar`:

- `CompactMachinesAPI` - room existence/size/position/spawn queries, ownership and access checks.
- `IRemoteBlockProvider` - implemented by machine tiles to expose the connected tunnel position and dimension.

Set `apiPackage = api` in `gradle.properties`; `./gradlew apiJar` builds the API artifact.

## Requirements

| Dependency      | Version      |
|-----------------|--------------|
| Minecraft       | 1.7.10       |
| Minecraft Forge | 10.13.4.1614 |

All integrations are optional and are compiled against, not bundled:

| Integration                                                                                | Covers                                             |
|--------------------------------------------------------------------------------------------|----------------------------------------------------|
| [Applied Energistics 2](https://github.com/GTNewHorizons/Applied-Energistics-2-Unofficial) | ME network channels                                |
| [OpenComputers](https://github.com/GTNewHorizons/OpenComputers)                            | OC cables and component access                     |
| [ComputerCraft-Legacy](https://github.com/MrFuzzihead/Computercraft-Legacy)                | wired network, modem and remote peripheral passthrough |
| [Project Red](https://github.com/GTNewHorizons/ProjectRed)                                 | bundled redstone passthrough                       |
| [Botania](https://github.com/GTNewHorizons/Botania), Thaumcraft                            | mana and essentia passthrough                      |
| [Mekanism](https://github.com/GTNewHorizons/Mekanism), PneumaticCraft, CoFH Core           | gas, RF and air passthrough; IC2 provides EU      |
| [LookingGlass](https://www.curseforge.com/minecraft/mc-mods/lookingglass)                  | live room preview in the Personal Shrinking Device |
| [Waila](https://github.com/GTNewHorizons/waila), [NotEnoughItems](https://github.com/GTNewHorizons/NotEnoughItems) | tooltip support and in-game info pages (U)         |

CoFH Core is optional. Without it, RF passthrough is unavailable; item, fluid, gas, mana, essentia, AE2,
OpenComputers, ComputerCraft, Project Red, PneumaticCraft, Thaumcraft and IC2 EU support still work.

## Building

Everything is handled by the `com.gtnewhorizons.gtnhconvention` plugin:

```sh
./gradlew build              # compile, tests, coverage floor and format check
./gradlew spotlessApply      # apply the GTNH formatting rules
./gradlew runClient          # dev client
./gradlew runServer          # dev server
./gradlew updateBuildScript  # pull the latest GTNH build script
./gradlew updateDependencies # bump GTNH maven dependencies
```

## Testing

The headless suite lives in `src/test/java` and runs on a Java 8 toolchain with JUnit 4 and Mockito. JaCoCo writes
its report to `build/reports/jacoco/test/html/index.html`, and `check` fails if line or branch coverage drops below
the baseline recorded in `addon.gradle.kts`.

```sh
./gradlew test               # headless unit tests
./gradlew jacocoTestReport   # HTML + XML coverage report
./gradlew check              # tests, coverage verification and format checks
```

See [docs/MANUAL_TESTING.md](docs/MANUAL_TESTING.md) for the current in-game checks that automation cannot cover.

The in-game harness is a separate, non-shipped `@Mod` in `src/gameTest/java`. It is only put on the classpath by the
game-test tasks (or by passing `-PgameTest` to a normal run task), so it never reaches the published jar:

```sh
mkdir -p run/server && echo "eula=true" > run/server/eula.txt
./gradlew gameTestServer     # dedicated server assertions, exits with the result
./gradlew gameTestClient     # physical client assertions (needs a display: xvfb-run on CI)
```

Both tasks print `CM_GAMETEST_OK` on success and `CM_GAMETEST_FAILED` on failure, and the Gradle task additionally
verifies the marker in `run/<side>/logs/fml-<side>-latest.log` because Forge can exit with status 0 after a startup
crash.

### Configuration

`config/CompactMachines.cfg`, generated on first launch. Every integration has an `enableIntegration*` flag, and
the notable options are `dimensionId` for the room dimension, `maxDroppedStacks`, `chunkLoadingMode`, `cubeDistance`,
the legacy `capacity*`/`cooldown*` values, `keepPlayersInsideOfRooms`,
`allowEnterWithoutPSD`, `allowRespawning`, `allowHostileSpawns`, `allowPeacefulSpawns`, `spawnRate`,
`allowPickupEmptyMachines`, `dimensionTypeId`, `doesWaterVaporize`, `adaptBiomes`/`defaultBiome` and the `psdDisplayColor`/
`psdResolution*` preview settings.

## License

The core mod is licensed under the GNU General Public License v3 — see [COPYING](COPYING). The
[Lesser GPL v3](COPYING.LESSER) text is included for the parts of the codebase that carry LGPL terms.

## Credit

Compact Machines was created by thraaawn. This fork is maintained by MrFuzzihead for the GTNH pack and was only
possible thanks to the following open source mods, which provided code or at least ideas:

- [EnderStorage](https://github.com/Chicken-Bones/EnderStorage) (inventory + fluid handling across dimensions)
- [CodeChickenCore/Lib](https://github.com/Chicken-Bones) (inventory, fluid utils, chunkloading)
- [MineFactory Reloaded](https://github.com/skyboy/MineFactoryReloaded) (drawing tanks + energy on GUIs)
- [Random Things](https://github.com/lumien231/Random-Things) (dimension handling)
- [Equivalent Exchange 3](https://github.com/pahimar/Equivalent-Exchange-3) + LetsModReboot (getting started)

Thanks also to everyone who contributed directly — translators and everyone who helped promote the mod.
