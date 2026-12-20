package com.veinnh.core;

/** Lightweight immutable block coordinate with packed-long helpers (26 bits x/z, 12 bits y). */
public final class BlockCoord {

    public final int x, y, z;

    public BlockCoord(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public static long pack(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (long) (y & 0xFFF);
    }

    public static int unpackX(long k) {
        return (int) (k >> 38);
    }

    public static int unpackY(long k) {
        return (int) (k & 0xFFF);
    }

    public static int unpackZ(long k) {
        return (int) (k << 26 >> 38);
    }

    public static BlockCoord fromKey(long k) {
        return new BlockCoord(unpackX(k), unpackY(k), unpackZ(k));
    }

    public long key() {
        return pack(x, y, z);
    }

    public BlockCoord offset(int dx, int dy, int dz) {
        return new BlockCoord(x + dx, y + dy, z + dz);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BlockCoord)) return false;
        BlockCoord b = (BlockCoord) o;
        return x == b.x && y == b.y && z == b.z;
    }

    @Override
    public int hashCode() {
        return (y + z * 31) * 31 + x;
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ", " + z + ")";
    }
}
