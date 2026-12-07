# Manual In-Game Testing

**Last updated:** optional CoFH batch (`1f021737`)
**Purpose:** track only checks that are not covered by `check`, `gameTestServer`, or `gameTestClient`.

Automated status for this revision:

- `gameTestServer`: 118/118
- `gameTestClient`: 67/67
- `./gradlew check`: passing

Rewrite this file for the next batch after the pending checks are validated.

## How to test

1. Run `./gradlew runClient`.
2. Use a disposable test world or back up the save first.
3. Use creative mode unless a test says otherwise.
4. Mark each box `[x]` and add notes for failures or version-specific behavior.

---

## Pending for this batch

### 1. PSD guide

**Setup:** Hold the Personal Shrinking Device outside the machine dimension.

- [ ] Right-click the PSD; the paged guide opens.
- [ ] Next/Prev buttons and left/right arrow keys change pages.
- [ ] Close returns to the game.
- [ ] Right-click a Compact Machine with the PSD; it still enters the room and does **not** open the guide.
- [ ] Check the guide at the user's large GUI scale for text/button overlap.
- [ ] Confirm the PSD tooltip mentions the guide outside machines.

### 2. Water vaporisation

**Setup:** Set `doesWaterVaporize=false`, then `true`, in `config/CompactMachines.cfg`.

- [ ] With `false`, water can be placed normally inside a machine room.
- [ ] With `true`, a water bucket vaporises with the fizz effect.
- [ ] Check whether faster Nether-style lava flow is acceptable when the option is enabled.
- [ ] Confirm existing rooms and non-water blocks are unaffected.

### 3. Room spawning

**Setup:** Set `spawnRate=20`, `allowHostileSpawns=true`, `allowPeacefulSpawns=true`.

- [ ] Mobs spawn inside the room within a reasonable time.
- [ ] Spawning respects the room entity cap.
- [ ] Hostile spawning is suppressed while the player is inside the room.
- [ ] Setting both spawn flags to `false` stops natural spawning.
- [ ] Check performance with several rooms/players loaded.

### 4. Tunnel wall ports

**Setup:** Craft/use the Tunnel Tool; have a Compact Machine room with an interface and an inner wall.

- [ ] Right-click an interface with the Tunnel Tool; it is rejected and remains an interface.
- [ ] Right-click an inner wall block on a room boundary; it becomes a tunnel with the correct room/side.
- [ ] Sneak-right-click a tunnel with the Tunnel Tool to remove it.
- [ ] Removing an interface tunnel restores the interface; removing a wall tunnel restores the inner wall.
- [ ] A normal right-click on a tunnel with the Tunnel Tool does not remove it.
- [ ] The tunnel has no GUI and directly proxies items, fluids, RF, and EU to the matching machine face.
- [ ] The tunnel survives save/load with the same room and side.
- [ ] A tunnel cannot be placed on a non-room block.
- [ ] Check tunnel texture/model and tool tooltip.
- [ ] Test with AE2/OC/PR/Botania/Thaumcraft/PneumaticCraft when available.

### 4b. Redstone tunnels

**Setup:** Craft a Redstone Tunnel Tool; have a room wall with an outside redstone source and an inside redstone consumer.

- [ ] Place a redstone tunnel on a room wall; it cannot be placed on an interface or an existing redstone tunnel for the same face.
- [ ] In input mode, redstone power outside the machine is emitted inside the room.
- [ ] Right-click the tunnel to switch to output mode; redstone power inside the room is emitted on the matching outside machine face.
- [ ] Toggling input/output updates both sides without needing to leave the room.
- [ ] Only one redstone tunnel can be mapped to a given face.
- [ ] Sneak-right-click with the Redstone Tunnel Tool removes it and restores the wall.
- [ ] The redstone tunnel survives save/load with its room, side and input/output mode.

### 4c. Machine preview

**Setup:** Open a Compact Machine block's GUI from the overworld, then place or change blocks inside the room.

- [ ] Opening the machine GUI requests a preview automatically.
- [ ] The preview shows a top-down map of the room's visible block surfaces.
- [ ] The Preview button refreshes the snapshot after changing the room.
- [ ] The preview auto-refreshes while open, with height shading on the top-down tiles.
- [ ] Scrolling changes the displayed Y layer and updates the layer label.
- [ ] Hovering a preview tile highlights it and shows the block name and layer.
- [ ] Tile entities and entities appear as markers on their layer and are named in the tooltip.
- [ ] The Iso View button shows a height-shaded isometric surface; Top View returns to the layer map.
- [ ] Entering Iso View enables X-Ray by default; X-Ray Off returns to the opaque surface.
- [ ] X-Ray hides plain room wall/floor blocks so actual contents are readable.
- [ ] Isometric blocks show top and side faces with height/depth.
- [ ] An empty room shows the floor/basic layout without crashing.
- [ ] A locked room without access shows the no-preview message.
- [ ] The preview does not interfere with the side-buffer slots or tooltips.

### 5. Spatial-grid migration

**Setup:** Use a copy of an existing world with rooms created before the spatial-grid change.

- [ ] Existing rooms load at their old positions and remain enterable.
- [ ] Existing interfaces, teleporting, chunk loading and spawn points still work.
- [ ] Create several new rooms; they do not overlap existing rooms.
- [ ] Remove a room and create another; the freed grid slot is reused.
- [ ] Multiplayer client sees newly created rooms in the correct positions.
- [ ] NBT/save reload preserves the new positions.

### 6. Access screen and `/compactmachines view`

- [ ] `/compactmachines view <id>` opens the Access screen for an owner/operator.
- [ ] A non-owner/non-operator is rejected.
- [ ] The screen still supports lock/unlock and allowlist add/remove.
- [ ] Access changes are reflected by entry/break/teleport checks.

### 7. CoFH Core absent/present

- [ ] Remove CoFH Core from the runtime `mods` folder; the game boots and a machine can be placed/entered.
- [ ] The machine GUI opens without an RF crash and reports no legacy RF buffer.
- [ ] Item, fluid, gas, AE2/OC/PR/Botania/Thaumcraft/PneumaticCraft paths still work without CoFH.
- [ ] Add CoFH Core back; RF buffers and energy hopping work again.

### 7b. IC2 EU path

- [ ] Connect an IC2 cable to the outside machine face and an IC2 sink inside the room.
- [ ] In Auto mode, EU flows in/out according to the source side.
- [ ] Import/Export modes force the correct direction and the EU buffer persists.
- [ ] Removing IC2 from the runtime does not prevent the game from booting.

### 8. Optional-mod runtime paths

Test with the actual mods loaded, not only compiled stubs:

- [ ] AE2: machine/interface/tunnel node teardown and reconnect after chunk reload.
- [ ] OpenComputers: node lifecycle and component access.
- [ ] PneumaticCraft: pressure connections recover after reload.
- [ ] Thaumcraft: suction and essentia import/export.
- [ ] Botania: mana buffer and hopping.
- [ ] Project Red: bundled signals through interfaces/tunnels.

---

## Previously validated

Do not re-test unless doing a regression pass:

- Machine entry/exit with PSD.
- Locked-room entry/break rejection and owner allowlist commands.
- Machine GUI Access button placement and basic access commands.
- Per-size machine names/tooltips.
- Upgraded machine pickup/placement and upgraded icon.
- Square buffer-slot textures and tooltip bounds.
- Machine initialization without optional integrations.
- Sleep rejection when respawning is disabled.
