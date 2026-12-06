# Compact Machines

[![](https://img.shields.io/badge/Minecraft-1.7.10-62a34a)](https://minecraft.wiki/w/Java_Edition_1.7.10)
[![](https://img.shields.io/badge/Forge-10.13.4.1614-1e2b4f)](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.7.10.html)
[![](https://img.shields.io/badge/License-GPL--3.0-2ea44f)](COPYING)

Adds one simple game mechanic: small rooms inside of blocks. It gives you the ability to build your contraptions
inside a single block — each side of a Compact Machine has a small buffer for items, fluids and Redstone Flux,
allowing the room to interact with the outside.

Originally written by thraaawn; this fork keeps it building and running on the GTNH Gradle ecosystem for Minecraft
1.7.10, with the optional mod integrations kept up to date against their GTNH continuations.

## What it adds

| Kind          | Content                                                                                                                   |
|---------------|---------------------------------------------------------------------------------------------------------------------------|
| Machines      | Compact Machine in six sizes (wood 3×3×3, iron 5×5×5, gold 7×7×7, obsidian 9×9×9, diamond 11×11×11, nether star 13×13×13) |
| Tools         | Personal Shrinking Device (enter/leave a room), Quantum Entangler (link two machines to the same room)                    |
| Crafting only | World Resizing Interface, World Resizing Cube, Atom Shrinking Module, Atom Enlarging Module                               |

Wall interfaces share the room's buffers with the outside world. Applied Energistics channels, Project Red bundled
cables and OpenComputers cables are supported, so the room has the corresponding counterpart on its walls.

## Your first room

1. Craft yourself a Compact Machine.
2. Right click it with a Personal Shrinking Device.
3. Use the interfaces in the walls to access the buffers.
4. Right click again to leave the block.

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
- `IRemoteBlockProvider` - implemented by machine tiles to expose the connected interface position and dimension.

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
| [Project Red](https://github.com/GTNewHorizons/ProjectRed)                                 | bundled redstone                                   |
| [Botania](https://github.com/GTNewHorizons/Botania), Thaumcraft                            | mana and essentia buffers                          |
| [Mekanism](https://github.com/GTNewHorizons/Mekanism), PneumaticCraft, CoFH Core           | gas, RF and EU buffers                             |
| [LookingGlass](https://www.curseforge.com/minecraft/mc-mods/lookingglass)                  | live room preview in the Personal Shrinking Device |
| [Waila](https://github.com/GTNewHorizons/waila), [NotEnoughItems](https://github.com/GTNewHorizons/NotEnoughItems) | tooltip support and in-game info pages (U)         |

CoFH Core is optional. Without it, the RF buffer and energy hopping are unavailable; item, fluid, gas, mana,
essentia, AE2, OpenComputers, Project Red, PneumaticCraft and IC2 EU support still work.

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
the per-buffer `capacity*`/`cooldown*` values, `allowEntanglement`, `keepPlayersInsideOfRooms`,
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
