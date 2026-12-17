# CompactMachines-Legacy — Codebase Audit & 1.12 Parity Review

> **Scope:** static review of the 1.7.10 Forge fork in this repository, with comparison against the
> upstream `1.12.x` branch (Compact Machines 3) and, where useful, the modern `26.x/port` branch.
>
> **Revision reviewed:** `f42d1c15` (`main` before this branch).
>
> **This document is analysis only.** No gameplay code was changed. The only artifact added is this
> file, on branch `refactor/codebase-audit`.
>
> **Local verification:** `./gradlew compileJava --offline` and `./gradlew test --offline` both pass on
> the review machine. Runtime behaviour below is inferred from code unless explicitly marked "verified
> at runtime". Line numbers are for the reviewed revision; use the symbol names if lines drift.
>
> **Batch 1 status (branch `refactor/remove-reflection`):** the storage constructor reflection has been
> replaced with a `StorageFactory` registry, and the Thaumcraft jar icon now uses the public
> `BlockJar.iconLiquid` field. No mixin accessor was needed. The findings below describe the original
> revision unless marked as resolved.
>
> **Current player documentation:** the README, PSD guide, NEI pages and item tooltips describe the passthrough-tunnel
> design. The audit sections below are historical notes from earlier architecture slices; use the in-game guide as the
> current player-facing reference.
>
> **Critical batch status (branch `fix/critical-batch-1`):** C1-C7 are addressed: idempotent
> server/client dimension registration with full-int ids (EndlessIDs compatible), side-safe chunk-unload
> cleanup, fixed ticket reload/break-order release, guarded room-`-1`/side storage access, validated and
> server-threaded hopping messages, corrected Waila registration, and safe initialised-machine tank
> reads. Added `DimensionRegistrationTest`, `ServerThreadExecutorTest`, and storage-location tests.
>
> **P0 batch status (branch `fix/p0-batch-2`):** H1/H2/H3/H4/H12/H13/H9 are addressed: fluid extraction
> is transactional and refunds on inventory failure, item merging respects NBT and partial target capacity,
> gas transfer honors simulate flags, BR dirtying is change-driven and server-only, shared-storage saves are
> written atomically before dirty state is cleared, fluid hopping drains the accepted amount, and config
> validation normalizes dimension/cubeDistance/capacity/RGB values. Added item-storage merge/NBT tests.
>
> **P1 batch 1 status (branch `refactor/p1-batch-1`):** typed `StorageKey` lookups, per-tile handler caching,
> hopping-only storage lookups, null-neighbour skipping, identity-based chunk-ticket handling with free-slot
> allocation, transactional room creation/removal with a data version, and per-crafter progress-value diffing
> are implemented. Remaining P1 work: tile facade/delegate split, shared GUI tank/tooltip extraction, and a
> deeper client/server event split.
>
> **P1 batch 1 continuation (branch `refactor/p1-batch-1`):** shared GUI tank/tooltip rendering now lives in
> `AbstractGuiCM`, client-only tooltip/config/disconnect events moved to `CMClientEventHandler`, and the
> player-rotation packet uses a common dispatcher so the common message class no longer references client
> classes. The repetitive inventory/fluid/gas/energy forwarding has been extracted into
> `MachineStorageFacade` and `InterfaceStorageFacade`, and the optional-mod methods now live in
> `MachineIntegrationDelegate` and `InterfaceIntegrationDelegate`. The tile classes are thin facades for
> lifecycle, room identity, and Forge's optional-interface contract. All P1 items are complete.
>
> **P1 validation batch:** added chunk-ticket data/tool/callback tests, shared-storage save/load/removal tests,
> real container diff tests, storage-facade tests, integration-delegate default/enabled tests, dimension-server
> and packet-validation tests, a Waila callback-path test, and an in-game machine break/removal assertion.
> JaCoCo is now 23.6% line / 18.6% branch; the in-game server harness covers 91 checks and the client harness 19.
>
> **P2 NEI documentation status (branch `refactor/p2-nei-info`):** the IGW integration, notifier and wiki assets
> are removed. In-game documentation now uses NEI's built-in information handler through its `addItemInfo` IMC
> message; the page definitions live in `NEIInfoPages` and are covered by unit tests. The IGW references below
> describe the pre-removal revision and are retained as audit history.
>
> **P2 API/access/commands status (branch `feat/api-access-ids`):** `apiPackage = api` now publishes
> `CompactMachinesAPI` and `IRemoteBlockProvider` in a separate API jar. Rooms have an owner, lock and allowlist
> persisted in `MachineSaveData`; entry, breaking and teleporting enforce access. `/compactmachines
> list|info|tp|lock|allowlist|give` exposes the room ids and access controls, and the machine GUI links to an
> in-game access screen. Room ids still map to the existing linear room layout; an arbitrary spatial-grid allocator
> remains future work.
>
> **P2 room/config polish status (branch `feat/room-config-polish`):** machine items now have per-size names,
> hostile/peaceful spawn toggles are configurable, beds used inside rooms are tracked, unused-machine pickup NBT is
> controlled by `allowPickupEmptyMachines`, and `dimensionTypeId` is separated from the dimension id. The existing
> three-mode `chunkLoadingMode` remains the force/smart/never control; wall decorative polish is still open.
>
> **Medium hardening status (branch `fix/medium-hardening`):** optional storage values are clamped, Thaumcraft
> suction/hopping and AE interface-node cleanup are corrected, entangler links validate rooms and merge item NBT,
> teleport exits guard invalid dimensions, GUI tooltips tolerate missing optional data, commands validate senders,
> containers enforce interaction distance, and machine metadata is clamped. The remaining teleport NBT namespacing
> and wall decorative polish are still open.
>
> **P2 polish status (branch `feat/p2-polish`):** sleeping in a room with respawning disabled now gives a clear
> message and is rejected, and decorative/creative wall and interface variants now match the inner blocks' light
> opacity. The remaining P2 work is the PSD guide screen, full spatial-grid allocation/migration, spawnRate/sleep
> hints beyond the basic rejection, water vaporisation compat, and the larger wall/tunnel polish.
>
> **PSD guide status (branch `feat/psd-guide`):** right-clicking the Personal Shrinking Device outside the machine
> dimension opens a paged in-game guide built from the same documentation as the NEI pages. Spatial-grid allocation
> and the larger P2 items remain.
>
> **Water-vapor status (branch `feat/water-vapor`):** `doesWaterVaporize` is now a config option and sets the
> machine provider's hell-world flag, making water buckets vaporize when enabled. Spatial-grid allocation,
> spawnRate and the larger wall/tunnel polish remain.
>
> **Spawn-rate status (branch `feat/spawn-rate`):** `spawnRate` is now configurable and rooms make periodic natural
> spawn attempts using the biome spawn lists when hostile/peaceful spawning is enabled. Spatial-grid allocation and
> the larger wall/tunnel polish remain.
>
> **Spatial-grid status (branch `feat/spatial-grid`):** room positions are now stored independently of room ids,
> reusable grid slots replace the hard-wired `coord * cubeDistance` layout, legacy rooms migrate from the old
> positions, and room positions/sizes are synced to clients. The remaining P2 item is the larger wall/tunnel polish.
>
> **Command-view status (branch `feat/command-view`):** `/compactmachines view <id>` opens the machine access
> screen for players with access or operators. The remaining P2 item is the larger wall/tunnel polish.
>
> **P2 wall polish status:** the core wall remains protected, decorative wall/interface variants are breakable, the
> creative variants remain protected, and decorative variants use the room light opacity. This closes the P2 wall
> item; repositionable tunnels and the larger wall-port system remain P3 work.
>
> **P3 tunnel slice status (branch `feat/tunnels`):** added a tunnel block/tile that subclasses the existing
> interface tile, a tunnel item that creates wall-only tunnels, removal, shared room-side storage, textures,
> recipes and tooltips. Tunnel placement is physical-face based; interfaces cannot be converted. A separate
> universal tunnel now bridges input and output redstone signals through one mapped face. Rotation/repositioning
> across faces and the larger wall-port system remain.
>
> **Deferred — field projector/miniaturisation:** this is a non-functional nice-to-have. Compact Machines already
> provides the core compact-room gameplay; miniaturisation would add a second way to create/restore rooms rather
> than enabling a capability the mod lacks. Deferred until there is a concrete gameplay need. JSON multiblock
> recipes, multiblock crafting, field size/catalyst configuration and the projector hologram/particle work are
> deferred with it.
>
> **P3 live-preview slice status:** the lightweight machine preview is complete: top-down room map with
> auto-refresh, height shading, mouse-wheel Y-layer browsing, tile tooltips, tile-entity/entity markers, and an
> optional isometric block view with top/side faces and X-Ray. The remaining preview work is the separate
> CM3-style clone-world renderer with actual block models, tile entities and entities; that is a large renderer
> port, not another incremental map slice.
>
> **IC2 EU status:** EU buffers are exposed as `EUSharedStorage` behind an IC2-independent access interface.
> Machines/interfaces implement IC2 sink/source roles and register/unregister with the IC2 energy net; the same
> per-face hopping modes control EU direction. Capacity/cooldown are configurable.
>
> **P3 NEI/Waila status:** NEI information pages now cover tunnels/redstone tunnels, and the Waila provider is
> registered for machines and the common interface hierarchy with room/side/mode/owner/lock data. Provider
> registration is hierarchy-deduplicated, and optional harness checks skip NEI/Waila when those mods are absent.
>
> **Optional CoFH status (branch `feat/optional-cofh`):** CoFH is now compile-time only and optional at runtime.
> RF storage lives behind `FluxStorageAccess`, the flux factory registers only when CoFH is loaded, and the machine/
> interface tiles use `@Optional.Interface`. The no-CoFH server and client harnesses pass.

---

## 0. Executive summary

The mod is compact in source size (≈10.7k lines of Java) but has a large *logical* surface: six machine
sizes, a generated dimension, six-sided shared buffers, seven optional mod integrations, two GUIs,
chunk loading, teleportation and a custom world provider. Most of the machinery is concentrated in two
god classes (`TileEntityMachine` = 1080 lines, `TileEntityInterface` = 768 lines) and one global storage
registry (`SharedStorageHandler` = 273 lines).

**The build is healthy; the architecture and several edge paths are not.** The highest-risk items are:

| # | Risk | Why it matters |
|---|---|---|
| 1 | **Client/server dimension registration is not idempotent** | A fresh client (or first integrated-server launch) can call `DimensionManager.registerDimension` twice and crash. |
| 2 | **`@SideOnly(Side.SERVER)` on `TileEntityMachine.onChunkUnload`** | Forge strips the method on clients; an integrated server then never runs chunk-ticket/AE/OC/PC cleanup. |
| 3 | **Chunk-ticket reload callback never sets `foundMatch`** | "Always" chunk loading silently releases every ticket after restart. |
| 4 | **Machine break checks "other machines" before unregistering the broken one** | The chunk ticket is almost never released when a machine is broken. |
| 5 | **Uninitialised machines use room coordinate `-1` as a shared storage key** | GUI/integration access creates global `-1` storages; PneumaticCraft handlers bind to them during `validate`, before the room exists. |
| 6 | **`MessageHoppingModeChange` has no sender/room validation and runs off-thread** | A client can mutate arbitrary rooms, create unbounded storage keys, and race the save thread. |
| 7 | **Every tick, both tile entities request *all* integration storages for all six sides** | Massive allocation/lookup churn; BR/PC then mark storages dirty every tick. |
| 8 | **Container GUI sync sends dozens of progress-bar packets per tick** | ~43 packets/tick/player for the machine GUI, regardless of change. |
| 9 | **Waila IMC class path is wrong** | Waila integration never loads (`handler.waila.BlockHandler` does not exist). |
| 10 | **Fluid container extraction drains before checking inventory space** | A full inventory voids the extracted fluid. |
| 11 | **Item hopping merges stacks with different NBT and stalls on small target stack limits** | Data loss/corruption for enchanted/tool items; throughput bug for machines with slot limits. |
| 12 | **Thaumcraft GUI accesses a private field by reflection** | Fragile, optional-mod classloading risk, and the obvious place where a mixin/API should replace reflection. |

The biggest **refactor wins** are:

1. Replace the string-keyed, reflective `SharedStorageHandler` with a typed `StorageKey` + factory
   registry and per-room storage ownership.
2. Split `TileEntityMachine`/`TileEntityInterface` into a thin tile + a `MachineStorageFacade` +
   integration delegates.
3. Make integration modules real modules (no optional-mod imports in core classes).
4. Replace per-tick "send everything" GUI sync with a snapshot/diff protocol.
5. Centralise dimension lifecycle and player-room state into services.

**1.12 feature gap (short version):** 1.12/CM3 is effectively a different generation of the mod. The
largest missing features are the **tunnel system**, **field-projector miniaturisation and JSON
multiblock recipes**, **schemas/room templates**, **owner/whitelist/lock access control**, **PSD
in-game guide**, **live machine preview**, **machine IDs/spatial grid**, a **command suite**, and
**spawn/bed/config polish**. A full backport is a multi-release project; a curated subset is realistic
(see §8).

---

## 1. Architecture map

### 1.1 Packages and responsibilities

| Package | Responsibility | Notes |
|---|---|---|
| `CompactMachines` | Mod bootstrap, event registration, dimension bootstrapping | Too much lifecycle logic in one class. |
| `block` | Machine, interface, walls, decorative/creative variants, resizing cube | `BlockMachine` contains activation/teleport/entangler logic. |
| `tileentity` | `TileEntityCM`, `TileEntityMachine`, `TileEntityInterface` | God classes; all integration interfaces implemented directly. |
| `handler` | Config, events, GUI handler, villager, Waila, shared storage registry | `SharedStorageHandler` is the global mutable storage service. |
| `integration` | Shared buffers + AE/OC/PR/Botania/Thaumcraft/Mekanism/PneumaticCraft | Good separation of storage classes, but core tiles know all of them. |
| `inventory` | Containers + sync | Progress-bar sync is the main network cost. |
| `machines` | Room save data, entanglement registry, cube/teleport/chunk tools | `CubeTools` mixes geometry, world mutation and item drops. |
| `machines.world` | Custom dimension, chunk provider, teleporter, chunk-load callback | Global server state; lifecycle bugs. |
| `network` | Three messages | Missing validation/thread hops. |
| `client` | GUIs, PSD renderer, LookingGlass renderer, config GUI | Duplicated tank/tooltip rendering; reflection. |
| `item` | PSD, atom tools, interface item, entangler, machine item block | `ItemBlockMachine` metadata is unvalidated. |
| `reference` | IDs, names, textures | Several dead/incorrect constants. |
| `utility` | NBT/item/fluid/player/world helpers | Some helpers are dead or only kept alive by tests. |
| `igw`, `thirdparty` | Vendored optional support | IGW notifier is a security/maintenance liability. |

