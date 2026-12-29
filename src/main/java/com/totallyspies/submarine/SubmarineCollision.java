package com.totallyspies.submarine;

import com.totallyspies.submarine.math.Box;
import com.totallyspies.submarine.math.LocalCollider;
import com.totallyspies.submarine.math.LocalRay;
import com.totallyspies.submarine.math.SubFrame;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** Bridge between vanilla entity movement and the hull's local-space compound collision. Called from EntityMixin. */
public final class SubmarineCollision {
    private SubmarineCollision() {}

    /**
     * @param wanted      movement the entity asked for
     * @param worldResult movement after vanilla block/entity collision
     * @return the further clipped movement, or null if no submarine is involved
     */
    @Nullable
    public static Vec3 collide(Entity entity, Vec3 wanted, Vec3 worldResult) {
        if (entity instanceof SubmarineEntity || entity.noPhysics || entity.isSpectator()) return null;
        Level level = entity.level();
        // Players are client-authoritative for their own movement: the client clips against the hull, the server
        // only re-checks terrain (exactly what vanilla does). Clipping server-side against a hull that is a few ticks
        // ahead of the client's interpolated copy would make vanilla reject legal moves ("moved wrongly").
        if (!level.isClientSide && entity instanceof Player) return null;
        AABB bb = entity.getBoundingBox();
        List<SubmarineEntity> subs = SubmarineTracker.near(level, bb.expandTowards(worldResult), 1.0);
        if (subs.isEmpty()) return null;
        Vec3 v = worldResult;
        boolean changed = false;
        for (SubmarineEntity sub : subs) {
            SubFrame f = sub.collisionFrameFor(entity);
            double lx = f.localX(entity.getX(), entity.getZ()), lz = f.localZ(entity.getX(), entity.getZ());
            Box m = Box.feet(lx, f.localY(bb.minY), lz, bb.getXsize() / 2, bb.getYsize());
            double[] lv = f.dirToLocal(v.x, v.z);
            LocalCollider.Result r = LocalCollider.collide(m, lv[0], v.y, lv[1], sub.solidBoxes(), entity.maxUpStep(), entity.onGround());
            if (!r.collidedX && !r.collidedY && !r.collidedZ && r.dy == v.y) continue;
            Vec3 next = clipToTerrain(f, r, v, wanted);
            // Stepping up onto the hull is the one move terrain never saw. The ground stopping gravity must not cancel it,
            // blocks in the way (a low ceiling, a wall beside the steps) must.
            if (r.dy > Math.max(v.y, 0)) {
                Vec3 step = new Vec3(next.x, r.dy, next.z);
                if (wanted.y <= 0 && fitsTerrain(entity, bb, step)) next = step;
                else next = clipToTerrain(f, LocalCollider.collide(m, lv[0], v.y, lv[1], sub.solidBoxes(), 0, entity.onGround()), v, wanted);
            }
            v = next;
            changed = true;
        }
        return changed ? v : null;
    }

    /** Hull result back in world axes, never moving further on an axis that terrain already clipped. */
    private static Vec3 clipToTerrain(SubFrame f, LocalCollider.Result r, Vec3 v, Vec3 wanted) {
        double[] w = f.dirToWorld(r.dx, r.dz);
        return new Vec3(clipAxis(w[0], v.x, wanted.x), clipAxis(r.dy, v.y, wanted.y), clipAxis(w[1], v.z, wanted.z));
    }

    /** No block in the way of rising by {@code step.y} and then moving across. */
    private static boolean fitsTerrain(Entity entity, AABB bb, Vec3 step) {
        AABB from = bb.deflate(1.0E-5);
        return !entity.level().getBlockCollisions(entity, from.expandTowards(0, step.y, 0)).iterator().hasNext()
                && !entity.level().getBlockCollisions(entity, from.move(0, step.y, 0).expandTowards(step.x, 0, step.z)).iterator().hasNext();
    }

    private static double clipAxis(double proposed, double world, double wanted) {
        if (Math.abs(world - wanted) < 1.0E-7) return proposed;   // terrain didn't clip this axis
        double lo = Math.min(0, world), hi = Math.max(0, world);
        return Math.max(lo, Math.min(hi, proposed));
    }

