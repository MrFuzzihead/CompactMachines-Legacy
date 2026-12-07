package org.dave.CompactMachines.machines;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ChunkCoordinates;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

/**
 * Covers the persistence format for room sizes and per-player spawn points. The world-facing half of
 * {@link MachineSaveData} is exercised by the in-game test mod.
 */
public class MachineSaveDataTest {

    private int originalCubeDistance;

    @Before
    public void rememberConfiguration() {
        originalCubeDistance = ConfigurationHandler.cubeDistance;
        ConfigurationHandler.cubeDistance = 64;
    }

    @After
    public void restoreConfiguration() {
        ConfigurationHandler.cubeDistance = originalCubeDistance;
    }

    @Test
    public void aNewStoreHasNoRoomsAndStartsAtCoordinateZero() {
        MachineSaveData data = new MachineSaveData("test");

        Assert.assertEquals(0, data.nextCoord);
        Assert.assertFalse(data.hasRoomSize(0));
        Assert.assertFalse(data.hasRoomSize(-1));
    }

    @Test
    public void aDefaultSpawnLocationIsBasedOnTheCubeCoordinate() {
        MachineSaveData data = new MachineSaveData("test");

        double[] location = data.getSpawnLocation(2);

        Assert.assertArrayEquals(new double[] { 2 * 64 + 1.5D, 42.0D, 1.5D }, location, 0.0D);
    }

    @Test
    public void aKnownRoomUsesItsCentreAsTheDefaultSpawnLocation() {
        MachineSaveData data = new MachineSaveData("test");
        data.roomSizes.put(2, 2);

        double[] location = data.getSpawnLocation(2);

        Assert.assertArrayEquals(new double[] { 2 * 64 + 0.5D + 4.0D, 42.0D, 0.5D + 4.0D }, location, 0.0D);
    }

    @Test
    public void aRecordedSpawnPointWinsOverTheDefault() {
        MachineSaveData data = new MachineSaveData("test");
        data.roomSizes.put(2, 2);
        data.spawnPoints.put(2, new double[] { 10.0D, 41.0D, 10.0D, 90.0D, -5.0D });

        double[] location = data.getSpawnLocation(2);

        Assert.assertArrayEquals(new double[] { 10.0D, 41.0D, 10.0D, 90.0D, -5.0D }, location, 0.0D);
    }

    @Test
    public void anUnknownRoomSizeIsMinusOne() {
        MachineSaveData data = new MachineSaveData("test");
        Assert.assertEquals(-1, data.getRoomSize(12345));
    }

    @Test
    public void readingRepairsANextCoordinateThatWouldCollide() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("nextMachineCoord", 0);
        NBTTagList rooms = new NBTTagList();
        NBTTagCompound room = new NBTTagCompound();
        room.setInteger("coords", 9);
        room.setInteger("size", 2);
        rooms.appendTag(room);
        tag.setTag("roomsizes", rooms);

        MachineSaveData data = new MachineSaveData("test");
        data.readFromNBT(tag);