### 1.2 Runtime data flow

1. **Placement.** `BlockMachine.onBlockPlacedBy` stores optional NBT `coords`; otherwise `coords = -1`.
   A `TileEntityMachine` is created during `World.setBlock`, *before* `onBlockPlacedBy`.
2. **Room allocation.** First machine use calls `MachineSaveData.createOrGetChunk`:
   `coords = nextCoord++`, generate walls/interfaces in the machine dimension, record `roomSizes`,
   force-load the chunk.
3. **Buffers.** Each room face has one shared storage per type, keyed by `"coord|side|type"` in a
   global map. The machine block and the interface block on the same face share the same storage.
4. **Hopping.** Both tiles tick: the machine offers the buffer to the outside neighbour; the interface
   offers it to the inside neighbour. One `hoppingMode` and one shared "auto to inside" bit decide
   direction.
5. **Entry/exit.** PSD/entangler calls `TeleportTools`; the player's persistent NBT stores the old
   position and a `coordHistory` list.
6. **Chunk loading.** Tickets are stored through `ForgeChunkManager`; a reload callback reconstructs
   forced chunks.
7. **Persistence.** Room sizes/spawnpoints are `WorldSavedData`; buffers are written by
   `SharedStorageHandler` into `save/CompactMachines/data{1,2}.dat` with a lock file.
8. **Dimension lifecycle.** The custom dimension is registered in `preInit`/`postInit`/`preServerStart`
   / `MessageConfiguration` depending on side and config.

### 1.3 Integration model

`TileEntityMachine` and `TileEntityInterface` implement all optional interfaces directly and use
`@Optional.Interface`/`@Optional.Method`. Storage classes are registered only if the corresponding mod
is loaded. This works in the common case but has two structural costs:

- Core tile classes reference optional-mod classes/methods, so classloading and verification depend on
  the optional mods being present.
- Optional integrations cannot be tested or replaced without touching the tile classes.

---

## 2. Correctness findings

Severity: **Critical** = crash/data loss/security in common paths; **High** = functional break or
significant leak; **Medium** = edge-case bug or maintainability risk; **Low** = cleanup/UX.

### 2.1 Critical

#### C1. Dimension registration is not idempotent and runs on both physical sides

**Where**
- `CompactMachines.java:67-83` (`preServerStart`, `postServerEnd`)
- `CompactMachines.java:104-113` (`preInit`)
- `CompactMachines.java:172-181` (`postInit`)
- `MessageConfiguration.java:44-45`
- `CMEventHandler.java:57-64`

**What**

The same dimension can be registered by up to three paths:

1. `preInit` on a dedicated server when `dimensionId != -1`.
2. `postInit` on **both physical sides** when `dimensionId == -1`; it picks
   `DimensionManager.getNextFreeDimId()` and registers immediately.
3. `preServerStart` on the physical client (integrated server) and
   `MessageConfiguration.onMessage` on a remote client.

`DimensionManager.registerDimension` throws when the id is already present
(`DimensionManager.java:110-124` in the Forge sources). Consequences:

- **Fresh integrated client:** `postInit` picks id 2 and registers it. Starting a world then fires
  `FMLServerAboutToStartEvent` with `event.getSide() == Side.CLIENT`; `preServerStart` registers id 2
  again → `IllegalArgumentException: One is already registered`. The config has already been saved,
  so the second launch works. This is a reproducible first-run crash.
- **Fresh remote client + fresh server:** both independently pick the next free id (normally 2). The
  client's `postInit` registration and the server's `MessageConfiguration` registration collide; the
  client crashes on connect. If the ids differ, the client's local id is leaked because
  `MessageConfiguration` registers the server id but nothing unregisters the local one.
- **Disconnect path:** `CMEventHandler.onClientDisconnect` calls `DimensionManager.unregisterDimension`
  unconditionally; `unregisterDimension` throws if the id is not registered
  (`DimensionManager.java:129-135`). A failed/partial registration turns disconnect into a crash.
  The subsequent `ConfigurationHandler.reload()` can also restore a local `dimensionId` of `-1`, which
  the next integrated-server start then tries to register.

**Fix direction**

Create one `DimensionRegistration` service with an idempotent `ensureRegistered()`:

- Generate a concrete dimension id **on the server side only** (`preServerStart` is late enough for
  both dedicated and integrated servers; `preInit` can stay for an already-configured dedicated
  server).
- On a remote client, only register what the server sends, and first check
  `DimensionManager.isDimensionRegistered(id)`.
- Guard unregister with `isDimensionRegistered`.
- Do not register dimensions in `postInit` at all.
- Persist a small `dimensionVersion`/`cubeDistance` marker with the save data so changing either value
  produces a clear warning instead of corrupting rooms (§4).

This also removes the "client picks its own dimension id" problem entirely.

#### C2. `@SideOnly(Side.SERVER)` strips chunk-unload cleanup on clients and integrated servers

**Where:** `TileEntityMachine.java:255-269`

```java
@Override
@SideOnly(Side.SERVER)
public void onChunkUnload() { ... }
```

**What**

Forge's `SideTransformer` removes methods annotated for the other side. On a physical client the method
does not exist in the loaded class, so an **integrated server** (which runs in the client JVM) also
uses the superclass `onChunkUnload` instead of the override. `Chunk.onChunkUnload` invokes
`tileEntity.onChunkUnload()` and does *not* call `invalidate()`; therefore the mod's cleanup
(`ChunkLoadingTools.disableMachine` in smart mode, `deinitialize()` for AE/OC/PneumaticCraft nodes)
never runs on integrated clients.

**Impact**

- Smart chunk loading leaves the room chunk forced after its machine tile unloads.
- AE grid nodes, OpenComputers nodes and PneumaticCraft air handlers stay registered against unloaded
  tiles, with potential stale-network behaviour and memory growth.

**Fix direction**

Remove `@SideOnly(Side.SERVER)`; the method already checks `worldObj.isRemote`. If a server-only
implementation is desired, move it to a separate, explicitly server-only event handler instead of
annotating a method that is part of a common tile lifecycle.

#### C3. `MachineWorldChunkloadCallback` always releases reloaded tickets

**Where:** `MachineWorldChunkloadCallback.java:33-55`

```java
boolean foundMatch = false;
for (...) {
    if (nbtCoords[i] == -1) continue;
    ForgeChunkManager.forceChunk(ticket, ...);
}
if (!foundMatch) {
    ForgeChunkManager.releaseTicket(ticket);
}
```

`foundMatch` is never set to `true`. Every ticket is force-loaded and immediately released, so
"always" (`chunkLoadingMode == 1`) chunk loading does not survive a restart. Additionally, mode `0`
("Never") returns without releasing existing tickets, so stale tickets can remain.

**Fix direction**

Set `foundMatch = true` when at least one valid coordinate is forced; release only if none. In mode 0,
release every ticket. Use a `Ticket` identity set and try/finally, and validate the coordinate array
against `ticket.getMaxChunkListDepth()`.

#### C4. Breaking a machine almost never releases its chunk ticket

**Where**
- `BlockMachine.java:176-188`
- `EntangleRegistry.java:32-38`
- `ChunkLoadingTools.java:25-85`

`Chunk.func_150807_a` calls `block.breakBlock(...)` **before** it removes the tile entity. At that point
the current `TileEntityMachine` is still in `EntangleRegistry`, so
`hasRemainingMachines(coords)` is true and `disableMachine` is skipped. The subsequent
`removeTileEntity` → `invalidate` → `deinitialize` removes the registry entry, but no ticket release
follows.

**Impact:** room chunks remain forced after a machine is broken. The same pattern can also NPE if
`machineHandler` is null during an unusual unload order.

**Fix direction:** unregister the machine before checking, or check `size() > 1` safely; then release
the ticket in a `finally`/after the tile is invalidated. Add a game test that breaks a machine and
asserts `isCoordChunkLoaded(coord) == false`.

#### C5. Room coordinate `-1` is a shared storage key; PneumaticCraft binds handlers before a room exists

**Where**
- `TileEntityMachine.java:135-183` (`getStorage*`), `242-253` (`validate`), `539-549` (`getTankInfo`),
  `543-549` (`getFluid`), `612-614` (`getGasContents`), `1015-1022` (`getAirHandler`)
- `TileEntityInterface.java:95-139` (`getStorage*`)
- `SharedStorageHandler.java:161-196` (`getStorage`)
- `ContainerMachine.java:148-222` / `ContainerInterface.java:60-130`

`TileEntityMachine.coords` starts at `-1`. `getStorage*` does not guard negative coordinates, so
`getStorage(-1, side, type)` creates real storages under the global key `-1|side|type`. This happens
from ordinary GUI opening (`ContainerMachine.detectAndSendChanges` calls `getTankInfo` and
`getGasContents` for every face), from bucket interactions and from external fluid/gas handlers whose
guards are incomplete. Every uninitialised machine shares the same `-1` buffers.

Worse, `TileEntityMachine.validate()` is called by `Chunk.func_150812_a` while the block is being
placed, **before** `Block.onBlockPlacedBy` can assign a coordinate. If PneumaticCraft is loaded,
`validate` creates a `PneumaticCraftSharedStorage` at `coords = -1` and stores its dummy `IAirHandler`
in `airHandlers[]`. `initialize()` later works with the correct room coordinate, but never replaces
those handlers. The machine's pneumatic side therefore remains attached to the `-1` storage until the
tile is reloaded.

**Fix direction**

- Treat `coords < 0` as "no storage": return `null` (and guard every caller) or return a per-tile
  no-op storage. Do not allocate anything in `getStorage*` until `coords >= 0`.
- Defer all PneumaticCraft validation/air-handler creation to `initialize()` after the coordinate is
  known, and invalidate old handlers when coordinates change.
- Guard `getTankInfo`, `getFluid`, `drain`, `getGasContents`, `getAirHandler`, `sidedNode`,
  `getBundledSignal` and `canConnectEnergy` consistently; the current guards are inconsistent.
- Add a `SharedStorageHandler.removeStorages(coord)` and a `removeRoom(coord)` migration path for
  abandoned `-1`/deleted rooms.

#### C6. `MessageHoppingModeChange` is unvalidated, unauthenticated and off-thread

**Where**
- `MessageHoppingModeChange.java:20-26`
- `SharedStorageHandler.java:140-146` (`setHoppingModeForAll`)
- `GuiInterface.java:96-104` (client sends it)

The server handler directly calls `setHoppingModeForAll(message.coord, message.side, message.hoppingMode)`
from the Netty thread, with no check of:

- the sending player or the room coordinate,
- whether the player can access that room/machine,
- `side` range or `hoppingMode` range,
- whether the coordinate exists.

A modified client can therefore:
- change item/fluid/gas/energy hopping for arbitrary rooms,
- create an unbounded number of storage entries by sending random coordinates (memory exhaustion),
- race `dirtyStorage`, `storageMap` and `SharedStorageHandler.save` from a non-server thread.

**Fix direction:** schedule the mutation on the server thread
(`EntityPlayerMP`/`MinecraftServer` scheduled task), validate `ctx.getServerHandler().playerEntity`,
resolve the room from `MachineSaveData`, verify access, clamp mode to `0..4`, and reject unknown rooms.
Do the same thread hop for `MessagePlayerRotation` on the client and for `MessageConfiguration`
registration.

#### C7. Waila integration points at a non-existent class

**Where:** `CompactMachines.java:163-168`

```java
FMLInterModComms.sendMessage(
    "Waila",
    "register",
    "org.dave.CompactMachines.handler.waila.BlockHandler.callbackRegister");
```

The actual class is `org.dave.CompactMachines.handler.WailaHandler`; there is no `handler.waila`
package. Waila never loads the provider, so all Waila tooltips are dead. `WailaHandler.getNBTData`
also returns `null`, which is not a valid server-data payload for Waila's provider contract.

**Fix direction:** fix the string to `org.dave.CompactMachines.handler.WailaHandler.callbackRegister`,
return an initialized `NBTTagCompound` from `getNBTData`, and add a unit test that resolves the class
and method by name. Also remove the hard-coded English `"Compact Machine"` comparison in
`WailaHandler` (localisation bug).

### 2.2 High

#### H1. Fluid container extraction voids fluid when the inventory is full

**Where:** `FluidUtils.java:45-75` (especially lines 62-69)

`emptyTankIntoContainer` drains the tank *before* it knows whether the filled container can be placed:

```java
tank.drain(dir, liquid.amount, true);
if (stack.stackSize == 1) { ... }
else if (player.inventory.addItemStackToInventory(filled)) { ... }
else { return false; }   // fluid already gone
```

Fix: build/insert the container first, or drain into a temporary buffer and roll back if insertion
fails. Also check `liquid.amount > 0` and `filled != null` before draining.

#### H2. Item hopping merges NBT-unequal stacks and stalls when the target limit is small

**Where:** `ItemSharedStorage.java:129-186` (merge at 169-183)

Two separate bugs in the merge branch:

