package com.totallyspies.submarine.math;

import java.util.List;

/**
 * Swept AABB collision against a list of boxes, run in the submarine's local frame.
 * Same rules as vanilla {@code Shapes.collide}: Y first, then the larger horizontal axis; boxes the mover
 * already overlaps are ignored so entities can always escape; optional step-up like vanilla maxUpStep.
 *
 * The mover is the entity's AABB re-expressed around its local position with the same half width. A player is
 * a 0.6 x 0.6 column, so ignoring its own rotation relative to the hull costs at most ~0.12 blocks at 45 degrees.
 */
public final class LocalCollider {
    private LocalCollider() {}

    public static final class Result {
        public final double dx, dy, dz;
        public final boolean collidedX, collidedY, collidedZ, onGround;
        Result(double dx, double dy, double dz, double wx, double wy, double wz) {
            this.dx = dx; this.dy = dy; this.dz = dz;
            this.collidedX = dx != wx; this.collidedY = dy != wy; this.collidedZ = dz != wz;
            this.onGround = collidedY && wy < 0;
        }
    }

    public static double clip(int axis, Box m, double d, List<Box> obstacles) {
        if (Math.abs(d) < Box.EPS) return 0;
        for (Box o : obstacles) {
            boolean overlapOthers = switch (axis) {
                case 0 -> m.minY < o.maxY - Box.EPS && m.maxY > o.minY + Box.EPS && m.minZ < o.maxZ - Box.EPS && m.maxZ > o.minZ + Box.EPS;
                case 1 -> m.minX < o.maxX - Box.EPS && m.maxX > o.minX + Box.EPS && m.minZ < o.maxZ - Box.EPS && m.maxZ > o.minZ + Box.EPS;
                default -> m.minX < o.maxX - Box.EPS && m.maxX > o.minX + Box.EPS && m.minY < o.maxY - Box.EPS && m.maxY > o.minY + Box.EPS;
            };
            if (!overlapOthers) continue;
            double mMin = axis == 0 ? m.minX : axis == 1 ? m.minY : m.minZ;
            double mMax = axis == 0 ? m.maxX : axis == 1 ? m.maxY : m.maxZ;
            double oMin = axis == 0 ? o.minX : axis == 1 ? o.minY : o.minZ;
            double oMax = axis == 0 ? o.maxX : axis == 1 ? o.maxY : o.maxZ;
            if (d > 0 && oMin >= mMax - Box.EPS) d = Math.min(d, oMin - mMax);
            else if (d < 0 && oMax <= mMin + Box.EPS) d = Math.max(d, oMax - mMin);
        }
        return d;
    }

    private static double[] sweep(Box m, double dx, double dy, double dz, List<Box> obs) {
        dy = clip(1, m, dy, obs); m = m.move(0, dy, 0);
        if (Math.abs(dx) >= Math.abs(dz)) {
            dx = clip(0, m, dx, obs); m = m.move(dx, 0, 0);
            dz = clip(2, m, dz, obs);
        } else {
            dz = clip(2, m, dz, obs); m = m.move(0, 0, dz);
            dx = clip(0, m, dx, obs);
        }
        return new double[]{dx, dy, dz};
    }

    public static Result collide(Box mover, double dx, double dy, double dz, List<Box> obstacles,
                                 double stepHeight, boolean wasOnGround) {
        double[] r = sweep(mover, dx, dy, dz, obstacles);
        boolean blockedH = r[0] != dx || r[2] != dz;
        boolean grounded = wasOnGround || (r[1] != dy && dy < 0);
        if (stepHeight > 0 && blockedH && grounded) {
            double up = clip(1, mover, stepHeight, obstacles);
            Box raised = mover.move(0, up, 0);
            double[] h = sweep(raised, dx, 0, dz, obstacles);
            Box moved = raised.move(h[0], 0, h[2]);
            double down = clip(1, moved, -up + Math.min(dy, 0), obstacles);
            if (h[0] * h[0] + h[2] * h[2] > r[0] * r[0] + r[2] * r[2] + 1e-9) {
                r = new double[]{h[0], up + down, h[2]};
            }
        }
        return new Result(r[0], r[1], r[2], dx, dy, dz);
    }

    /**
     * Smallest push that takes the mover out of every obstacle it overlaps (used after the hull moved or turned
     * into an entity). Pushing up is preferred for shallow overlaps so floors lift entities instead of shoving them.
     * Returns {dx, dy, dz} in the same frame as the boxes.
     */
    public static double[] depenetrate(Box mover, List<Box> obstacles, double maxUp) {
        double tx = 0, ty = 0, tz = 0;
        Box m = mover;
        for (int iter = 0; iter < 4; iter++) {
            Box hit = null;
            for (Box o : obstacles) if (m.intersects(o)) { hit = o; break; }
            if (hit == null) break;
            double up = hit.maxY - m.minY;
            double[] push;
            if (up <= maxUp) {
                push = new double[]{0, up, 0};
            } else {
                double px = hit.maxX - m.minX, nx = m.maxX - hit.minX;
                double pz = hit.maxZ - m.minZ, nz = m.maxZ - hit.minZ;
                double dn = m.maxY - hit.minY;
                double best = Math.min(Math.min(px, nx), Math.min(Math.min(pz, nz), dn));
                if (best == px) push = new double[]{px, 0, 0};
                else if (best == nx) push = new double[]{-nx, 0, 0};
                else if (best == pz) push = new double[]{0, 0, pz};
                else if (best == nz) push = new double[]{0, 0, -nz};
                else push = new double[]{0, -dn, 0};
            }
            double e = 1.0E-4;
            push[0] += Math.signum(push[0]) * e; push[1] += Math.signum(push[1]) * e; push[2] += Math.signum(push[2]) * e;
            m = m.move(push[0], push[1], push[2]);
            tx += push[0]; ty += push[1]; tz += push[2];
        }
        return new double[]{tx, ty, tz};
    }

    public static boolean anyIntersect(Box m, List<Box> obstacles) {
        for (Box o : obstacles) if (m.intersects(o)) return true;
        return false;
    }
}
