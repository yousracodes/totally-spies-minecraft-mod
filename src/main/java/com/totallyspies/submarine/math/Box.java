package com.totallyspies.submarine.math;

/** Immutable axis-aligned box. Used both in the submarine's local frame and in world space. */
public final class Box {
    public static final double EPS = 1.0E-7;
    public final double minX, minY, minZ, maxX, maxY, maxZ;

    public Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        this.minX = Math.min(minX, maxX); this.minY = Math.min(minY, maxY); this.minZ = Math.min(minZ, maxZ);
        this.maxX = Math.max(minX, maxX); this.maxY = Math.max(minY, maxY); this.maxZ = Math.max(minZ, maxZ);
    }

    public static Box of(double[] a) { return new Box(a[0], a[1], a[2], a[3], a[4], a[5]); }

    /** Box of the given half width / height whose bottom centre is at (x, y, z) - an entity's AABB. */
    public static Box feet(double x, double y, double z, double halfWidth, double height) {
        return new Box(x - halfWidth, y, z - halfWidth, x + halfWidth, y + height, z + halfWidth);
    }

    public Box move(double dx, double dy, double dz) {
        return new Box(minX + dx, minY + dy, minZ + dz, maxX + dx, maxY + dy, maxZ + dz);
    }

    public Box inflate(double d) { return new Box(minX - d, minY - d, minZ - d, maxX + d, maxY + d, maxZ + d); }

    public Box expandTowards(double dx, double dy, double dz) {
        return new Box(dx < 0 ? minX + dx : minX, dy < 0 ? minY + dy : minY, dz < 0 ? minZ + dz : minZ,
                dx > 0 ? maxX + dx : maxX, dy > 0 ? maxY + dy : maxY, dz > 0 ? maxZ + dz : maxZ);
    }

    /** Strict overlap (touching faces do not count). */
    public boolean intersects(Box o) {
        return minX < o.maxX - EPS && maxX > o.minX + EPS && minY < o.maxY - EPS && maxY > o.minY + EPS
                && minZ < o.maxZ - EPS && maxZ > o.minZ + EPS;
    }

    public boolean contains(double x, double y, double z) {
        return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    public double centerX() { return (minX + maxX) * 0.5; }
    public double centerY() { return (minY + maxY) * 0.5; }
    public double centerZ() { return (minZ + maxZ) * 0.5; }

    @Override public String toString() {
        return String.format("Box[%.3f %.3f %.3f -> %.3f %.3f %.3f]", minX, minY, minZ, maxX, maxY, maxZ);
    }
}