1. `targetStack.isItemEqual(stack)` ignores NBT. Two items with the same id/damage but different NBT
   (enchanted books, Tinker's tools, configured machines) can be merged; the target's NBT wins and
   the source stack is reduced. Use `ItemStack.areItemStackTagsEqual`.
2. The merge only runs when `stack.stackSize <= max`. If the source is a 64-stack and the target
   inventory limit is 16, nothing moves even though 16 could fit. Compute
   `amount = min(stack.stackSize, max - targetStack.stackSize)` and merge whenever `amount > 0`.

Also guard `ItemSharedStorage.loadFromTag` (`size = tag.getByte("size")` can be `0`, producing a
zero-length array and an `AIOOBE` on `getStackInSlot(0)`), and clamp `size` to at least 1.

#### H3. Gas transfer simulates incorrectly

**Where**
- `GasSharedStorage.java:57-86`
- `TileEntityInterface.java:419-446`
- `TileEntityMachine.java:580-588`

The three-argument `receiveGas(..., boolean doTransfer)` ignores `doTransfer` and always mutates;
`drawGas(..., boolean doTransfer)` always draws. Pipes that use the simulation variants can duplicate
or void gas. Pass the flag through to `GasTank.receive`/`draw`, and make the two-argument methods
delegate to the three-argument ones (not the reverse).

#### H4. Bundled-redstone updates run on the client and dirty storages every tick

**Where**
- `TileEntityMachine.java:338-369` and `750-795`
- `TileEntityInterface.java:229-313`
- `BRSharedStorage.java`

`TileEntityMachine.updateEntity` calls `updateIncomingSignals()` before the `!worldObj.isRemote`
check. On a multiplayer client with ProjectRed, a signal change reaches:

```java
WorldServer machineWorld = MinecraftServer.getServer().worldServerForDimension(...);
```

`MinecraftServer.getServer()` is `null` on a dedicated client → NPE. Even when it does not crash, the
method calls `br.setDirty()` unconditionally for every direction every tick, and
`TileEntityInterface.updateIncomingSignals` does the same for its single side. This keeps the global
storage file hot and increments `changeCount` forever (eventual overflow).

Fix: guard with `!worldObj.isRemote` and the config flag, mark dirty only when a byte actually
changes, and null-check `MinecraftServer.getServer()`/the target world. Cache the previous arrays
instead of mutating the shared array in place (also avoids exposing partially updated state).

#### H5. Thaumcraft GUI reflection and optional-class loading (resolved without a mixin)

**Where:** `GuiMachine.java` / `GuiInterface.java` (original reflection), now
`integration/thaumcraft/client/ThaumcraftEssentiaIcon.java`

Both GUIs used `getField("iconLiquid")` on the Thaumcraft jar block. Thaumcraft 4.2.3.5 declares
`BlockJar.iconLiquid` as a **public** `IIcon`, so the reflection was unnecessary. Batch 1 replaces it
with a direct public-field read in a client-only helper. No mixin accessor is required for this
version. The remaining concern is optional-class loading: the helper still imports
`thaumcraft.api.ItemApi` / `thaumcraft.common.blocks.BlockJar`, but it is only loaded when the GUI
actually has an essentia amount to draw. The same GUI classes also import Mekanism gas classes
unconditionally, which remains a separate integration-boundary issue.

Also add null guards for `fluid`, `gasStack.getGas()`, `aspect`, and clamp/guard
`capacityFluid`/`capacityGas`/`capacityRF` before division (currently a
config/runtime change to zero can throw `ArithmeticException` while drawing).

#### H6. Container sync floods the network

**Where**
- `ContainerMachine.java:148-222`
- `ContainerInterface.java:60-130`

`detectAndSendChanges` runs every tick while a GUI is open. For the machine GUI it sends up to roughly
43 `sendProgressBarUpdate` calls per tick per player (6 directions × (2 fluid + 2 gas + 2 essentia + 1
energy), plus mana; absent gas/aspect entries reduce the count). `ContainerInterface` sends another
~10. None of these are change-detected; every value is retransmitted even when idle.

Fix: keep a `lastSent` snapshot (or a small `MachineDataSnapshot`) and emit only changed values.
Better: replace the progress-bar protocol with a versioned custom message/data-watcher at a capped
rate. This is a large, easy performance win and removes magic progress-bar ids (31-92).

`ContainerCM.canInteractWith` always returns `true`; `TileEntityMachine.isUseableByPlayer` returns
`false` but is not consulted. A modified client can keep a container open at any distance. Implement a
real distance/validity check (and use it for both containers).

`MessageConfiguration` does not sync every client-relevant capacity, so a client with a non-default
value can draw a gauge against the wrong scale. Send the full relevant config snapshot and a version.

#### H7. Chunk ticket allocation can force chunks it never records

**Where:** `ChunkLoadingTools.java:126-214` (especially 178-210)

`forceChunkLoad` selects a ticket using `usedChunks < maxDepth`, then searches `nbtCoords` for a `-1`
slot. If no slot is free, it still increments `usedChunks` and calls `forceChunk`, but the coordinate
is not in the ticket's `coords` array. Consequences:

- `disableMachine` cannot find/unforce that chunk.
- The reload callback cannot restore it.
- `usedChunks` becomes inconsistent with the array, eventually filling the ticket.

Fix: find a free slot first; if none, choose another ticket or request a new one; if the loaded array
is longer than `getMaxChunkListDepth()` (the TODO at lines 187-190), migrate to new tickets. Track
`usedChunks` from the array, not incrementally. Replace `ArrayList<Integer>` of `ticket.hashCode()`
with an identity set of `Ticket`s.

`isCoordChunkLoaded` and `disableMachine` also dereference `machineHandler.getWorld()` without a null
check.

#### H8. Room creation is not transactional and `nextCoord` can collide

**Where**
- `MachineSaveData.java:70-90` (`createOrGetChunk`), `93-125` (`readFromNBT`)
- `CubeTools.java:128-166` (`generateCube`)

`createOrGetChunk` assigns `machine.coords = nextCoord` and `nextCoord++` **before** generating the
cube. If `generateCube` throws (for example the interface tile cast is null, or the machine world is
not ready), the machine keeps a coordinate that was never recorded in `roomSizes`; teleporting later
uses the default spawn in an empty/void chunk. `readFromNBT` only reads `nextMachineCoord`; if that tag
is missing it defaults to `0`, so a save with rooms but a lost counter can overwrite room 0 on the next
allocation. `generateCube` casts the interface tile entity to `TileEntityInterface` without a null
check.

Fix: allocate/record first, generate in a `try/catch`, roll back both `machine.coords` and
`nextCoord`/`roomSizes` on failure; on load set `nextCoord = max(roomSizes.keySet()) + 1`; check
`roomSizes.containsKey(nextCoord)` before reuse. Add a `dataVersion` and a `removeRoom(coord)` path
(rooms and their storages currently leak forever).

`TeleportTools.findBestSpawnLocation` calls `machineHandler.getRoomSize(coord)` without
`hasRoomSize`, so a stale player history pointing at a deleted/unknown room can throw
`NullPointerException` while unboxing. Guard it.

#### H9. Config values are not validated against the data model

**Where:** `ConfigurationHandler.java:66-274`

- `dimensionId` can be `0`, `1` or another already-registered id. `registerDimension` then throws.
  Only `-1` has special handling.
- `cubeDistance` only has a minimum of 16; it is not required to be a multiple of 16. The code uses
  `>> 4`, `setCubeBiome` only touches a 16×16 chunk, and rooms can straddle chunks. Enforce
  `cubeDistance % 16 == 0`.
- Capacities can be `0`. The GUI divides by `capacityFluid`, `capacityGas`, `capacityRF` and
  the corresponding capacity when the amount is nonzero; a config change from nonzero to zero
  can crash an open GUI (see H5).
- `psdDisplayColor` channels accept `Integer.MAX_VALUE`; clamp each to `0..255`.
- `maxDroppedStacks` is documented/implemented as `-1 = unlimited`, but the config range starts at 0,
  so `-1` is not reachable through the config UI.
- `dimensionId`/`cubeDistance` changes require a new world/data migration; the config GUI does not
  mark them as restart/world-affecting.

#### H10. LookingGlass world-view lifecycle leaks

**Where**
- `RenderPersonalShrinkingDeviceLG.java:34-53`
- `CameraAnimatorPlayer.java:30-70`

If the player moves from a valid machine to an uninitialised machine (`coords == -1`), the renderer
creates a world view at coordinate `-1` and overwrites the previous view without `release()`. Looking
from machine A directly to machine B has the same leak. `worldview.markDirty()` is called every frame
while any view exists, and there is no release on world unload.

`CameraAnimatorPlayer.update` assumes `target` is set and `length > 0`; a player at the exact centre
of the reference block yields `0/0` NaN camera coordinates. `reference.getWorldObj()` can be null.

Fix: if `coords < 0`, fall back to the normal PSD render; release the old view before replacing it;
null-check the tile entity; create the view only when the target actually changes; release on chunk/
world unload; clamp `length` and `target`.

`RenderPersonalShrinkingDevice.customRender` also casts the ray-traced tile entity to
`TileEntityMachine` without checking it exists. A machine block whose tile entity has been removed
(block breaking/loading race) will NPE on the client.

#### H11. IGW support notifier downloads an executable JAR over HTTP

**Where:** `IGWSupportNotifier.java:42, 134-168`

The vendored helper:

- downloads `IGW-Mod.jar` from an **HTTP** CurseForge URL into the `mods` folder,
- starts an unmanaged `Thread` that touches `Minecraft.getMinecraft().thePlayer` off-thread,
- calls `finalize()` manually (deprecated, misleading ownership),
- builds a chat JSON string by concatenation (mod names with quotes can break it),
- opens the mods folder with `Desktop`.

This is a remote-code-execution vector if the HTTP response is tampered with, and it is dead weight
for a modern pack. Recommend deleting the class and the `ClientProxy` call, or replacing it with an
HTTPS, opt-in, user-visible download that never writes executable content automatically.

#### H12. Shared-storage save clears the dirty list before the file is written

**Where:** `SharedStorageHandler.java:227-260`

`save()` iterates dirty storages, calls `saveToTag()`, calls `setClean()`, then clears
`dirtyStorage`, and only then writes the files. If the write throws (disk full, permissions, corrupt
serialization), the exception is rethrown but the in-memory dirty list is already empty. The data is
in `saveTag`, but subsequent `WorldEvent.Save` calls will not write because nothing is dirty; a server
stop can lose the change. Streams are also not closed on failure.

Fix: build the new tag/file in a temporary file, write and fsync it, then atomically move it into
place, and only then mark storages clean/clear the list. Use try-with-resources; keep the previous
generation on failure and log instead of crashing the save thread.

#### H13. Fluid hopping trusts a simulation but drains the simulated amount

**Where:** `FluidSharedStorage.java:89-115`

`hopToTileEntity` does `filled = fh.fill(side, stack, false)` and then `fh.fill(side, stack, true)`
with the *original* stack, ignoring the actual return value of the real fill. If the destination's
real fill differs from its simulation (state changed, buggy handler, capacity change), the storage
drains `filled` rather than the amount actually inserted, which can void or duplicate fluid.

Fix: simulate to get `toFill`, fill a copy with `toFill`, use the real return value, and drain exactly
that amount. This is the same discipline the gas hop already follows (`received = gh.receiveGas(...)`
then `tank.draw(received, true)`).

### 2.3 Medium

| # | Finding | Where | Recommendation |
|---|---|---|---|
| M1 | `BotaniaSharedStorage.recieveMana` can go negative or exceed capacity | `BotaniaSharedStorage.java:53-57` | Clamp to `[0, capacityMana]`; handle negative input. |
| M2 | `FluxSharedStorage` accepts negative received/extracted energy when stored > capacity | `FluxSharedStorage.java:43-65` | Clamp capacity delta to `>= 0`; clamp loaded energy. |
| M3 | *Resolved by direct essentia passthrough:* the legacy Thaumcraft buffer and its suction/hop logic were removed. | `IEssentiaTransport` proxy on tunnels/machine faces | Covered by `ThaumcraftGameTests`. |
| M6 | AE interface nodes are never destroyed | `TileEntityInterface.java:160-178`, `AESharedStorage.java` | Add `destroyInterfaceNode` and call it from `deinitialize`; null the field so revalidation recreates it. |
| M7 | PneumaticCraft interface connections are not rebuilt on chunk reload | `TileEntityInterface.java:238-278`, `PneumaticCraftSharedStorage.java:135-150` | On validation, scan the inside neighbour and call `connectAirHandler`; the machine side already does a neighbour scan in `initialize`. |
| M8 | PneumaticCraft `getInterfaceAirHandler` marks the storage dirty on every read | `PneumaticCraftSharedStorage.java:73-80` | Remove `setDirty()` from the getter; dirty only on actual air-handler mutation. |
| M9 | `TileEntityInterface.fill/receiveEnergy/receiveGas` mutate the auto-hop flag during simulation | `TileEntityInterface.java:382-386, 419-428, 480-484` | Only change the flag on a real, successful transfer (`doFill`/`!simulate`/`doTransfer`). |
| M10 | `ExtendedFluidTank`/`FluidUtils` accept invalid loaded fluid stacks | `ExtendedFluidTank.java:94-99`, `FluidUtils.java:78-90` | Validate `stack.getFluid() != null`; use the provided tag in `write` instead of ignoring it. |
| M11 | `ItemSharedStorage.loadFromTag` trusts a zero/negative `size` | `ItemSharedStorage.java:43-51` | Clamp to at least 1 and validate the item list length. |
| M12 | `ItemHelper.readItemStacksFromTag` trusts slot indices and nullable stacks | `ItemHelper.java:285-300` | Bounds-check `Slot`, skip null stacks, clamp `Quantity`. |
| M13 | `TileEntityMachine`/`TileEntityInterface` NBT defaults missing `coords` to `0` | `TileEntityMachine.java:186-197`, `TileEntityInterface.java:194-200` | Use `hasKey` and default to `-1`; add a data-version migration. |
| M14 | `TileEntityMachine.getItemDrop`/`damageDropped`/icons accept metadata > 5 | `TileEntityMachine.java:703-719`, `BlockMachine.java:69-85`, `ItemBlockMachine.java:18-22` | Clamp metadata to `0..5` in item/block/TE paths. |
| M15 | Quantum-entangler application replaces the item's whole NBT compound | `BlockMachine.java:282-290` | Merge into the existing compound; preserve display name/lore/other keys. |
| M16 | Entangler/restored machine coordinates are not validated against `roomSizes`/size | `BlockMachine.java:256-283`, `onBlockPlacedBy` 105-125 | Require `hasRoomSize(coords)` and matching `roomSizes.get(coords) == meta`; otherwise refuse with a message. |
| M17 | Entangler application does not force a block update | `BlockMachine.java:271-283` | `world.markBlockForUpdate(x, y, z)` after assigning coords/name so PSD/preview clients see it. |
| M18 | `CommandSetCMCoords` blindly casts the sender to `EntityPlayer` | `CommandSetCMCoords.java:28-50` | Check `instanceof EntityPlayer`; reject console/command blocks; validate the room id; optionally require an existing room. |
| M19 | `BlockMachine.getDrops` returns empty; automation deletes machines without drops | `BlockMachine.java:135-138` | Document/handle automation; add `allowPickupEmptyMachines`/drop policy from 1.12. |
| M20 | `dropAsItem` uses a 1200-tick lifespan while harvest drops use the default | `TileEntityMachine.java:721-735` | Use a shared constant; 1200 ticks is easy to lose. |
| M21 | `ContainerCM.canInteractWith` always true | `ContainerCM.java:10-13` | Implement distance/`isUseableByPlayer`; see H6. |
| M22 | `ContainerMachine` assumes `gasContents.getGas()` is non-null | `ContainerMachine.java:177-192` | Null-check before `.getID()`. |
| M23 | `GuiMachine` uses the interface GUI sheet for the machine energy bar | `GuiMachine.java:300-315` | Use a dedicated machine power-bar sheet; `powerbar.png` exists but is unused. |
| M24 | GUI tooltips throw on missing fluid/gas/aspect entries | `GuiMachine.java:90-100`, `GuiInterface.java:295-330` | Guard each `new FluidStack`/`new GasStack`/`aspect.getColor()` with null checks. |
| M25 | `MachineSaveData.getSpawnLocation` has an unused `usingPresetSpawnpoint` | `MachineSaveData.java:51-68` | Remove; also guard `getRoomSize` unboxing. |
| M26 | `TeleportTools` stores unnamespaced root NBT keys (`coordHistory`, `oldDimension`, `oldPos*`, `isUsingPSD`) | `TeleportTools.java:30-90`, `PlayerUtils.java:20-32`, `BlockMachine.java:220-225` | Move under `Reference.MOD_ID` compound; add a history cap and a clear-history API on death/exit. |
| M27 | `teleportPlayerOutOfMachineDimension` does not guard unregistered dimensions or `targetDimension == CM` | `TeleportTools.java:119-165` | Check `DimensionManager.isDimensionRegistered` and reject self-target; log a safe fallback to overworld. |
| M28 | `checkPlayerPositions` casts any `EntityPlayer` to `EntityPlayerMP` | `TeleportTools.java:230-281` | `instanceof EntityPlayerMP`; guard `machineHandler.getWorld()`; use `Potion` constants. |
| M29 | `CMEventHandler.playerChangedDimension` leaves `isUsingPSD` set when `allowEnterWithoutPSD` is true or when the player leaves via a command/other mod | `CMEventHandler.java:88-108` | Clear the flag on entry/exit/login/logout consistently; do not rely on the config branch to consume it. |
| M30 | `CMEventHandler.onClientDisconnect` unregisters unconditionally | `CMEventHandler.java:56-65` | Check `DimensionManager.isDimensionRegistered`; also unregister/re-register the local id correctly after `reload()`. |
| M31 | `CMEventHandler.loadWorld` leaves `machineHandler` pointing at an unloaded world | `CMEventHandler.java:68-86`, `CompactMachines.java:78-86` | Clear it in `postServerEnd`/world unload and null-check consumers. |
| M32 | `IGWHandler` page key `item.interfaceItem` does not match `item.interfaceitem.txt` on case-sensitive filesystems | `IGWHandler.java:19` | Lowercase the page key; add a Linux resource-existence test. |
| M33 | `WailaHandler` localises nothing and returns null NBT | `WailaHandler.java:58-127` | Use `StatCollector`/`I18n`, return a tag, and test the provider. |
| M34 | `CMConfigGUI` omits the `Internal` category and restart requirements | `CMConfigGUI.java:28-37` | Decide whether dimension/cubeDistance are GUI-editable; set restart flags if so. |
| M35 | Duplicate config-change listeners | `CMEventHandler.java:110-115`, `ConfigurationHandler.java:287-294` | Keep one reload/save owner; remove `testValue` and the commented-out server config block. |
| M36 | `ObjectHolder` field names do not match registry names | `ModBlocks.java`, startup log lines 593-595 | Remove the class annotation or annotate the mismatched fields (`interface`, `interfacedecor`, `interfacecreative`); the current code only logs debug failures. |
| M37 | `BlockProtected`/`BlockInnerWall` creative variants drop useless items or lack wall rendering | `BlockInnerWall.java`, `BlockInterface.java`, creative variants | Decide whether these are placeable fakes or admin tools; make drops/rendering consistent. |
| M38 | `TileEntityCM` carries unused orientation/state/owner state | `TileEntityCM.java:14-17,41-75`, `Names.java` | Remove unless a facing/ownership feature is planned; owner constants are currently only used by dead `ItemHelper` methods. |
| M39 | `WorldCoords` has `equals` without `hashCode`, retains a `World`, and `getWorld` is unused in production | `WorldCoords.java` | Make it an immutable `(dimensionId,x,y,z)` value with `hashCode`; resolve worlds on demand. |
| M40 | `EntangleRegistry` keeps empty room maps and uses raw iterators | `EntangleRegistry.java:50-102` | Remove the room entry when the last member is removed; use typed `Map.Entry`/`removeIf`. |
| M41 | `ChunkProviderMachines.getLoadedChunkCount()` always returns 0 | `ChunkProviderMachines.java:113-116` | Track/return the loaded count, or delegate to the chunk provider server. |
| M42 | `WorldProviderMachines` is registered with `keepLoaded=true`; when `allowRespawning` is true this asks Forge to keep the dimension spawn chunks loaded regardless of `chunkLoadingMode` | `CompactMachines.java:72,112,179` | Register with `keepLoaded=false` unless a room 0 spawn chunk is intentionally kept; document the interaction with `allowRespawning`. |
| M43 | `CMGridBlock.isWorldAccessable` is a misspelled duplicate and `getMachineRepresentation` is null | `CMGridBlock.java:30-40, 80-84` | Inline/inherit; return a machine item stack for AE tooling if required. |
| M44 | `AESharedStorage` has unused `random`, shadow `coord`/`side`, and swallows `FailedConnection` | `AESharedStorage.java:17-40, 60-65` | Remove dead fields; log connection failures. |
| M45 | `TileEntityInterface` has an unresolved `TODO: Check entangled instance` | `TileEntityInterface.java:117` | Decide whether entangled rooms should share/partition storage; document the chosen semantics. |
| M46 | `ItemEntangler` tooltip shows "Machine Number: 0" when only `size` is present | `ItemEntangler.java:75-80` | Check `hasKey("coords")` before reading. |
| M47 | `ItemPersonalShrinkingDevice` does nothing outside the machine dimension | `ItemPersonalShrinkingDevice.java:20-40` | 1.12 opens the guide GUI; see §8. |
| M48 | `VillagerHandler` recipes have no config and use `addToListWithCheck` | `VillagerHandler.java:31-61` | Make trades configurable/optional; log when an id is already registered. |
| M49 | `Recipes` are hard-coded and return `null` for unknown metadata | `Recipes.java` | Move to a recipe registry/config; validate inputs; never add null recipes. |
| M50 | `BlockInterface` performs fluid container actions on both sides | `BlockInterface.java:75-100` | Guard with `!world.isRemote`; let the server mutate inventories/tanks. |

### 2.4 Low / cleanup

| # | Item | Where |
|---|---|---|
| L1 | `Reference.GUI_FACTORY_CLASS` points at `...client.gui.GuiFactory`, which does not exist (the real class is `client.CMGuiFactory`); the constant is unused | `Reference.java:14` |
| L2 | `Reference.getBoxSize` has an unreachable trailing `return 8`; replace the if-chain with a table/enum | `Reference.java:26-46` |
| L3 | `Names.NBT` dead constants (`UUID_MOST_SIG`, `UUID_LEAST_SIG`, `INTERFACE_*`) | `Names.java:38-50` |
| L4 | `Messages.NO_OWNER` has no lang entry and is only used by dead `ItemHelper.getOwnerName` | `Messages.java:5` |
| L5 | `ItemHelper` dead production methods: `cloneItemStack`, `equals`, `equalsIgnoreStackSize`, `compare`, `toString`, and the owner helpers; tests keep them alive | `ItemHelper.java` |
| L6 | `NBTHelper` unused getters/setters (`getByte/getShort/getFloat/getDouble/getBoolean/removeTag`, etc.) | `NBTHelper.java` |
| L7 | `FluidUtils.B`, `water`, `lava`, `getLuminosity`, and the ignored `tag` parameter of `write` are dead | `FluidUtils.java:16-23,88-102` |
| L8 | `SharedStorageHandler.storageExists`, `getChangeCount`, `getSide/getCoord/getHandler`, and the unused `force` parameter | `SharedStorageHandler.java:146-150,227`; `AbstractSharedStorage`; `AbstractBufferedStorage` |
| L9 | `BRSharedStorage.getByteString` is dead and O(n²) | `BRSharedStorage.java:66-74` |
| L10 | `AESharedStorage.random`/shadow fields are dead | `AESharedStorage.java` |
| L11 | `MachineSaveData.usingPresetSpawnpoint` is unused | `MachineSaveData.java:53-64` |
| L12 | `EntangleRegistry.removeMachineTile` has an unused `iHighest` and raw `Iterator` usage | `EntangleRegistry.java:58-70` |
| L13 | `WorldCoords.world`/`getWorld` are unused in production | `WorldCoords.java` |
| L14 | `IGWSupportNotifier` is entirely maintenance/security baggage | `IGWSupportNotifier.java` |
| L15 | `powerbar.png` is unused; the machine GUI uses the interface sheet | `assets/.../gui/powerbar.png`, `GuiMachine.java:300-315` |
| L16 | `@GameRegistry.ObjectHolder` logs lookup failures for names that do not match fields (`interface`, etc.) | `ModBlocks.java`, server log |
| L17 | `TileEntityCM` orientation/state/owner are dead | `TileEntityCM.java` |
| L18 | `TileEntityInterface.setSide`/`setCoords` are unused (`setCoordSide` is the live API) | `TileEntityInterface.java:180-192` |
| L19 | `ItemHelper.getOwnerName` uses a missing lang key and owner metadata is not wired to any block/tile | `ItemHelper.java:245-250` |
| L20 | `ConfigurationHandler.testValue` is unused; commented-out server-config code remains | `ConfigurationHandler.java:16,60-66` |
| L21 | `LogHelper` has unused level wrappers (`all`, `debug`, `fatal`, `off`, `trace`) | `LogHelper.java` |
| L22 | `ClientProxy.registerHandlers` constructs `IGWSupportNotifier` unconditionally (it self-checks IGW) | `ClientProxy.java:17-22` |
| L23 | `ItemBlockMachine` all sizes share the generic "Compact Machine" name; 1.12 has per-size names | `ItemBlockMachine.java`, `en_US.lang` |
| L24 | `BlockMachine.getIcon(int,int)` ignores `side`; fine for a machine, but not future-proof | `BlockMachine.java:69-73` |
| L25 | `BlockMachine.onBlockActivated` is a ~130-line nested if/else; extract handlers | `BlockMachine.java:190-315` |
| L26 | `BlockMachine` uses debugging-style `else if` indentation at line 239; spotless will normalise but the structure should be flattened | `BlockMachine.java:239-244` |
| L27 | `TileEntityMachine.roundNumberTo` recomputes `Math.pow` per call; trivial but easy to simplify | `TileEntityMachine.java:1068-1079` |
| L28 | `Recipe`/`Villager`/`GuiId`/`Names` have no registry/ID constants for progress bars, potion IDs, NBT keys | multiple |
| L29 | `modId = CompactMachines` (capital) while the convention is lowercase; resource domains are lowercased manually | `gradle.properties:10`, `Reference.java:8` |
| L30 | `mcmod.info` has empty `requiredMods`/`dependencies` with `useDependencyInformation=false`; README calls CoFH optional while `TileEntityMachine` requires it | `mcmod.info`, `README.md`, `CompactMachines.java:47-52` |

---

## 3. Performance and allocation hot paths

| Hot path | Current behavior | Cost / fix |
|---|---|---|
| `TileEntityMachine.updateEntity` (`338-369`) | For every side, gets the neighbour tile and then `getAllStorages` (all registered types). Creates every storage and a new `ArrayList` per side per tick. | Skip if `outside == null`; expose only hopping storages; cache a per-tile hopping list; do not allocate when nothing can hop. |
| `TileEntityInterface.updateEntity` (`229-278`) | Calls `getAllStorages` for all types every tick, plus PC/OC/AE checks. | Same; only query storages that are actually hopping/active. |
| `SharedStorageHandler.getStorage` (`165-196`) | String concat key, synchronized map get/put, reflection only on first use. | Typed `StorageKey`, `ConcurrentHashMap.computeIfAbsent`, factory registry, per-tile cache. |
| `SharedStorageHandler.getAllStorages` (`152-159`) | Allocates a list and instantiates all integrations. | Split `getHoppingStorages`/`getAllStorages`; iterate registered hopping types only. |
| `updateIncomingSignals` (machine/interface) | `setDirty` every tick per side; PR API calls all six sides. | Dirty only on byte change; cache and skip when no PR neighbours; run only server-side. |
| `PneumaticCraftSharedStorage.getInterfaceAirHandler` | `setDirty()` on every getter; called every tick. | Remove read-side dirty; dirty on actual mutation. |
| `ContainerMachine.detectAndSendChanges` / `ContainerInterface` | 40+ progress-bar packets/tick/player. | Snapshot/diff; send only changed values; use a custom packet at a capped rate. |
| `CubeTools.generateCube` | O(size³) `setBlock` with lighting/neighbour updates. | Batch generation, use flags 2, consider a chunk-section fill; run during a controlled server tick. |
| `CubeTools.harvestCube` | Per-block `getDrops`, per-block AABB entity query, per-block `setBlockToAir`. | One AABB query for the room, collect drops in a list, batch air updates. |
| `CubeTools.getCubeSize` | Up to six block lookups, called from `shouldSideBeRendered` at render time. | Cache room size per coordinate (MachineSaveData) or store it in tile NBT/chunk data. |
| `ChunkLoadingTools` | Scans all persistent chunks for each force/is/disable; `ArrayList` of hash codes. | Cache `coord -> Ticket`, use an identity set, and a single pass. |
| `SharedStorageHandler.save` | Rewrites the whole NBT file whenever anything is dirty; BR/PC make something dirty constantly. | Dirty only on real changes; incremental/region files or a lower save cadence; clear dirty only after a successful write. |
| `WorldUtils.getBiomeByName` | Linear scan of the biome array on every machine creation. | Cache by lower-case name; validate once at config load. |
| `ExtendedFluidTank.getFluid/getTankInfo` | Copies the fluid stack every call; GUI calls this repeatedly. | Return internal/copy-on-demand; cache `FluidTankInfo`. |
| GUI tank/tooltip code | Duplicated between `GuiMachine` and `GuiInterface`; allocates lists every frame. | Extract a shared renderer; only build tooltips when hovering. |
| `RenderPersonalShrinkingDevice.renderItem` | Ray trace and `Minecraft.getMinecraft()` every frame. | Cache player/world; only trace when the PSD is held; keep the 22.52 constant named. |
| `ItemSharedStorage.setInventorySlotContents` / `hop` | `synchronized` in some methods only; marks dirty even when nothing moved. | Single-thread the storage or fully synchronize; only dirty on actual changes. |
| `ContainerMachine` and `GuiMachine` magic IDs | Fragile and hard to optimize by diffing. | Constants/enum + a snapshot object. |

---

## 4. Data, persistence and migration

### 4.1 Persistence map

| Data | Location | Format | Risks |
|---|---|---|---|
| Room sizes | `MachineSaveData` (`WorldSavedData` in the CM world) | `roomSizes`, `spawnpoints`, `nextMachineCoord` | No version; `nextCoord` collision; rooms never removed; spawnpoints unbounded. |
| Buffers | `save/CompactMachines/data1.dat`, `data2.dat`, `lock.dat` | Compressed NBT, keyed `coord|side|type` | No version; abandoned keys; reflection creation; string keys; dirty list cleared before write. |
| Entangle registry | In memory | `coord -> instance -> position` | Rebuilt on load, but empty rooms/`World` references leak; instance ids not stable across restart. |
| Player history | Player persistent NBT | `coordHistory`, `oldDimension`, `oldPos*`, `isUsingPSD` | Unnamespaced; unbounded; collides with other mods; not cleared on death/forced exit. |
| Tile state | TE NBT | `coords`, `meta`, `upgraded`, `entangle-id`; interface `coords`, `side` | Missing keys default to `0`; no version; old machines can attach to room 0. |
| Item NBT | ItemStack | `coords`, `size`, `roomname` | Replaced wholesale; no room/size validation; owner absent. |
| Chunk tickets | Forge ticket mod data | `coords` int array, `usedChunks` | Array/`usedChunks` inconsistency; reload callback bug; no version. |
| Config | `config/CompactMachines.cfg` | Forge config | No restart flags; invalid dimension/cubeDistance/capacity values. |

### 4.2 Recommended migration

- Add `dataVersion` to `MachineSaveData`, the shared storage tag, and tile NBT.
- Store `cubeDistance` and `dimensionId` used to create the rooms; on mismatch, refuse to load rooms
  (or provide an explicit migration command) instead of silently corrupting them.
- Compute `nextCoord` as `max(roomSizes)+1` on load and never reuse a coord unless the room is
  explicitly deleted.
- Namespace all player NBT under `Reference.MOD_ID`; cap `coordHistory` (e.g., 32 entries) and clear it
  on death/forced exit.
- Add `removeRoom(coord)`/`removeStorages(coord)` and call them from `harvestMachine` for non-upgraded
  machines after harvesting *all* buffers (currently only item buffers are cleared).
- Clear dirty state only after a successful atomic save; keep the previous file on failure.
- Add a save-file version and a recovery path for corrupt/missing lock/data files (log + backup + start
  empty, rather than throwing `RuntimeException` into server startup).

---

## 5. Refactor plan

### 5.1 Target shape

```
org.dave.CompactMachines
├── CompactMachines                 // @Mod bootstrap only
├── config/
│   ├── CMConfig                    // typed settings, validation, restart flags
│   └── ConfigMigration
├── machine/
│   ├── RoomId / MachineSize        // value types; size enum replaces getBoxSize if-chain
│   ├── MachineRoom                 // coord, size, spawn, storage ownership
│   ├── MachineRegistry             // room lookup/allocation/removal
│   ├── CubeGeometry                // pure math/positions/bounds
│   ├── CubeGenerator               // world mutation only
│   └── tile/TileEntityMachine      // thin tile: lifecycle + delegates
├── storage/
│   ├── StorageKey                  // (coord, side, type) value type
│   ├── StorageType                 // ITEM, FLUID, GAS, FLUX, MANA, ESSENTIA, ...
│   ├── StorageFactory              // no reflection
│   ├── StorageManager              // typed map, dirty set, save/load, removal
│   └── buffer/...                  // existing storage classes
├── teleport/
│   ├── PlayerRoomHistory           // namespaced NBT, cap, clear
│   ├── TeleportService
│   └── DimensionRegistration       // idempotent server/client lifecycle
├── chunk/
│   ├── ChunkTicketManager          // identity set, ticket data object, free-slot logic
│   └── MachineChunkCallback
├── integration/
│   ├── Integration                 // id, availability, storage/register/tick hooks
│   ├── IntegrationRegistry
│   └── <mod>/{Common,Client}       // optional imports isolated here
├── network/
│   ├── PacketHandler
│   ├── config/...                  // versioned config snapshot
│   ├── machine/...                 // snapshot/diff sync
│   └── client/...                  // @SideOnly client handlers
├── client/
│   ├── gui/framework/...            // shared tank/tooltip widgets
│   ├── gui/machine/...
│   └── render/...
└── compat/                          // Waila/IGW/LookingGlass/NEI
```

### 5.2 Classes to extract first

1. `MachineStorageFacade` — implements `ISidedInventory`, `IFluidHandler`, `IEnergyHandler`,
   `IGasHandler`, etc. by delegating to storage; both tiles use it. This removes ~600 lines of
   duplicated forwarding and gives one place for `coords < 0` guards and simulate semantics.
2. `MachineIntegrationDelegate` — owns AE/OC/PC/BR/Thaumcraft/Botania per-side state and callbacks.
3. `TankRenderer` / `MachineTooltipRenderer` / `EssentiaIconProvider` — remove duplicate GUI code and
   reflection from `GuiMachine`/`GuiInterface`.
4. `MachineDataSnapshot` — one serializable snapshot of all six faces + mana; used by containers and
   potentially by the GUI preview.
5. `PlayerRoomHistory` — all NBT access in one namespaced class.
6. `ChunkTicketManager` — a single owner of ticket data and lookup.
7. `CubeGeometry` — pure functions (already partially tested); `CubeGenerator`/`MachineHarvester` for
   world mutation.

### 5.3 Storage registry without reflection

Current:
```java
registerModInteraction("item", ItemSharedStorage.class);
Constructor c = storageClass.getConstructor(SharedStorageHandler.class, Integer.TYPE, Integer.TYPE);
storage = (AbstractSharedStorage) c.newInstance(this, coord, side);
```

Replace with:
```java
public interface StorageFactory {
    AbstractSharedStorage create(StorageManager manager, int coord, int side);
}
registry.register(StorageType.ITEM, ItemSharedStorage::new);
```
`StorageType` should carry the stable key used in save files (e.g., `"item"`, `"liquid"`) so existing
worlds still load. A typed `StorageKey` avoids repeated string concatenation and makes ownership
inspection possible.

### 5.4 Integration modules

Define a small SPI in the core:
```java
public interface Integration {
    String id();
    boolean isAvailable();
    void registerStorages(StorageRegistry registry);
    default void onMachineValidate(TileEntityMachine tile) {}
    default void onMachineInvalidate(TileEntityMachine tile) {}
    default void onMachineTick(TileEntityMachine tile) {}
    default void onInterfaceTick(TileEntityInterface tile) {}
}
```
Keep `@Optional.Interface` on the tile where 1.7.10 requires it, but move *bodies* into delegates so
optional-mod classes are only loaded when the delegate is used. This makes the core tile testable
without AE/OC/Mekanism/Thaumcraft/PneumaticCraft; the no-Thaumcraft path is also boot-tested.

### 5.5 Container/network sync

Do not send 43 progress bars per tick. Options:

- **Minimum:** cache a `MachineDataSnapshot` and only send fields whose value changed. Send at most
  once per N ticks.
- **Better:** a versioned `MessageMachineData` with a fixed snapshot layout, sent when the snapshot
  hash changes; the client GUI reads the last snapshot.
- **Long term (1.12-like):** `MessageMachineContent`/`MessageMachineChunk` + a client-side preview
  cache; this is also the foundation for the machine-preview GUI feature.

### 5.6 Side separation

Move client-only event handlers/messages out of common classes:

- `CMEventHandler` currently mixes server connect, client disconnect, client tooltip and config events.
- `MessagePlayerRotation` imports `net.minecraft.client.Minecraft` and is registered on both sides.
- `GuiHandler` directly constructs client GUI classes.
- `LookingGlassIntegration` references client rendering classes on a path that can be invoked from a
  server IMC callback.

Use common message classes with client-only handler helpers, or register client handlers only on the
client. For 1.7.10 this usually means a `@SideOnly(Side.CLIENT)` handler class loaded through a sided
proxy, not a common class with a client import.

### 5.7 Config

- Convert static public fields to a typed `Settings` object (or at least package-private with
  getters) so validation and tests are possible.
- Validate at load: dimension id, cubeDistance multiple of 16, capacities >= 1, RGB ranges, max drops.
- Mark restart/world-affecting settings.
- Persist `dimensionId` generation in one place.
- Decide whether `dimensionId`/`cubeDistance` belong in the GUI or only in the file.

---

## 6. Dead code and cleanup

### 6.1 Production dead code

| Symbol | Evidence | Action |
|---|---|---|
| `ConfigurationHandler.testValue` | no reads | Delete. |
| Commented server-config block in `ConfigurationHandler.init` | `55-66` | Delete or implement. |
| `Reference.GUI_FACTORY_CLASS` | wrong class, unused (`CompactMachines` hard-codes the correct factory) | Delete; test should not merely assert non-null. |
| `Reference.getBoxSize` trailing `return 8` | unreachable | Replace with a table/enum. |
| `Names.NBT.UUID_MOST_SIG/UUID_LEAST_SIG/INTERFACE_*` | no production reads | Delete. |
| `Messages.NO_OWNER` | no lang key; only dead owner helper | Delete with owner helper, or wire the feature and add lang. |
| `ItemHelper.cloneItemStack/equals/equalsIgnoreStackSize/compare/toString` | only tests | Delete methods + tests unless a public API is planned. |
| `ItemHelper` owner methods (`hasOwner/getOwnerName/getOwnerUUID/setOwner`) | only tests; no tile wiring | Either implement ownership (1.12 feature) or delete. |
| `NBTHelper` getByte/getShort/getFloat/getDouble/getBoolean/removeTag | no production use | Trim to getString/getInt/getLong/set* actually used, or keep only if tests remain meaningful. |
| `FluidUtils.B/water/lava/getLuminosity` | no production use | Delete. |
| `FluidUtils.write`'s `tag` param | ignored | Use it or remove it. |
| `SharedStorageHandler.storageExists` | no callers | Delete or implement access checks with it. |
| `SharedStorageHandler.save(force)` | never called with `force` | Remove the parameter or use it for shutdown saves. |
| `AbstractSharedStorage.getSide/getCoord/getHandler` | no production callers | Delete or use in typed storage keys. |
| `AbstractBufferedStorage.getChangeCount` | no callers | Delete or use for sync/versioning. |
| `BRSharedStorage.getByteString` | no callers | Delete. |
| `AESharedStorage.random`, shadow `coord/side` | no callers | Delete. |
| `MachineSaveData.usingPresetSpawnpoint` | no reads | Delete. |
| `EntangleRegistry` unused `iHighest` in remove | no reads | Delete; use iterator removal. |
| `WorldCoords.world/getWorld` | unused | Store only `dimensionId`, resolve on demand. |
| `TileEntityCM.orientation/state/owner` | not used by gameplay | Remove or implement facing/ownership. |
| `TileEntityInterface.setSide/setCoords` | only `setCoordSide` used | Delete. |
| `TileEntityInterface` TODO at line 117 | unresolved entangle semantics | Resolve/document. |
| `IGWSupportNotifier` | vendored, insecure, dead for most packs | Delete. |
| `powerbar.png` | no code reference | Delete or use for the machine energy bar. |
| `CMGridBlock.isWorldAccessable` misspelling | only calls itself | Inline into the API method. |
| `LogHelper.all/debug/fatal/off/trace` | no production use | Trim or use a real logger. |
| `@GameRegistry.ObjectHolder` on `ModBlocks` | field/registry mismatch logs every startup | Remove or annotate the three mismatched fields. |

### 6.2 Tests that keep dead code alive

`ItemHelperTest`, `NBTHelperTest`, `PlayerUtilsTest`, `WorldCoordsTest` and `ResourceLocationHelperTest`
cover utility methods with little or no production use. That is not bad in itself, but the coverage
floor is only 10% line / 8% branch, so it gives a false sense of safety. If the owner/NBT helper surface
is not planned, delete the code and tests together; if it is planned, wire it into the feature and keep
the tests.

### 6.3 Resource/dead data

- `assets/compactmachines/textures/gui/powerbar.png` is unused.
- `ModBlocks` ObjectHolder lookup failures in the server log.
- `README` says CoFH is optional but `TileEntityMachine` implements `cofh.api.energy.IEnergyHandler`
  and `SharedStorageHandler` registers `FluxSharedStorage` unconditionally; either make CoFH optional
  via `@Optional.Interface` + conditional flux registration, or correct the README/table.
- `Reference.MOD_ID` is capitalised while the convention is lowercase; this also makes
  `@GameRegistry.ObjectHolder(Reference.MOD_ID)` case-sensitive in a way that is easy to break.

---

## 7. Reflection, access transformers, ASM and mixins

### 7.1 Current inventory

| Location | Technique | Purpose | Risk | Recommendation |
|---|---|---|---|---|
| `SharedStorageHandler` (original) | `java.lang.reflect.Constructor` | Instantiate a storage class from a registry | Self-inflicted reflection; slow first-use; catches broad `Exception` and prints stack trace | **Resolved in batch 1:** `StorageFactory` registry; no mixin needed. |
| `GuiMachine`/`GuiInterface` (original) | `Class.getField("iconLiquid")` | Read Thaumcraft's jar icon | The field is public in Thaumcraft 4.2 (and no reflection was needed) | **Resolved in batch 1:** public `BlockJar.iconLiquid` read in a client-only helper; no mixin needed. |
| `CMEventHandler.java:23-35` | `ItemBlock.field_150939_a` (direct MCP field) | Identify creative fake blocks | Not reflection/AT, but an obfuscation-sensitive direct field | Use `Block.getBlockFromItem(itemStack)`. |
| `@Optional.Interface` / `@Optional.Method` on tiles | FML ASM-generated stubs | Make optional interfaces safe | Framework ASM, not mod ASM; method bodies still reference optional classes | Keep for 1.7.10 compatibility, but move bodies to integration delegates. |
| `FMLInterModComms.sendMessage` strings | Target-mod reflection by IMC | Waila/IGW/LookingGlass hooks | Waila string is wrong; IGW page case bug | Fix names and add class-existence tests. |
| `AccessTransformer` files | None in `src/` | — | — | Keep `accessTransformersFile` empty; prefer mixin accessors if private MC access is needed. |
| Coremod/ASM | None (`coreModClass` empty) | — | — | Do not add; use mixins if transformation is required. |
| Mixins | None (`usesMixins=false`) | — | — | Not needed for batch 1. Enable only for a genuinely private MC/optional-mod member; the Thaumcraft field is public. |

There are **no access transformer files, no coremod, no `IClassTransformer`, and no mixin configs** in
the repository. The build has the GTNH mixin plumbing available but disabled.

### 7.2 Thaumcraft icon (resolved without a mixin)

The field was verified against `Thaumcraft-1.7.10-4.2.3.5-sources.jar`:

```java
public class BlockJar extends BlockContainer {
    public IIcon iconLiquid;
    ...
}
```

Batch 1 reads that public field through
`integration/thaumcraft/client/ThaumcraftEssentiaIcon`, with a lava-icon fallback. This is the API path;
no accessor mixin is needed. If a later Thaumcraft version makes the field private, the future pattern
would be a late accessor mixin (see §7.3), not reflection.

and set (conceptually):

```properties
usesMixins = true
mixinsPackage = org.dave.CompactMachines.mixins
mixinPlugin = org.dave.CompactMachines.mixins.CMMixinPlugin
```

Use an `IMixinConfigPlugin` that only applies the Thaumcraft mixin when `Loader.isModLoaded("Thaumcraft")`
is true; otherwise the mixin config must not be required. Keep the accessor behind a client-only
integration class so dedicated servers never load it.

> **Caveat:** mixins into another mod are exactly as version-sensitive as reflection. A public API is
> always preferable. The request "move reflection to mixins" should be read as "remove reflection";
> a mixin is only one possible replacement.

### 7.3 If mixins are enabled in a future batch

- Use `separateMixinSourceSet` if compile time becomes a problem.
- Add the base `mixins.compactmachines.json`, a late config such as `mixins.compactmachines.late.json`,
  an `ILateMixinLoader` annotated with `@LateMixin`, and the GTNH `IMixins`/`MixinBuilder` enum (the
  FuzziTweaks layout). Pin optional targets with `TargetMods`/`addRequiredMod`.
- Keep the mixin package free of gameplay logic; accessors/injectors only.
- Do not move the storage factory reflection into a mixin; it is not a Minecraft transformation problem.
- A future accessor mixin would look like:

```java
@Mixin(targets = "thaumcraft.common.blocks.BlockJar", remap = false)
public interface MixinBlockJarAccessor {
    @Accessor("iconLiquid")
    IIcon compactmachines$getIconLiquid();
}
```

with an `IMixinConfigPlugin`/`setApplyIf` gate so it is only applied when Thaumcraft is present.

### 7.4 Access transformers

There is no `*_at.cfg` in `src`. If a future refactor needs private MC access, the requested policy is:
**prefer a mixin accessor over an AT**, because it keeps the change local and testable. If an AT is
unavoidable, add it through `accessTransformersFile` in `gradle.properties` and document the exact
member/version.

---

## 8. Feature gap vs Compact Machines 1.12.x (CM3)

The 1.12 branch is a substantial rewrite (`org.dave.compactmachines3`), not a port of the 1.7.10 code.
The table below separates features that are *backportable* from features that would be a new project.

Legend: **S** = days, **M** = weeks, **L** = multi-week/risky. Priority is relative to the legacy
codebase, not a commitment.

| Feature | 1.7.10 current | 1.12.x / CM3 | Backport priority | Effort |
|---|---|---|---|---|
| Machine sizes | Six metadata values; generic name; `getBoxSize` if-chain | `EnumMachineSize` with names/dimensions; per-size names/models | P2 (polish) | S |
| Tunnels / wall ports | Six fixed interface blocks; every side is always connected | `BlockTunnel` item, up to six configurable tunnels per machine, side rotation, tunnel mapping in saved data | **P1** | M/L |
| Wall breakable/decorative | Inner wall unbreakable except creative+shrinker; decorative block separate | `BlockWall`, `BlockWallBreakable`, wall states | P2 | S |
| Miniaturisation / field projector | None; rooms are always empty cubes | `BlockFieldProjector`, `TileEntityFieldProjector`, `MultiblockRecipes`, JSON multiblock recipes, hologram, particles | Deferred (non-functional nice-to-have) | L |
| Room schemas/templates | None | `schema` package: JSON `Schema`, `BlockInformation`, registry, commands | P3 (admin/tooling; not player-facing without projector) | M/L |
| Multiblock crafting | None | Field projector + `MultiblockRecipe` + `ShapedOreReturnableRecipe` + JEI category | Deferred (depends on projector) | L |
| Machine ownership/access | None; any player can enter/break any machine | `TileEntityMachine.owner`, `playerWhiteList`, `locked`, whitelist GUI, whitelist toggle message, `isAllowedToEnter` | **P1 (security)** | M |
| Machine naming GUI | Implemented in this branch | `GuiMachine` name widget + `MessageSetMachineName` | Complete | S/M |
| PSD in-game guide | Outside the machine dimension, PSD does nothing | `GuiPSDScreen`, `Pages`, `MessageDocumentation`, clipboard messages | P2 | M |
| Live machine preview | Top-down block snapshot in the machine GUI | `GuiMachine` + `WidgetMachinePreview`, `WorldClone`, `MessageMachineChunk`, `MessageMachineContent`, render-entity/tile config | P3 (first slice: top-down snapshot) | L |
| Machine IDs/spatial grid | Linear `coord*cubeDistance`, `coords` stored on item/TE | `WorldSavedDataMachines.machineGrid`, `machinePositions`, ids, `getMachineIdFromBoxPos`, teleport to machine block | P2 | M |
| Machine content sync | Progress-bar packets (43/tick) | `MessageMachineContent` + `MessageMachineChunk` snapshots | **P1 (also performance)** | M |
| Command suite | `/setCMCoords` only | `CommandMachines`, `CommandMachinesGive`, `CommandMachinesView`, schema/recipe/debug/menu/documentation commands | P2 | M |
| Spawn/bed handling | `allowRespawning`, no bed tracking; spawnpoint command via PSD | `allowHostileSpawns`, `allowPeacefulSpawns`, `spawnRate`, `bedLocations`, `setBedLocation/getBedLocation`, sleep hints | P2 | S/M |
| Room boundary/world border | Bounding-box teleport-back; creative/op bypass | `WorldBorderMachines` + `keepPlayersInside` | P2 | S/M |
| Advancements/triggers | None | `init/Triggerss`, `misc/BaseTrigger` | P3 | S |
| Pickup empty machines | No configuration; item NBT retained | `allowPickupEmptyMachines` | P2 | S |
| Water vaporisation compat | None | `doesWaterVaporize` compat flag | P3 | S |
| Chunk loading config | 3-mode `chunkLoadingMode`; implementation bugs | `forceLoadChunks` boolean + smarter ticket handling | P2 (fix current first) | S/M |
| Dimension type ID | Uses dimension id as provider type id | Separate `dimensionTypeId` setting | P2 | S |
| Field size/catalyst config | None | `maximumCraftingAreaSize`, `maximumCraftingCatalystAge` | Deferred (depends on projector) | S |
| Machine preview render settings | None | `autoUpdateRate`, `renderLivingEntitiesInGUI`, `renderTileEntitiesInGUI` | P3 | M |
| Public API | `canShrink` NBT convention only | `IRemoteBlockProvider` (connected block position/dimension), module API in modern port | P2 | M |
| JEI/TOP/RS/Thermal compat | Waila (broken), IGW, NEI in pack | JEI, TOP, Waila, Refined Storage, CoFH Thermal Dynamics, CarryOn/Curios in modern port | P3 | M/L |
| Sounds/particles | None | `SoundHandler`, `MessageParticleBlockMarker`, `ParticleBlockMarker` | P3 | S |
| Compact Sky / sky world | Void machine dimension only | `skyworld` package: SkyWorldType, SkyChunkGenerator, SkyWorldEvents, borders | P3 (separate feature) | L |
| Room upgrades / dynamic rooms | None | Modern port `roomUpgrades`, `rooms`, `feat/dynamic-rooms` | P3 (modern only) | L |

### 8.1 Highest-value 1.12 backports for 1.7.10

1. **Fix/finish the current tunnel behaviour instead of adding a new tunnel system first.** The
   fixed interface is the core mechanic; the immediate win is making the existing six faces
   configurable/documented and fixing the storage/updates. Then consider 1.12-style repositionable
   tunnels as a second phase.
2. **Owner/whitelist/lock** — small NBT + GUI + event surface, large security/quality-of-life win.
3. **Machine IDs + spatial grid** — makes `/setCMCoords`, commands, previews and whitelist checks
   coherent, and removes the `coord*cubeDistance` fragility.
4. **PSD guide** — a text-page GUI is low risk and gives in-game documentation without IGW.
5. **Spawn/bed/config polish** — cheap, fixes common server complaints.
6. **Machine content snapshot sync** — both a feature (GUI/preview) and a performance fix.
7. **Field projector/miniaturisation** — valuable but a separate large project; do not mix it into a
   bug-fix branch.
8. **Schemas** — useful once rooms can be populated; needs a serialization format and migration.
9. **Machine preview** — high effort; likely last.

### 8.2 Features present in 1.7.10 but absent/less prominent in 1.12

- The **Quantum Entangler** item and the explicit multi-machine-per-room model (1.12 uses machine ids
  and access control; the entangler asset exists but the class is not in the 1.12 source tree).
- The six fixed machine-size metadata items with a single generic name; 1.12 adds per-size names but
  changes the blockstate model.
- The current simple `coord*distance` room layout is easier to debug than 1.12's spatial grid.

### 8.3 Modern `26.x/port` direction

The modern port adds an API module for `machines`, `rooms`, `roomUpgrades`, `shrinking` and
`dimension`, plus game rules, data components, multiloader sources and compat modules (Jade/JEI/TOP/
Curios/CarryOn). Those are not realistic 1.7.10 backports; they are useful as a **design reference**
for the 1.7.10 service boundaries in §5.

---

## 9. Test and CI gaps

### 9.1 What exists

- 12 JUnit classes (~1255 lines) covering the entangle registry, save data, cube geometry, reference
  names/sizes, TE base NBT, item/NBT helpers, player coords, resource locations.
- A separate `gameTest` source set with a dedicated-server harness and a client harness.
- JaCoCo floor: 10% line / 8% branch.
- CI runs `build`, unit tests, coverage verification, and optional in-game server/client tests.

### 9.2 Missing tests that would have caught the findings

| Test | Finding |
|---|---|
| Fresh-config dimension registration on integrated client and remote client | C1 |
| Break a machine and assert the ticket is released | C4 |
| `MachineWorldChunkloadCallback` with one ticket and multiple coords | C3 |
| `TileEntityMachine` with `coords = -1` must never create a storage | C5 |
| `TileEntityMachine.validate` before coords are assigned (PC mock) | C5 |
| Malformed/unauthorised `MessageHoppingModeChange` | C6 |
| `SharedStorageHandler` save/load round trip + dirty list after a failed write | persistence |
| `ItemSharedStorage` merge with different NBT and with target limit 16 | H2 |
| `FluidUtils.emptyTankIntoContainer` with a full inventory | H1 |
| `GasSharedStorage` simulate/draw simulate | H3 |
| `ContainerMachine.detectAndSendChanges` packet count per tick | H6 |
| `ChunkLoadingTools.forceChunkLoad` with a full ticket | H7 |
| `MachineSaveData` missing `nextMachineCoord` with existing rooms | H8 |
| Config validation: dimension 0/1/-1, cubeDistance 17, capacity 0 | H9 |
| `BlockMachine` metadata 6 and icon lookup | H14/M14 |
| Waila/IGW/LookingGlass class/method names exist | C7/M32 |
| `Reference.GUI_FACTORY_CLASS` actually points at `CMGuiFactory` | L1 |
| `onChunkUnload` runs on an integrated server | C2 |
| Room removal clears room sizes + storages + tickets | §4 |

### 9.3 Game-test additions

- Place, use, break and re-place a machine; assert room/storage/ticket lifecycle.
- Enter from a fresh client profile with `dimensionId = -1` (or a test harness for registration
  idempotence).
- Validate Waila/IGW hooks (class existence at least).
- Open machine/interface GUIs and assert no exceptions with zero capacities, missing fluid/gas/aspect
  and uninitialised machines.
- Run two simulated players: one modifies the other's hopper mode; assert rejection.
- Assert that the dedicated server passes with and without every optional mod (classloading smoke test).

### 9.4 Coverage

The current 10%/8% floor is a regression guard, not a quality target. After the refactor, measure the
core packages (`storage`, `machine`, `teleport`, `chunk`, `config`, `network` validation) and raise the
floor only once the optional-integration surface is excluded or mocked.

---

## 10. Configuration, compatibility and documentation

### 10.1 Config issues

- `dimensionId`: only `-1` is special; 0/1/other registered ids crash. Validate.
- `cubeDistance`: must be a multiple of 16 and should be stored with the save data.
- `capacity*`: zero causes GUI division-by-zero in active-GUI edge cases; clamp to >= 1 or guard.
- `cooldown*`: runtime changes do not update existing storages' `max_cooldown`; `hoppingTick` uses
  `cooldown == max_cooldown`, so a decrease can permanently stop hopping (`AbstractHoppingStorage.java:53-61`).
  Use `>=` or reset cooldown on change.
- `maxDroppedStacks`: `-1` is implemented but not configurable; align the range or remove the branch.
- `psdDisplayColor`: clamp channels; packed int can overflow.
- `enableVillager`: changing it at runtime does nothing; needs restart.
- `enableIntegration*`: several code paths use `Reference.*_AVAILABLE` (mod installed) but not the config
  flag (`validate`, `TileEntityInterface.updateEntity`, `deinitialize`). Make the config a first-class
  guard.
- `dimensionId`/`cubeDistance` need restart/world warnings.
- `MessageConfiguration` should send a versioned snapshot of all client-relevant values; currently it
  omits several capacity values and most flags.

### 10.2 Optional-mod compatibility

- CoFH is **required** in the current code (`IEnergyHandler` implemented directly). The README lists it
  as optional. Either:
  - make it truly optional (`@Optional.Interface`, conditional flux storage registration, no
    unconditional `FluxSharedStorage.class` reference), or
  - update the README/requirements to say CoFH is required.
- `WorldUtils` references AE `IGridHost` directly while being called from core paths
  (`BlockMachine.breakBlock`, entangler). Move the AE code into `integration/appeng` and call it through
  a guard.
- `GuiMachine`/`GuiInterface`/`ContainerMachine`/`ContainerInterface` import Mekanism/Thaumcraft types
  directly. Move optional rendering/container pieces into integration classes.
- `LookingGlassIntegration` is invoked via IMC on both sides and references client classes; ensure it
  can never be classloaded on a dedicated server.
- `MessagePlayerRotation` is registered on both sides but imports the client-only `Minecraft` class;
  split the client handler.
- Waila/IGW paths must be correct and case-sensitive (Linux CI).
- 1.12’s Refined Storage/Thermal Dynamics/TOP/JEI/Jade compat has no 1.7.10 counterpart; see §8.

### 10.3 Documentation fixes

- README: CoFH requirement vs "all integrations optional"; clarify that AE/OC/PR/Botania/Thaumcraft/
  Mekanism/PneumaticCraft are optional, CoFH is required in this fork.
- README: mention the known Waila/IGW state if not fixed.
- README: document `maxDroppedStacks` semantics and the `-1` discrepancy.
- README: document first-run dimension generation and the recommended fixed `dimensionId`.
- README: document `cubeDistance` immutability after world creation.
- Add a `CHANGELOG`/migration note for data versions if the persistence format changes.

---

## 11. Prioritized backlog

### P0 — correctness/security (do first, small isolated PRs)

1. **C1** dimension registration idempotence + server-only generation; guard unregister.
2. **C2** remove `@SideOnly(Side.SERVER)` from `onChunkUnload`.
3. **C3** fix `foundMatch` and mode-0 ticket release.
4. **C4** unregister before checking remaining machines; release on break.
5. **C5** guard all `getStorage*` for `coords < 0`; move PC validation after `initialize`.
6. **C6** validate/authorise/thread-hop `MessageHoppingModeChange` and `MessagePlayerRotation`.
7. **C7** fix Waila path and `getNBTData`.
8. **H1** fluid extraction ordering.
9. **H2** item NBT merge + partial transfer.
10. **H3** gas simulate passthrough.
11. **H12** save ordering (write before marking clean).
12. **H13** fluid hopping uses the real fill amount.
13. **H4** server-side BR guard + dirty only on change.
14. **H9** config validation (dimension/cubeDistance/capacity/RGB).

### P1 — performance/architecture

1. Typed `StorageKey` + `StorageFactory`; remove constructor reflection.
2. Per-tile storage cache; `getAllHoppingStorages`; skip null neighbours.
3. Container snapshot/diff sync; remove progress-bar spam.
4. Chunk ticket manager + identity set + free-slot logic.
5. Room creation transaction + room/storage removal + dataVersion.
6. Split `TileEntityMachine`/`TileEntityInterface` into facade + integration delegates.
7. Client/server event/message split.
8. Fix GUI null/optional-class issues; extract tank/tooltip renderers.

### P2 — feature parity (backportable)

1. Owner/whitelist/lock + access checks (also fixes C6 more deeply).
2. PSD guide GUI + in-game docs.
3. Machine IDs/spatial grid + command suite.
4. Spawn/bed config (`allowHostileSpawns`, `allowPeacefulSpawns`, `spawnRate`, bed locations).
5. `allowPickupEmptyMachines`, `doesWaterVaporize`, `dimensionTypeId`, `forceLoadChunks`.
6. Per-size names/tooltips (`EnumMachineSize` equivalent).
7. Wall breakable/decorative polish.
8. `IRemoteBlockProvider`-style API and a proper optional-integration API.

### P3 — large/optional

1. Tunnels (1.12-style repositionable wall ports) — fixed physical-face tunnels and redstone tunnels are in place;
   cross-face rotation is intentionally not planned.
2. Schemas/room templates — admin/server tooling only. Without the deferred field projector this is save/load and
   backup tooling, not a normal-player feature; loading can duplicate blocks/items, so it must be permission-gated.
3. Live machine preview — lightweight snapshot/map/isometric preview is implemented; the CM3-style
   clone-world renderer remains a separate large P3 item.
4. Compact Sky/sky world � not planned.
5. Sounds/particles (NEI/Waila compatibility is complete).
6. Room upgrades/dynamic rooms � not planned.

**Deferred:** field projector/miniaturisation and its dependent multiblock recipe/crafting work. This is a
nice-to-have, not a missing functional capability, so it should only be revisited if a concrete gameplay use case
appears.

### Things not worth backporting

- 1.12 blockstates/models/TESR systems as-is; 1.7.10 needs metadata/IIcon equivalents.
- Modern data components/game rules/multiloader APIs.
- A second full rewrite of the storage system into capabilities; 1.7.10 has no Forge capabilities,
  and the existing shared-storage model is the mod's identity.
- A custom ASM/coremod (no need; mixins or Java-only refactors suffice).

---

## 12. Suggested refactor branch/PR sequence

| Branch | Content | Depends on |
|---|---|---|
| `refactor/remove-reflection` (done) | `StorageFactory` registry; public Thaumcraft jar icon; no mixin needed | — |
| `fix/critical-batch-1` (done) | C1-C7 + dimension/chunk/storage/network tests; full-int dimension ids for EndlessIDs packs | — |
| `fix/p0-batch-2` (done) | H1/H2/H3/H4/H12/H13/H9; transactional fluid/save paths, NBT-safe item merge, gas simulate, config normalization | � |
| `refactor/p1-batch-1` (done) | typed storage keys/cache, chunk-ticket handling, room lifecycle, container diff sync, shared GUI base, client event/message split, storage/integration delegates | � |
| `refactor/dimension-lifecycle` | `DimensionRegistration`, C1, C2, C3, C4, chunk-ticket tests | — |
| `refactor/storage-key` | typed key/factory, C5, remove reflection, per-tile cache | — |
| `refactor/tile-delegates` | facade/delegates, integration split, H3/H4/M9 | storage-key |
| `refactor/network-sync` | snapshot/diff, C6, H6, config snapshot | tile-delegates |
| `refactor/gui-render` | tank/tooltip extraction, H5/M23/M24, Reflection removal | tile-delegates |
| `refactor/room-lifecycle` | H8, room/storage removal, dataVersion, migration | storage-key |
| `feat/access-control` | owner/whitelist/lock | storage-key, network-sync |
| `feat/psd-guide` | guide GUI/docs | gui-render |
| `feat/machine-ids` | ids/spatial grid/commands | room-lifecycle |
| `feat/tunnels` | 1.12-style tunnels | machine-ids, tile-delegates |
| `feat/miniaturization` | field projector/schemas/recipes | machine-ids (large) |

Keep each PR independently buildable and add a regression test for the bug being fixed. Do not combine
the P0 fixes with the large feature work; the P0 set is small and high-value.

---

## Appendix A — Selected line-reference index

| Area | File:lines |
|---|---|
| Dimension registration | `CompactMachines.java:67-83, 104-113, 172-181`; `MessageConfiguration.java:19-46`; `CMEventHandler.java:56-65` |
| Chunk unload | `TileEntityMachine.java:255-269` |
| Chunk callback | `MachineWorldChunkloadCallback.java:33-55` |
| Break block | `BlockMachine.java:176-188` |
| Chunk force | `ChunkLoadingTools.java:126-214` |
| Storage registry | `SharedStorageHandler.java` (`StorageFactory`); `handler/StorageFactory.java` |
| Storage access | `TileEntityMachine.java:135-183, 500-655, 1015-1022`; `TileEntityInterface.java:95-139` |
| PC validate | `TileEntityMachine.java:242-253` |
| PC storage | `PneumaticCraftSharedStorage.java:58-80, 94-150` |
| Waila path | `CompactMachines.java:163-168`; `WailaHandler.java` |
| Thaumcraft icon | `integration/thaumcraft/client/ThaumcraftEssentiaIcon.java` (public `BlockJar.iconLiquid`) |
| Fluid extraction | `FluidUtils.java:45-75` |
| Fluid hopping | `FluidSharedStorage.java:89-115` |
| Item hopping | `ItemSharedStorage.java:129-186` |
| Gas simulation | `GasSharedStorage.java:57-86`; `TileEntityInterface.java:419-446` |
| Storage save | `SharedStorageHandler.java:227-260` |
| BR updates | `TileEntityMachine.java:338-369, 750-795`; `TileEntityInterface.java:229-313` |
| Container sync | `ContainerMachine.java:148-222`; `ContainerInterface.java:60-130` |
| Room creation | `MachineSaveData.java:70-125`; `CubeTools.java:128-166` |
| Config | `ConfigurationHandler.java:66-274` |
| LookingGlass | `RenderPersonalShrinkingDeviceLG.java:34-53`; `CameraAnimatorPlayer.java:30-70` |
| IGW download | `IGWSupportNotifier.java:42, 134-168` |
| Dead metadata | `Reference.java:14-46`; `Names.java`; `ItemHelper.java`; `NBTHelper.java` |
| 1.12 counterparts | `org.dave.compactmachines3.{block.BlockTunnel, block.BlockFieldProjector, miniaturization.*, schema.*, world.WorldSavedDataMachines, tile.TileEntityMachine, gui.psd.GuiPSDScreen, api.IRemoteBlockProvider}` |

## Appendix B — Verification notes and assumptions

- `./gradlew compileJava --offline` and `./gradlew test --offline` were run on the review machine and
  passed; this proves the current source compiles and the existing tests are green, not that the
  runtime paths above are correct.
- The current `run/server` and `run/client` configs already contain `dimension = 2`, so the first-run
  registration bug will not reproduce on those profiles without removing the config.
- Forge `SideTransformer` behaviour and `DimensionManager` throw conditions were checked against the
  Forge sources in `build/rfg/minecraft-src` on this machine.
- The 1.12 feature list was checked against the `1.12.x` tree and key files
  (`EnumMachineSize`, `BlockTunnel`, `BlockFieldProjector`, `MultiblockRecipes`, `WorldSavedDataMachines`,
  `TileEntityMachine`, `GuiPSDScreen`, `IRemoteBlockProvider`).
- Where a finding depends on an optional mod's runtime behaviour (AE/OC/Thaumcraft/Mekanism/
  PneumaticCraft/LookingGlass), it is marked as a code-path risk rather than a confirmed runtime crash.