    /** Entity is in a sealed (dry) part of any nearby hull. Called every tick for every entity, so it is cheap. */
    public static boolean isSealed(Entity e) {
        if (e instanceof SubmarineEntity) return false;
        List<SubmarineEntity> subs = SubmarineTracker.all(e.level());
        if (subs.isEmpty()) return false;
        double x = e.getX(), y = e.getY(), z = e.getZ();
        for (SubmarineEntity s : subs) {
            if (s.isRemoved()) continue;
            // Same test as getBoundingBox().inflate(0.5).contains(position()), without allocating per entity per tick.
            AABB bb = s.getBoundingBox();
            if (x < bb.minX - 0.5 || x >= bb.maxX + 0.5 || y < bb.minY - 0.5 || y >= bb.maxY + 0.5
                    || z < bb.minZ - 0.5 || z >= bb.maxZ + 0.5) continue;
            if (s.isSealedFor(e)) return true;
        }
        return false;
    }

    /** In, on or right next to a hull. The margin covers players trailing a fast hull on the server. */
    public static boolean isAtHull(Entity e) {
        for (SubmarineEntity s : SubmarineTracker.all(e.level()))
            if (!s.isRemoved() && s.getBoundingBox().inflate(1.0 + s.serverSpeed() * 8).intersects(e.getBoundingBox())) return true;
        return false;
    }

    /** Raises the rain/snow heightmap over any submarine hull so weather stops at the roof instead of falling inside. */
    public static int rainBlockHeight(Level level, int x, int z, int worldHeight) {
        List<SubmarineEntity> subs = SubmarineTracker.all(level);
        if (subs.isEmpty()) return worldHeight;
        double wx = x + 0.5, wz = z + 0.5;
        int best = worldHeight;
        for (SubmarineEntity sub : subs) {
            if (sub.isRemoved()) continue;
            AABB bb = sub.getBoundingBox();
            if (wx < bb.minX - 0.5 || wx > bb.maxX + 0.5 || wz < bb.minZ - 0.5 || wz > bb.maxZ + 0.5) continue;
            SubFrame f = sub.frame();
            double lx = f.localX(wx, wz), lz = f.localZ(wx, wz);
            double roofY = -1;
            for (Box b : sub.shape().terrain) {
                if (lx >= b.minX - 0.45 && lx <= b.maxX + 0.45 && lz >= b.minZ - 0.45 && lz <= b.maxZ + 0.45) {
                    if (b.maxY > roofY) roofY = b.maxY;
                }
            }
            if (roofY > 0) {
                int h = Mth.ceil(sub.getY() + roofY);
                if (h > best) best = h;
            }
        }
        return best;
    }

    /** Closest hull hit along a ray: any solid box (null part) or a clickable part. */
    public record Hit(SubmarineEntity sub, @Nullable HullShape.Part part, double distance, boolean solidFirst) {}

    @Nullable
    public static Hit raycast(Level level, Entity viewer, Vec3 from, Vec3 dir, double reach) {
        Hit best = null;
        AABB area = new AABB(from, from.add(dir.scale(reach))).inflate(1);
        for (SubmarineEntity sub : SubmarineTracker.near(level, area, 1)) {
            SubFrame f = sub.collisionFrameFor(viewer);
            double ox = f.localX(from.x, from.z), oy = f.localY(from.y), oz = f.localZ(from.x, from.z);
            double[] d = f.dirToLocal(dir.x, dir.z);
            double tSolid = Double.MAX_VALUE;
            for (Box b : sub.solidBoxes()) {
                if (b.contains(ox, oy, oz)) continue;
                double t = LocalRay.hit(b, ox, oy, oz, d[0], dir.y, d[1], reach);
                if (t >= 0 && t < tSolid) tSolid = t;
            }
            HullShape.Part bestPart = null; double tPart = Double.MAX_VALUE;
            for (HullShape.Part p : sub.shape().parts) {
                if (p.box().contains(ox, oy, oz)) continue;   // sitting in a chair or standing in the doorway
                double t = LocalRay.hit(p.box(), ox, oy, oz, d[0], dir.y, d[1], reach);
                if (t >= 0 && t < tPart) { tPart = t; bestPart = p; }
            }
            Hit h = null;
            if (bestPart != null && tPart <= tSolid + 0.1) h = new Hit(sub, bestPart, tPart, false);
            else if (tSolid <= reach) h = new Hit(sub, null, tSolid, true);
            if (h != null && (best == null || h.distance() < best.distance())) best = h;
        }
        return best;
    }
}
