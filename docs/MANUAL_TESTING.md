# Manual In-Game Testing

**Last updated:** tunnel block-item and documentation pass
**Purpose:** track only checks that are not covered by `check`, `gameTestServer`, or `gameTestClient`.

Automated status for this revision:

- `gameTestServer`: 304/304
- `gameTestClient`: 59/59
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

**Setup:** Craft a Tunnel item; have a Compact Machine room with an inner wall.

- [ ] Right-click an inner wall with the Tunnel item; it becomes a tunnel and the item is consumed.
- [ ] Right-click an inner wall block on a room boundary; it becomes a tunnel with the correct room/side.
- [ ] Sneak-right-click a tunnel barehanded; it is removed, restored to the wall, and returns one Tunnel item.
- [ ] Removing a tunnel restores its original wall or decorative wall block.
- [ ] A normal left-click, or a sneak-left-click while holding an item, does not remove it. Sneak-left-click barehanded also removes it.
- [ ] The tunnel has no GUI and directly proxies items, fluids, RF, and EU to the matching machine face.
- [ ] The tunnel survives save/load with the same room and side.
- [ ] A tunnel cannot be placed on a non-room block.
- [ ] Check tunnel texture/model and tool tooltip.
- [ ] Test with AE2/OC/PR/Botania/Thaumcraft/PneumaticCraft when available.

### 4b. Universal tunnel redstone

**Setup:** Place a normal universal tunnel on a room wall; have an outside redstone source and an inside redstone consumer.

- [ ] Right-click the tunnel to toggle redstone input/output mode.
- [ ] Input mode: outside redstone appears on the inside tunnel face.
- [ ] Output mode: inside redstone powers the matching outside machine face.
- [ ] Only one universal tunnel can be mapped to a given face.
- [ ] Sneak-right-click or sneak-left-click barehanded removes it and restores the wall.
- [ ] The tunnel survives save/load with its room, side and redstone mode.

### 5. Spatial-grid migration

**Setup:** Use a copy of an existing world with rooms created before the spatial-grid change.

- [ ] Existing rooms load at their old positions and remain enterable.
- [ ] Existing tunnels, teleporting, chunk loading and spawn points still work.
- [ ] Create several new rooms; they do not overlap existing rooms.
- [ ] Remove a room and create another; the freed grid slot is reused.
- [ ] Multiplayer client sees newly created rooms in the correct positions.
- [ ] NBT/save reload preserves the new positions.

### 5b. Machine renaming

- [ ] Open a machine GUI as its owner; the Machine Name field shows the current name.
- [ ] Enter a new name and click Rename; the GUI title, Waila and dropped item use the new name.
- [ ] Clearing the field restores the default machine name.
- [ ] A non-owner/non-operator cannot rename the machine.

### 6. Access screen and `/compactmachines view`

- [ ] `/compactmachines view <id>` opens the Access screen for an owner/operator.
- [ ] A non-owner/non-operator is rejected.
- [ ] The screen still supports lock/unlock and allowlist add/remove.
- [ ] Access changes are reflected by entry/break/teleport checks.

### 7. CoFH Core absent/present

- [ ] Remove CoFH Core from the runtime `mods` folder; the game boots and a machine can be placed/entered.
- [ ] The machine GUI opens without an RF crash and shows no legacy RF gauge.
- [ ] Item, fluid, gas, AE2/OC/PR/Botania/Thaumcraft/PneumaticCraft paths still work without CoFH.
- [ ] Add CoFH Core back; RF passthrough works again.

### 7b. IC2 EU path

- [ ] Connect an IC2 cable to the outside machine face and an IC2 sink inside the room.
- [ ] In Auto mode, EU flows in/out according to the source side.
- [ ] Import/Export modes force the correct direction and EU transfer persists across reload.
- [ ] Removing IC2 from the runtime does not prevent the game from booting.

### 8. Optional-mod runtime paths

Test with the actual mods loaded, not only compiled stubs:

- [ ] AE2: machine/tunnel node teardown and reconnect after chunk reload.
- [ ] OpenComputers: node lifecycle and component access.
- [ ] PneumaticCraft: pressure connections recover after reload.
- [ ] Thaumcraft: suction and essentia import/export.
- [ ] Botania: mana passthrough.
- [ ] Project Red: bundled signals through tunnels.

### 8b. ComputerCraft wired-network passthrough

**Setup:** Install ComputerCraft-Legacy from the `feat/cc-wired-network-bridge` branch alongside this build. Place a Compact Machine and tunnel; place a loaded ComputerCraft cable node (cable, wired modem with cable, or full wired modem) directly against both the room-side tunnel face and the matching overworld machine face. See `../Computercraft-Legacy/docs/CC_WIRED_NETWORK_BRIDGE_TESTING.md` for full scripts and edge cases.

- [ ] A computer on one cable network sees remote peripherals on the other side through `getNamesRemote` / `callRemote`.
- [ ] `modem.transmit` and `rednet.send` cross the tunnel with reply channel, payload, and sender identity preserved.
- [ ] `modem_message` distances add one hop per tunnel crossing (direct full modem bridge reports `3`).
- [ ] Two tunnels between the same two networks deliver one copy of each message (no duplicates/loops).
- [ ] Removing either cable or the tunnel fires remote `peripheral_detach` and stops packets; rebuilding reconnects within about one second.
- [ ] Chunk unload/reload or world reload recreates the bridge after both endpoint blocks load.
- [ ] `Integration.ComputerCraft=false` disables passthrough; removing ComputerCraft still boots normally; an older ComputerCraft build logs one warning and stays disabled.

---

## Previously validated

Do not re-test unless doing a regression pass:

- Machine entry/exit with PSD.
- Locked-room entry/break rejection and owner allowlist commands.
- Machine GUI Access button placement and basic access commands.
- Per-size machine names/tooltips.
- Upgraded machine pickup/placement and upgraded icon.
- Machine GUI layout and tunnel texture/tooltip bounds.
- Machine initialization without optional integrations.
- Sleep rejection when respawning is disabled.