- No production code was modified; the branch exists for the refactor sequence in §12.

---

## 13. Remaining work tracker (living)

The P0/P1 correctness and architecture batches are complete. The P2 feature-parity list is effectively
closed. The lightweight machine preview is complete; a CM3-style clone-world renderer is a separate large
P3 item, not another incremental preview slice.

### P3 / optional work remaining

| Item | Status | Notes | Effort |
|---|---|---|---|
| Clone-world live preview renderer | Not started | Current preview is snapshot/map/isometric. Full parity needs a client-side preview world, block/tile/entity rendering, display lists, camera controls and render-state handling. | L |
| Compact Sky / sky world | Not planned | Not worth the world-generation compatibility and maintenance risk for this legacy port. | � |
| Sounds/particles | Not started | Entry/exit, tunnel placement/removal, projector-like effects. Low gameplay risk. | S |
| Advanced JEI/TOP compatibility | Complete for 1.7.10 | NEI pages and Waila providers are implemented; JEI/TOP are not practical 1.7.10 targets. | � |
| Room upgrades / dynamic rooms | Not planned | Deferred out of scope for this legacy port; would require a new room-data architecture. | � |
| Schemas / room templates | Deferred admin tooling | Save/load/backup only without the field projector; permission-gate because loading can duplicate blocks/items. | M/L |
| Field projector / miniaturisation | Deferred | Non-functional nice-to-have; JSON multiblock recipes, multiblock crafting and projector config deferred with it. | L |
| Tunnel cross-face rotation | Intentionally not planned | Current tunnels are physical-face based and redstone tunnels are mapped per face. Revisit only if a concrete need appears. | M |
| Tunnel multiplicity decision | Open design question | Normal tunnels currently allow multiple ports per face sharing one buffer/mode; CM3 maps one tunnel per side. | S/M |
| GUI buffer presentation | Complete | The machine GUI now contains only the player inventory; legacy side-buffer slots and type gauges were removed. | S/M |

