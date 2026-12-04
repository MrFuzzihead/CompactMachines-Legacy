package org.dave.CompactMachines.machines.tools;

import java.util.List;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.WeightedRandom;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.machines.MachineSaveData;
import org.dave.CompactMachines.reference.Reference;

public final class MachineSpawner {

    private static int ticksSinceLastAttempt;

    private MachineSpawner() {}

    public static void tick() {
        if (++ticksSinceLastAttempt < ConfigurationHandler.spawnRate) {
            return;
        }
        ticksSinceLastAttempt = 0;

        if (!ConfigurationHandler.allowHostileSpawns && !ConfigurationHandler.allowPeacefulSpawns) {
            return;
        }

        MachineSaveData data = CompactMachines.instance.machineHandler;
        if (data == null) {
            return;
        }

        World world = data.getWorld();
        if (world == null || world.isRemote) {
            return;
        }

        for (int coord : data.getRoomIds()) {
            spawnInRoom(world, data, coord);
        }
    }

    private static void spawnInRoom(World world, MachineSaveData data, int coord) {
        int roomMeta = data.getRoomSize(coord);
        if (roomMeta < 0) {
            return;
        }

        int size = Reference.getBoxSize(roomMeta);
        ChunkCoordinates origin = data.getRoomOrigin(coord);
        AxisAlignedBB room = AxisAlignedBB.getBoundingBox(
            origin.posX + 1,
            41,
            origin.posZ + 1,
            origin.posX + size - 1,
            40 + size - 1,
            origin.posZ + size - 1);

        List<EntityLivingBase> living = world.getEntitiesWithinAABB(EntityLivingBase.class, room);
        if (living.size() >= Math.max(1, size / 2)) {
            return;
        }

        boolean playerInside = false;
        for (EntityLivingBase entity : living) {
            if (entity instanceof EntityPlayer) {
                playerInside = true;
                break;
            }
        }

        for (EnumCreatureType type : EnumCreatureType.values()) {
            boolean peaceful = type.getPeacefulCreature();
            if (peaceful && !ConfigurationHandler.allowPeacefulSpawns) {
                continue;
            }
            if (!peaceful && (!ConfigurationHandler.allowHostileSpawns || playerInside)) {
                continue;
            }
            if (type == EnumCreatureType.waterCreature) {
                continue;
            }

            for (int attempt = 0; attempt < 4; attempt++) {
                int x = origin.posX + 1 + world.rand.nextInt(Math.max(1, size - 1));
                int y = 41 + world.rand.nextInt(Math.max(1, size - 2));
                int z = origin.posZ + 1 + world.rand.nextInt(Math.max(1, size - 1));

                if (!world.isAirBlock(x, y, z) || !world.isAirBlock(x, y + 1, z)) {
                    continue;
                }

                BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
                List<BiomeGenBase.SpawnListEntry> spawnList = biome.getSpawnableList(type);
                if (spawnList == null || spawnList.isEmpty()) {
                    continue;
                }

                BiomeGenBase.SpawnListEntry entry = WeightedRandom.getRandomItem(world.rand, spawnList);
                if (entry == null) {
                    continue;
                }

                try {
                    EntityLiving entity = entry.entityClass.getConstructor(World.class)
                        .newInstance(world);
                    entity.setLocationAndAngles(x + 0.5D, y + 0.2D, z + 0.5D, world.rand.nextFloat() * 360.0F, 0.0F);
                    if (!entity.getCanSpawnHere() || !world.checkNoEntityCollision(entity.boundingBox)) {
                        continue;
                    }
                    entity.onSpawnWithEgg(null);
                    world.spawnEntityInWorld(entity);
                    return;
                } catch (Exception ignored) {
                    return;
                }
            }
        }
    }
}
