package com.totallyspies.submarine.math;

/**
 * Rigid transform between the submarine's local frame and world space: translation plus a yaw rotation.
 * Yaw uses Minecraft's convention (degrees, 0 = facing +Z/south, 90 = facing -X/west).
 * Local +Z is the bow (the facing direction), local +X is port (the facing direction's left), +Y is up.
 * Pitch and roll are deliberately not modelled: the hull stays level, which keeps every local box
 * axis-aligned vertically and lets entity collision stay a cheap 2D rotation problem.
 */
public final class SubFrame {
    public final double x, y, z;
    public final float yaw;
    private final double cos, sin;

    public SubFrame(double x, double y, double z, float yaw) {
        this.x = x; this.y = y; this.z = z; this.yaw = yaw;
        double r = Math.toRadians(yaw);
        this.cos = Math.cos(r); this.sin = Math.sin(r);
    }

    public double cos() { return cos; }
    public double sin() { return sin; }

    // local -> world
    public double worldX(double lx, double lz) { return x + lx * cos - lz * sin; }
    public double worldY(double ly) { return y + ly; }
    public double worldZ(double lx, double lz) { return z + lx * sin + lz * cos; }

    // world -> local
    public double localX(double wx, double wz) { double dx = wx - x, dz = wz - z; return dx * cos + dz * sin; }
    public double localY(double wy) { return wy - y; }
    public double localZ(double wx, double wz) { double dx = wx - x, dz = wz - z; return -dx * sin + dz * cos; }

    /** Rotate a direction vector local -> world (returns {x, z}). */
    public double[] dirToWorld(double lx, double lz) { return new double[]{lx * cos - lz * sin, lx * sin + lz * cos}; }

    /** Rotate a direction vector world -> local (returns {x, z}). */
    public double[] dirToLocal(double wx, double wz) { return new double[]{wx * cos + wz * sin, -wx * sin + wz * cos}; }

    /** Moves a world point rigidly from this frame to {@code next}: same local coordinates, new world position. */
    public double[] carry(SubFrame next, double wx, double wy, double wz) {
        double lx = localX(wx, wz), ly = localY(wy), lz = localZ(wx, wz);
        return new double[]{next.worldX(lx, lz), next.worldY(ly), next.worldZ(lx, lz)};
    }

    /** World-space AABB enclosing a local box at this frame. */
    public Box enclosingWorldBox(Box l) {
        double cx = l.centerX(), cz = l.centerZ();
        double hx = (l.maxX - l.minX) * 0.5, hz = (l.maxZ - l.minZ) * 0.5;
        double ex = hx * Math.abs(cos) + hz * Math.abs(sin);
        double ez = hx * Math.abs(sin) + hz * Math.abs(cos);
        double wx = worldX(cx, cz), wz = worldZ(cx, cz);
        return new Box(wx - ex, y + l.minY, wz - ez, wx + ex, y + l.maxY, wz + ez);
    }

    public static float wrapDegrees(float d) {
        d %= 360.0F;
        if (d >= 180.0F) d -= 360.0F;
        if (d < -180.0F) d += 360.0F;
        return d;
    }
}