### Spike: passthrough tunnel architecture

**Branch:** `feat/passthrough-tunnels`  
**Status:** architecture spike only; no implementation yet.  
**Explicit non-goal:** migration of existing rooms/worlds. We can assume new rooms and a new storage model.

#### Target behavior

- Tunnels are the only room ports. Newly generated rooms contain plain walls; there are no preset interface blocks.
- A tunnel placed on a room wall is an explicit, opt-in port for that face.
- A tunnel on the north wall connects **only** to the north overworld face of the corresponding machine block.
- A face without a tunnel has no item/fluid/energy/network passthrough.
- One tunnel per face. A second tunnel on the same face is rejected.
- No room-side buffers, no hopper modes, and no buffer GUI for tunnel ports.
- The machine block is a proxy shell: it forwards the outside face to the inside block adjacent to the matching tunnel.

#### Core data model

Add a room-face link record, e.g.:

```text
RoomFaceLink {
    int roomId;
    ForgeDirection side;
    ChunkCoordinates tunnelPos;   // inside the machine dimension
    ChunkCoordinates machinePos;  // optional; see multi-machine note
}
```

Persist links in `MachineSaveData` (or a dedicated `RoomTunnelData`). The link is created when the tunnel item places a tunnel and removed when the tunnel is removed.

