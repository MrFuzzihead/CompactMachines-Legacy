package org.dave.CompactMachines.handler;

/**
 * Immutable identity of a room-face storage entry.
 *
 * <p>
 * Replaces the old {@code "coord|side|type"} string keys used by the in-memory map. The string form is still used for
 * the on-disk NBT key so existing worlds continue to load unchanged.
 * </p>
 */
public final class StorageKey {

    public final int coord;
    public final int side;
    public final String type;

    public StorageKey(int coord, int side, String type) {
        this.coord = coord;
        this.side = side;
        this.type = type;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof StorageKey)) {
            return false;
        }

        StorageKey other = (StorageKey) object;
        return coord == other.coord && side == other.side
            && (type == null ? other.type == null : type.equals(other.type));
    }

    @Override
    public int hashCode() {
        int result = coord;
        result = 31 * result + side;
        result = 31 * result + (type == null ? 0 : type.hashCode());
        return result;
    }

    @Override
    public String toString() {
        // Preserve the legacy save-file key format.
        return coord + "|" + side + "|" + type;
    }
}
