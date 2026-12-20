package com.totallyspies.submarine.math;

import java.util.List;

/** Separating-axis test between yaw-rotated hull slabs and axis-aligned world boxes (block collision shapes). */
public final class ObbTerrain {
    private ObbTerrain() {}

    public static boolean intersects(Box local, SubFrame f, Box world, double skin) {
        if (f.y + local.maxY <= world.minY + skin || f.y + local.minY >= world.maxY - skin) return false;
        double cx = local.centerX(), cz = local.centerZ();
        double hx = (local.maxX - local.minX) * 0.5 - skin, hz = (local.maxZ - local.minZ) * 0.5 - skin;
        double ox = f.worldX(cx, cz), oz = f.worldZ(cx, cz);
        double c = f.cos(), s = f.sin();
        // obb axes in world space: L = (c, s) for local X, F = (-s, c) for local Z
        double wcx = world.centerX(), wcz = world.centerZ();
        double wx = (world.maxX - world.minX) * 0.5, wz = (world.maxZ - world.minZ) * 0.5;
        double dx = wcx - ox, dz = wcz - oz;
        // axis world X
        if (Math.abs(dx) >= wx + hx * Math.abs(c) + hz * Math.abs(s)) return false;
        // axis world Z
        if (Math.abs(dz) >= wz + hx * Math.abs(s) + hz * Math.abs(c)) return false;
        // axis L
        if (Math.abs(dx * c + dz * s) >= hx + wx * Math.abs(c) + wz * Math.abs(s)) return false;
        // axis F
        if (Math.abs(-dx * s + dz * c) >= hz + wx * Math.abs(s) + wz * Math.abs(c)) return false;
        return true;
    }

    public static boolean anyHit(List<Box> hull, SubFrame f, List<Box> world, double skin) {
        for (Box w : world) for (Box h : hull) if (intersects(h, f, w, skin)) return true;
        return false;
    }
}