**Multi-machine note:** This fork now enforces one overworld machine per room. Tunnels therefore have one unambiguous outside machine face. The old multi-machine alternatives were:

1. Restrict tunnel-enabled rooms to one machine block.
2. Store one link per machine block, and choose the nearest/registered machine for the room.
3. Proxy all machine faces to the same inside endpoint (requires explicit semantics and is likely undesirable).

For the first slice, use **one machine per tunnel-enabled room** and reject/warn on ambiguity.

#### Endpoint resolution

For a link `(roomId, side, tunnelPos)`:

- Inside endpoint: `tunnelPos.offset(side.getOpposite())` in the machine dimension.
- Outside endpoint: `machinePos.offset(side)` in the overworld.
- Resolve the machine block through `EntangleRegistry`/room data.
- Resolve both tiles fresh on server access; do not cache across chunks without invalidation.
- If either endpoint is missing/unloaded, return empty/no capability. No buffer fallback.

The tunnel tile itself should not own item/fluid/energy storage. It is a proxy and a lifecycle/registration anchor.

#### Direction translation

Define one helper that maps a caller's `ForgeDirection` to the endpoint's local side:

- Tunnel inside face receives a side from the adjacent pipe; forwarding to the outside endpoint uses that side.
- Machine outside face receives a side from the outside pipe; forwarding to the inside endpoint uses that side.
- `ISidedInventory`, `IFluidHandler`, CoFH energy, IC2 energy and AE2 grid sides must all use the same translation table.
- Unit tests should assert every side (including `UNKNOWN`) rather than only north/south.