        Assert.assertEquals(10, data.nextCoord);
    }

    @Test
    public void tunnelLinksRoundTripAndAreDroppedWithTheirRoom() {
        MachineSaveData original = new MachineSaveData("test");
        original.roomSizes.put(3, 2);
        original.setTunnel(3, 2, 10, 41, 20);
        original.setTunnel(3, 3, 10, 41, 21);

        Assert.assertNotNull(original.getTunnel(3, 2));
        Assert.assertEquals(20, original.getTunnel(3, 2).posZ);
        Assert.assertEquals(21, original.getTunnel(3, 3).posZ);

        NBTTagCompound tag = new NBTTagCompound();
        original.writeToNBT(tag);
        MachineSaveData restored = new MachineSaveData("test");
        restored.readFromNBT(tag);

        Assert.assertNotNull(restored.getTunnel(3, 2));
        Assert.assertEquals(10, restored.getTunnel(3, 2).posX);
        Assert.assertEquals(41, restored.getTunnel(3, 2).posY);
        Assert.assertEquals(20, restored.getTunnel(3, 2).posZ);
        Assert.assertEquals(21, restored.getTunnel(3, 3).posZ);

        restored.removeRoom(3);
        Assert.assertNull(restored.getTunnel(3, 2));
        Assert.assertNull(restored.getTunnel(3, 3));
    }

    @Test
    public void legacyRedstoneTunnelLinksMigrateIntoTheUniversalTunnelMap() {
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagList tunnels = new NBTTagList();
        NBTTagCompound tunnel = new NBTTagCompound();
        tunnel.setInteger("coords", 3);
        tunnel.setInteger("side", 4);
        tunnel.setInteger("x", 10);
        tunnel.setInteger("y", 41);
        tunnel.setInteger("z", 20);
        tunnels.appendTag(tunnel);
        tag.setTag("redstonetunnels", tunnels);

        MachineSaveData data = new MachineSaveData("test");
        data.readFromNBT(tag);

        Assert.assertNotNull(data.getTunnel(3, 4));
        Assert.assertEquals(10, data.getTunnel(3, 4).posX);
        Assert.assertEquals(20, data.getTunnel(3, 4).posZ);
    }

    @Test
    public void removingARoomAlsoDropsItsSpawnPoint() {
        MachineSaveData data = new MachineSaveData("test");
        data.roomSizes.put(3, 2);
        data.spawnPoints.put(3, new double[] { 1.0D, 42.0D, 1.0D });

        data.removeRoom(3);

        Assert.assertFalse(data.hasRoomSize(3));
        Assert.assertFalse(data.spawnPoints.containsKey(3));
    }

    @Test
    public void nbtRoundTripsRoomSizesAndSpawnPoints() {
        MachineSaveData original = new MachineSaveData("test");
        original.nextCoord = 9;
        original.roomSizes.put(3, 2);
        original.roomSizes.put(7, 5);
        original.spawnPoints.put(3, new double[] { 1.5D, 42.0D, 1.5D, 90.0D, 12.0D });
        original.spawnPoints.put(7, new double[] { 2.5D, 43.0D, 2.5D, -45.0D, -12.0D });

        NBTTagCompound tag = new NBTTagCompound();
        original.writeToNBT(tag);

        MachineSaveData restored = new MachineSaveData("test");
        restored.readFromNBT(tag);

        Assert.assertEquals(9, restored.nextCoord);
        Assert.assertTrue(restored.hasRoomSize(3));
        Assert.assertEquals(2, restored.getRoomSize(3));
        Assert.assertTrue(restored.hasRoomSize(7));
        Assert.assertEquals(5, restored.getRoomSize(7));
        Assert.assertArrayEquals(new double[] { 1.5D, 42.0D, 1.5D, 90.0D, 12.0D }, restored.getSpawnLocation(3), 0.0D);
        Assert
            .assertArrayEquals(new double[] { 2.5D, 43.0D, 2.5D, -45.0D, -12.0D }, restored.getSpawnLocation(7), 0.0D);
    }

    @Test
    public void readingAnOldTagWithoutListsKeepsExistingData() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("nextMachineCoord", 4);

        MachineSaveData data = new MachineSaveData("test");
        data.roomSizes.put(1, 1);
        data.spawnPoints.put(1, new double[] { 1.0D, 42.0D, 1.0D });

        data.readFromNBT(tag);

        Assert.assertEquals(4, data.nextCoord);
        // readFromNBT only clears a list when the corresponding tag is present.
        Assert.assertTrue(data.hasRoomSize(1));
        Assert.assertEquals(1, data.getRoomSize(1));
    }

    @Test
    public void writingUsesTheDocumentedTags() {
        MachineSaveData data = new MachineSaveData("test");
        data.nextCoord = 3;
        data.roomSizes.put(1, 4);
        data.spawnPoints.put(1, new double[] { 1.0D, 42.0D, 1.0D, 0.0D, 0.0D });

        NBTTagCompound tag = new NBTTagCompound();
        data.writeToNBT(tag);

        Assert.assertEquals(3, tag.getInteger("nextMachineCoord"));
        Assert.assertEquals(
            1,
            tag.getTagList("roomsizes", 10)
                .tagCount());
        Assert.assertEquals(
            1,
            tag.getTagList("spawnpoints", 10)
                .tagCount());

        NBTTagCompound room = tag.getTagList("roomsizes", 10)
            .getCompoundTagAt(0);
        Assert.assertEquals(1, room.getInteger("coords"));
        Assert.assertEquals(4, room.getInteger("size"));

        NBTTagCompound spawn = tag.getTagList("spawnpoints", 10)
            .getCompoundTagAt(0);
        Assert.assertEquals(1, spawn.getInteger("coords"));
        Assert.assertEquals(1.0D, spawn.getDouble("x"), 0.0D);
        Assert.assertEquals(42.0D, spawn.getDouble("y"), 0.0D);
        Assert.assertEquals(1.0D, spawn.getDouble("z"), 0.0D);
    }

    @Test
    public void setCoordSpawnpointRecordsAPlayerInsideAKnownRoom() {
        MachineSaveData data = new MachineSaveData("test");
        data.roomSizes.put(2, 2);

        EntityPlayerMP player = Mockito.mock(EntityPlayerMP.class);
        player.posX = 2 * 64 + 2.5D;
        player.posY = 42.5D;
        player.posZ = 2.5D;
        player.rotationYaw = 90.0F;
        player.rotationPitch = 10.0F;
        NBTTagCompound entityData = new NBTTagCompound();
        NBTTagList history = new NBTTagList();
        NBTTagCompound entry = new NBTTagCompound();
        entry.setInteger("coord", 2);
        history.appendTag(entry);
        entityData.setTag("coordHistory", history);
        Mockito.when(player.getEntityData())
            .thenReturn(entityData);

        data.setCoordSpawnpoint(player);

        double[] location = data.getSpawnLocation(2);
        Assert.assertEquals(5, location.length);
        Assert.assertEquals(player.posX, location[0], 0.0D);
        Assert.assertEquals(player.posY, location[1], 0.0D);
        Assert.assertEquals(player.posZ, location[2], 0.0D);
        Assert.assertEquals(player.rotationYaw, location[3], 0.0D);
        Assert.assertEquals(player.rotationPitch, location[4], 0.0D);
    }

    @Test
    public void setCoordSpawnpointIgnoresAnUnknownRoom() {
        MachineSaveData data = new MachineSaveData("test");

        EntityPlayerMP player = Mockito.mock(EntityPlayerMP.class);
        NBTTagCompound entityData = new NBTTagCompound();
        NBTTagList history = new NBTTagList();
        NBTTagCompound entry = new NBTTagCompound();
        entry.setInteger("coord", 2);
        history.appendTag(entry);
        entityData.setTag("coordHistory", history);
        Mockito.when(player.getEntityData())
            .thenReturn(entityData);

        data.setCoordSpawnpoint(player);

        Assert.assertFalse(data.spawnPoints.containsKey(2));
    }

    @Test
    public void setCoordSpawnpointIgnoresAPlayerOutsideTheRoom() {
        MachineSaveData data = new MachineSaveData("test");
        data.roomSizes.put(2, 2);

        EntityPlayerMP player = Mockito.mock(EntityPlayerMP.class);
        player.posX = 0.0D;
        player.posY = 42.0D;
        player.posZ = 0.0D;
        NBTTagCompound entityData = new NBTTagCompound();
        NBTTagList history = new NBTTagList();
        NBTTagCompound entry = new NBTTagCompound();
        entry.setInteger("coord", 2);
        history.appendTag(entry);
        entityData.setTag("coordHistory", history);
        Mockito.when(player.getEntityData())
            .thenReturn(entityData);

        data.setCoordSpawnpoint(player);

        Assert.assertFalse(data.spawnPoints.containsKey(2));
    }

    @Test
    public void anUnlockedOrUnownedRoomIsAccessible() {
        MachineSaveData data = new MachineSaveData("test");
        data.roomSizes.put(1, 2);

        EntityPlayer player = Mockito.mock(EntityPlayer.class);
        Mockito.when(player.getUniqueID())
            .thenReturn(UUID.randomUUID());

        Assert.assertTrue(data.canAccess(1, player));
    }

    @Test
    public void aLockedRoomOnlyAllowsItsOwnerAndAllowlist() {
        MachineSaveData data = new MachineSaveData("test");
        data.roomSizes.put(1, 2);

        UUID ownerId = UUID.randomUUID();
        UUID guestId = UUID.randomUUID();
        EntityPlayer owner = Mockito.mock(EntityPlayer.class);
        EntityPlayer guest = Mockito.mock(EntityPlayer.class);
        Mockito.when(owner.getUniqueID())
            .thenReturn(ownerId);
        Mockito.when(owner.getCommandSenderName())
            .thenReturn("Owner");
        Mockito.when(guest.getUniqueID())
            .thenReturn(guestId);

        data.setRoomOwnerIfAbsent(1, owner);
        data.setLocked(1, true);

        Assert.assertTrue(data.canAccess(1, owner));
        Assert.assertFalse(data.canAccess(1, guest));

        data.addAllowlist(1, guestId, "Guest");
        Assert.assertTrue(data.canAccess(1, guest));

        data.removeAllowlist(1, guestId);
        Assert.assertFalse(data.canAccess(1, guest));
    }

    @Test
    public void accessDataRoundTripsAndRemovalClearsIt() {
        MachineSaveData original = new MachineSaveData("test");
        original.nextCoord = 2;
        original.roomSizes.put(1, 2);

        UUID ownerId = UUID.randomUUID();
        UUID guestId = UUID.randomUUID();
        EntityPlayer owner = Mockito.mock(EntityPlayer.class);
        Mockito.when(owner.getUniqueID())
            .thenReturn(ownerId);
        Mockito.when(owner.getCommandSenderName())
            .thenReturn("Owner");
        original.setRoomOwnerIfAbsent(1, owner);
        original.setLocked(1, true);
        original.addAllowlist(1, guestId, "Guest");

        NBTTagCompound tag = new NBTTagCompound();
        original.writeToNBT(tag);

        MachineSaveData restored = new MachineSaveData("test");
        restored.readFromNBT(tag);

        Assert.assertEquals(ownerId, restored.getRoomOwner(1));
        Assert.assertEquals("Owner", restored.getRoomOwnerName(1));
        Assert.assertTrue(restored.isLocked(1));
        Assert.assertEquals(
            "Guest",
            restored.getAllowlist(1)
                .get(guestId));

        restored.removeRoom(1);
        Assert.assertNull(restored.getRoomOwner(1));
        Assert.assertFalse(restored.isLocked(1));
        Assert.assertTrue(
            restored.getAllowlist(1)
                .isEmpty());
    }

    @Test
    public void roomPositionsResolveFromTheMachineDimension() {
        MachineSaveData data = new MachineSaveData("test");
        data.roomSizes.put(2, 2);

        Assert.assertEquals(2 * 64, data.getRoomOrigin(2).posX);
        Assert.assertEquals(40, data.getRoomOrigin(2).posY);
        Assert.assertEquals(0, data.getRoomOrigin(2).posZ);
        Assert.assertEquals(2, data.getRoomIdAt(2 * 64 + 4, 44, 4));
        Assert.assertEquals(-1, data.getRoomIdAt(0, 44, 4));
    }

    @Test
    public void bedLocationsRoundTripAndRemovalClearsThem() {
        MachineSaveData data = new MachineSaveData("test");
        data.roomSizes.put(2, 2);

        EntityPlayer player = Mockito.mock(EntityPlayer.class);
        UUID playerId = UUID.randomUUID();
        Mockito.when(player.getUniqueID())
            .thenReturn(playerId);
        NBTTagCompound entityData = new NBTTagCompound();
        NBTTagList history = new NBTTagList();
        NBTTagCompound entry = new NBTTagCompound();
        entry.setInteger("coord", 2);
        history.appendTag(entry);
        entityData.setTag("coordHistory", history);
        Mockito.when(player.getEntityData())
            .thenReturn(entityData);

        data.setBedLocation(player);
        Assert.assertEquals(2, data.getBedLocation(player));

        NBTTagCompound tag = new NBTTagCompound();
        data.writeToNBT(tag);
        MachineSaveData restored = new MachineSaveData("test");
        restored.readFromNBT(tag);
        Assert.assertEquals(2, restored.getBedLocation(player));

        restored.removeRoom(2);
        Assert.assertEquals(-1, restored.getBedLocation(player));
    }

    @Test
    public void roomPositionsCanDifferFromTheLegacyLayout() {
        MachineSaveData data = new MachineSaveData("test");
        data.roomSizes.put(1, 2);
        data.roomPositions.put(1, new ChunkCoordinates(1000, 40, 50));

        Assert.assertEquals(1000, data.getRoomOrigin(1).posX);
        Assert.assertEquals(1, data.getRoomIdAt(1004, 44, 54));
        Assert.assertEquals(-1, data.getRoomIdAt(1 * 64 + 4, 44, 4));

        NBTTagCompound tag = new NBTTagCompound();
        data.writeToNBT(tag);
        MachineSaveData restored = new MachineSaveData("test");
        restored.readFromNBT(tag);
        Assert.assertEquals(1000, restored.getRoomOrigin(1).posX);
        Assert.assertEquals(50, restored.getRoomOrigin(1).posZ);
    }

    @Test
    public void clientRoomPositionsAndSizesResolveRooms() {
        java.util.Map<Integer, ChunkCoordinates> positions = new java.util.HashMap<Integer, ChunkCoordinates>();
        positions.put(7, new ChunkCoordinates(2000, 40, 0));
        java.util.Map<Integer, Integer> sizes = new java.util.HashMap<Integer, Integer>();
        sizes.put(7, 2);
        MachineSaveData.setClientRoomPositions(positions, sizes);

        Assert.assertEquals(2000, MachineSaveData.getClientRoomOrigin(7).posX);
        Assert.assertEquals(7, MachineSaveData.getClientRoomIdAt(2004, 44, 4));
    }

    @Test
    public void roomPositionsReuseFreedGridSlots() {
        MachineSaveData data = new MachineSaveData("test");
        data.roomPositions.put(1, new ChunkCoordinates(0, 40, 0));
        data.roomPositions.put(2, new ChunkCoordinates(64, 40, 0));

        Assert.assertEquals(128, data.allocateRoomPosition().posX);

        data.roomPositions.remove(1);
        Assert.assertEquals(0, data.allocateRoomPosition().posX);
    }

}
