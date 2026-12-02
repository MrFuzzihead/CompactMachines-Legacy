package org.dave.CompactMachines.testutil;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

/**
 * A minimal concrete {@link World} for tests that only need {@code world.provider.dimensionId}. The game's real
 * worlds need a save handler and a chunk provider; this one deliberately does not, so it stays cheap and headless.
 */
public class FakeWorld extends World {

    public FakeWorld(WorldProvider provider) {
        super(
            null,
            "test",
            provider,
            new WorldSettings(0L, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
            null);
    }

    public static FakeWorld withDimension(int dimensionId) {
        WorldProvider provider = new WorldProvider() {

            @Override
            public String getDimensionName() {
                return "Test";
            }
        };
        provider.dimensionId = dimensionId;
        return new FakeWorld(provider);
    }

    @Override
    protected IChunkProvider createChunkProvider() {
        return null;
    }

    @Override
    protected int func_152379_p() {
        return 0;
    }

    @Override
    public Entity getEntityByID(int entityId) {
        return null;
    }
}