#### Adapter architecture

Use a small bridge layer rather than overloading `TileEntityInterface`:

```text
TunnelLink
  -> EndpointResolver
  -> CapabilityAdapter<T>
       InventoryAdapter
       FluidAdapter
       RfAdapter
       EuAdapter
       Ae2Adapter
       ComputerCraftIntegration (optional API)
```

Each adapter should:

- Be optional-mod isolated if it imports optional APIs.
- Return safe defaults when either endpoint is missing.
- Never create a buffer or a synthetic storage object.
- Preserve `markDirty`/notifications only where the target endpoint expects them.
- Avoid recursive forwarding (mark the proxy endpoint or check the target is not the opposite proxy).

#### Capability-specific notes

**Items (`IInventory` / `ISidedInventory`)**

- Proxy size/slot/decr/set/stack-limit/validity methods.
- Proxy `getAccessibleSlotsFromSide`, `canInsertItem`, `canExtractItem` with side translation.
- Do not merge stacks or fabricate slots; target inventory semantics win.
- `markDirty` should notify the target, not a buffer.

**Forge fluids (`IFluidHandler`)**

- Proxy `fill`, `drain`, `canFill`, `canDrain`, `getTankInfo`.
- Preserve the caller side; target tank owns capacity and fluid type.
- Handle null tanks/endpoints without creating an empty tank.

**CoFH RF (`IEnergyHandler`)**

- Proxy `canConnectEnergy`, `receiveEnergy`, `extractEnergy`, `getEnergyStored`, `getMaxEnergyStored`.
- No RF buffer; the target endpoint owns the storage.
- Optional CoFH classloading must remain isolated.

**IC2 EU (`IEnergySink` / `IEnergySource`)**

- IC2 is not a capability; the tunnel/machine must participate in the IC2 energy net.
- Delegate `getDemandedEnergy`, `injectEnergy`, `getOfferedEnergy`, `drawEnergy`, tiers and accept/emit checks to the endpoint.
- Register/unregister energy tiles only while both endpoints are valid.
- Avoid source/sink recursion and duplicate energy-net nodes.
- IC2 tier must be explicit; LV is the first compatibility target.

**AE2 (`IGridHost` / `IGridNode` / `AECableType`)**

- Return the endpoint's grid node/cable type rather than creating a CM-owned node or `CMGridBlock`.
- Proxy `getGridNode`, `getCableConnectionType`, `securityBreak`.
- AE2 expects a node to have a host; the outside/inside endpoint remains the real host. The proxy must not create a second node.
- Test cable connection, node identity, chunk unload/reload and security-break behavior with AE2 installed.
- Remove AE2 shared-storage/node ownership from the tunnel path; keep any legacy interface adapter only if explicitly retained.

**ComputerCraft-Legacy**

- ComputerCraft is not a Forge capability. Its wired-network bridge API (`ComputerCraftAPI.createWiredNetworkBridge`) links the room-side and overworld-side cable nodes directly, so modem/rednet packets and remote peripherals traverse the tunnel through ComputerCraft's own graph.
- The integration lives in `integration/computercraft/ComputerCraftIntegration`, is guarded by `isModLoaded`/`Reference.CC_AVAILABLE`, and uses `@Optional.Method` plus direct `ComputerCraftAPI`/`IWiredNetworkBridge` calls so it compiles against the optional API without loading it when ComputerCraft is absent.
- No `IPeripheral` proxy or provider is registered; once the cable graphs are bridged, ComputerCraft discovers peripherals and routes packets itself.

**Other optional mods**

OpenComputers, Project Red, Mekanism gas, Botania, Thaumcraft and PneumaticCraft should be separate adapters. They should not block the core proxying architecture.

#### Lifecycle and safety

- Remove buffers and hopping modes from the tunnel path entirely.
- Tunnel placement adds the link; tunnel removal removes it and notifies both sides.
- Reject a second tunnel on a face before changing the world.
- On chunk unload, drop endpoint references; no stale tile access.
- Notify adjacent pipes/cables when a tunnel is added/removed or endpoints change.
- Do not proxy client-side calls; capability queries are server-side.
- Prevent loops when inside and outside endpoints are themselves proxies.

#### Testing strategy

- Fake `IInventory`, `IFluidHandler`, `IEnergyHandler` endpoints.
- Assert insert/extract in both directions and every side.
- Assert no `SharedStorageHandler` entries are created for tunnel faces.
- Assert duplicate tunnel placement is rejected.
- Assert removal clears the link and stops proxying.
- Assert missing/unloaded endpoints return safe defaults.
- Optional integration tests gated by `Loader.isModLoaded`.
- In-game tests with real AE2/IC2/Thermal Dynamics after the unit/game-test layer is stable.

#### Implementation phases

1. **Link model and tool:** remove preset interfaces, one tunnel per face, link persistence, removal, notifications.
2. **Item proxy:** tunnel/inside and machine/outside `IInventory` delegation.
3. **Fluid/RF/EU proxies:** one adapter at a time, with side tests.
4. **AE2 proxy:** grid-node/cable-type passthrough.
5. **ComputerCraft API audit and adapter.**
6. **Optional-mod adapters and removal of legacy interface/buffer code.**

#### Implementation status

- **Complete:** one-tunnel-per-face persistence in `MachineSaveData`, duplicate rejection in `TunnelTools`, and link cleanup on tunnel removal or room deletion.
- **Complete:** newly generated rooms are plain inner walls; they no longer contain the six preset interface blocks or interface tile entities.
- **Complete:** direct item passthrough on wall tunnels and compact-machine faces. Both sides resolve the same wall link; machine faces use encoded sided slots so pipes reach the full adjacent inside inventory. Existing tunnels without persisted links are backfilled by scanning the room wall. No item buffer or item hopping is used on this path.
- **Complete:** Thermal Dynamics item-duct compatibility. Ducts are not `IInventory`; they are exposed as a one-slot insertion endpoint through `IItemDuct`, and tunnel/machine faces keep a discoverable slot so duct caches connect before the opposite endpoint exists. EnderIO item conduits use the same `IItemDuct` surface. BuildCraft item pipes use `IPipeTile`/`IInjectable` and have a separate optional insertion adapter.
- **Complete:** legacy preset interfaces are removed when an existing room is next initialized or teleported into. Their item contents are dropped in the room first.
- **Complete:** direct Forge fluid passthrough on wall tunnels and machine faces. `IFluidHandler` access resolves the same wall link, and tunnel/machine fluid hopping is bypassed on that path.
- **Complete:** direct RF passthrough on wall tunnels and machine faces. `IEnergyHandler` access resolves the same wall link, including stored/capacity queries. Legacy machine/tunnel RF buffers are no longer used or displayed in the GUI.
- **Complete:** direct EU passthrough on wall tunnels and machine faces. `IEnergySink` and `IEnergySource` methods resolve the same wall link, including demand, offer, tier and transfer operations. Cable-to-cable links use directional EU handoffs because IC2 cables expose no endpoint injection API; energy received from the outside is offered only to the inside and vice versa, avoiding same-grid recirculation. The machine face resolves either direction reported by the IC2 energy net.
- **Complete:** EnderIO power conduits use `IEnergyHandler`; BuildCraft kinesis pipes use a dedicated power-transport sink adapter because conductive pipe tiles expose an empty `IEnergyHandler` facade. Both use the same direct RF route.
- **Complete:** legacy interface blocks, decorative/creative variants, interface item, recipes, GUI, hopping-mode network/UI, preset-interface migration, and item/fluid/RF/EU shared buffers removed. Tunnels are standalone tiles. The gas storage path was removed with the direct Mekanism adapter, and the Thaumcraft auto-transfer storage was removed with the direct essentia adapter.
- **Complete:** AE2 tunnel grid nodes are back on the standalone tunnel, using the existing `AESharedStorage`/`CMGridBlock` bridge to the matching machine face. Grid nodes are world-accessible so adjacent smart cables connect, all machine faces share one grid, and pending bridge links retry as nodes appear.
- **Automated tunnel coverage:** all six wall faces, tunnel/machine side translation, item/fluid/RF/EU direct endpoints, IC2 cable handoff, AE2 node/cable/controller-chest bridge, AE2 node cleanup, Thermal Dynamics item-duct connection, BuildCraft item/fluid/power pipe endpoints, and link persistence/removal. Remaining gaps are EnderIO in-game coverage, full BuildCraft transfer loops, chunk-unload/reload, multiple machines, and optional adapters not yet implemented.
- **Complete:** redstone is part of the universal tunnel. The separate redstone tunnel block, tile, tool, recipe, item, and legacy link format are removed. Input/output mode is toggled on the universal tunnel and the machine face reads the same room-face link.
- **Complete:** ComputerCraft wired-network passthrough through the optional `ComputerCraftAPI.createWiredNetworkBridge`/`IWiredNetworkBridge` API in `integration/computercraft/ComputerCraftIntegration`, guarded by `Reference.CC_AVAILABLE` (`isModLoaded`) and `@Optional.Method`. Each tunnel reconciles one edge-transitive bridge between its room-side neighbor tile and the overworld machine-face neighbor tile when both integration gates are enabled. Bridges are recreated after unload/reload and detached on tunnel removal, chunk unload, invalidation, and room removal. No peripheral provider is registered; ComputerCraft discovers remote peripherals through its own linked cable graphs.
- **Complete:** Quantum Entangler and multi-machine rooms removed. One Compact Machine per room is enforced; the room-to-machine registry remains as an internal single-position lookup.
- **Complete:** direct Mekanism gas passthrough on wall tunnels and machine faces through `IGasHandler`, with no shared gas buffer and a Mekanism-gated game test.
- **Complete:** machine GUI cleanup. Removed the six legacy side-buffer slots, fluid/gas/RF/aspect gauges, and related container sync; the GUI now exposes only the player inventory plus machine controls.
- **Complete:** direct Botania mana passthrough via `IManaPool` on tunnels and machine faces, with the shared mana buffer removed and Botania-gated game coverage.
- **Complete:** direct ProjectRed bundled-redstone passthrough via `IBundledTile` on tunnels and machine faces, with the shared bundled-redstone buffer removed and ProjectRed-gated game coverage.
- **Complete:** direct PneumaticCraft air passthrough via `ISidedPneumaticMachine`/`IAirHandler` on tunnels and machine faces, with the shared air-handler buffer removed and PneumaticCraft-gated game coverage.
- **Complete:** direct Thaumcraft essentia passthrough via `IEssentiaTransport` on tunnels and machine faces, with the shared essentia buffer removed. Thaumcraft and Baubles are dev runtime dependencies, and Thaumcraft-gated game coverage exercises add/take/suction/side routing in-game.
- **Next:** the remaining optional-mod adapter, OpenComputers; it needs the same network-level design spike.

#### Open decisions

- Multi-machine rooms: restrict to one machine, or map one link per machine.
- Whether the machine block GUI should lose side-buffer slots entirely (recommended: yes).
- Legacy interface blocks: **removed** from the registry, recipes, assets, and GUI. No migration-only block path remains.
- How to represent a face link in saved data without a schema/version bump.

### Recommended order

1. **Passthrough tunnels** � start with the link model and item proxy, then fluids, RF, EU, AE2 and ComputerCraft.
2. **Clone-world preview renderer** � only if the lightweight preview is no longer sufficient; treat it as a dedicated renderer project.
3. **Sounds/particles** � small independent polish.
4. **Schemas and field projector** � deferred unless a concrete admin/gameplay use case appears.
5. **Room upgrades/dynamic rooms and Compact Sky** � not planned.
