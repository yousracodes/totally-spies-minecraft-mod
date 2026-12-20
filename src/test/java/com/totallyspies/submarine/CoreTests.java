package com.totallyspies.submarine;

import com.totallyspies.submarine.math.*;

import java.util.*;

/**
 * Tests for the Minecraft-independent core (no Forge needed):
 *   javac -d build/coretest $(find src/main/java/com/totallyspies/submarine/math -name '*.java') \
 *         src/main/java/com/totallyspies/submarine/SubmarineGeometry.java src/test/java/com/totallyspies/submarine/CoreTests.java
 *   java -cp build/coretest com.totallyspies.submarine.CoreTests
 */
public final class CoreTests {
    static int passed, failed;

    static void check(boolean ok, String name) {
        if (ok) passed++; else { failed++; System.out.println("FAIL: " + name); }
    }

    static boolean near(double a, double b, double eps) { return Math.abs(a - b) <= eps; }

    static List<Box> boxes(double[][] a) { List<Box> l = new ArrayList<>(); for (double[] b : a) l.add(Box.of(b)); return l; }

    static List<Box> solids(boolean hatchClosed, boolean doorClosed) {
        List<Box> l = boxes(SubmarineGeometry.SOLID);
        if (hatchClosed) l.addAll(boxes(SubmarineGeometry.HATCH_OUTER));
        if (doorClosed) l.addAll(boxes(SubmarineGeometry.DOOR_INNER));
        return l;
    }

    public static void main(String[] args) {
        frames(); collider(); obb(); geometryWalkability(); movingPlatform(); airlock(); physics(); ray();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    static void frames() {
        SubFrame f0 = new SubFrame(10, 64, -3, 0);
        check(near(f0.worldX(1, 2), 11, 1e-9) && near(f0.worldZ(1, 2), -1, 1e-9), "yaw 0 is identity rotation");
        SubFrame f90 = new SubFrame(0, 0, 0, 90);
        check(near(f90.worldX(0, 1), -1, 1e-9) && near(f90.worldZ(0, 1), 0, 1e-9), "yaw 90: bow (+Z local) faces -X (west)");
        check(near(f90.worldX(1, 0), 0, 1e-9) && near(f90.worldZ(1, 0), 1, 1e-9), "yaw 90: port (+X local) faces +Z (south), the facing's left");
        SubFrame f = new SubFrame(3.2, 70, 8.1, 37.5F);
        double wx = f.worldX(1.3, -2.2), wz = f.worldZ(1.3, -2.2);
        check(near(f.localX(wx, wz), 1.3, 1e-9) && near(f.localZ(wx, wz), -2.2, 1e-9), "local/world round trip");
        SubFrame g = new SubFrame(4.0, 70.1, 8.5, 40F);
        double[] p = f.carry(g, wx, 71, wz);
        check(near(g.localX(p[0], p[2]), 1.3, 1e-9) && near(g.localZ(p[0], p[2]), -2.2, 1e-9) && near(g.localY(p[1]), 1.0, 1e-9),
                "carry keeps local coordinates");
    }

    static void collider() {
        List<Box> floor = List.of(new Box(-5, 0, -5, 5, 1, 5), new Box(2, 1, -5, 3, 4, 5), new Box(-2, 1, -1, -1, 1.5, 1));
        Box player = Box.feet(0, 1.2, 0, 0.3, 1.8);
        LocalCollider.Result r = LocalCollider.collide(player, 0, -0.5, 0, floor, 0.6, false);
        check(near(r.dy, -0.2, 1e-6) && r.onGround, "falls onto floor and lands");
        Box standing = Box.feet(0, 1, 0, 0.3, 1.8);
        r = LocalCollider.collide(standing, 3, 0, 0, floor, 0.6, true);
        check(near(r.dx, 1.7, 1e-6) && r.collidedX, "walking into wall stops at wall");
        r = LocalCollider.collide(standing, -1.5, 0, 0, floor, 0.6, true);
        check(near(r.dx, -1.5, 1e-6) && near(r.dy, 0.5, 1e-6), "steps up a half-block ledge");
        Box inside = Box.feet(2.2, 1, 0, 0.3, 1.8);
        double[] push = LocalCollider.depenetrate(inside, floor, 0.6);
        Box out = inside.move(push[0], push[1], push[2]);
        check(!LocalCollider.anyIntersect(out, floor) && push[0] < 0, "depenetrates sideways out of a wall");
        Box sunk = Box.feet(0, 0.8, 0, 0.3, 1.8);
        push = LocalCollider.depenetrate(sunk, floor, 0.6);
        check(near(push[1], 0.2, 1e-3) && push[0] == 0, "shallow floor overlap pushes up");
    }

    static void obb() {
        Box hull = new Box(-3.5, 0, -5.5, 3.5, 5, 5.5);
        SubFrame f = new SubFrame(0, 60, 0, 45);
        Box enc = f.enclosingWorldBox(hull);
        check(near(enc.maxX, (3.5 + 5.5) / Math.sqrt(2), 1e-9), "enclosing box of rotated hull");
        Box cornerBlock = new Box(5.5, 60, 5.5, 6.5, 61, 6.5);   // inside the enclosing box but outside the rotated hull
        check(cornerBlock.intersects(enc) && !ObbTerrain.intersects(hull, f, cornerBlock, 1e-3), "SAT rejects block in AABB corner");
        Box hit = new Box(-2.5, 60, 2.5, -1.5, 61, 3.5);
        check(ObbTerrain.intersects(hull, f, hit, 1e-3), "SAT detects block inside rotated hull");
        Box above = new Box(0, 65, 0, 1, 66, 1);
        check(!ObbTerrain.intersects(hull, f, above, 1e-3), "block resting on the roof is not a hit");
    }

    /** Coarse flood fill of standing positions on the cabin floor (doors open), from the inner airlock door. */
    static void geometryWalkability() {
        List<Box> solid = solids(true, false);
        double step = 0.125;
        int nx = (int) (7 / step), nz = (int) (11 / step);
        boolean[][] free = new boolean[nx][nz];
        for (int i = 0; i < nx; i++) for (int k = 0; k < nz; k++) {
            double x = -3.5 + (i + 0.5) * step, z = -5.5 + (k + 0.5) * step;
            Box p = Box.feet(x, 1.0, z, 0.3, 1.8);
            boolean inVolume = false;
            for (double[] v : SubmarineGeometry.CABIN) if (Box.of(v).contains(x, 1.5, z)) inVolume = true;
            for (double[] v : SubmarineGeometry.AIRLOCK) if (Box.of(v).contains(x, 1.5, z)) inVolume = true;
            free[i][k] = inVolume && !LocalCollider.anyIntersect(p, solid);
        }
        int si = (int) ((0 + 3.5) / step), sk = (int) ((-4.6 + 5.5) / step);   // standing in the airlock
        check(free[si][sk], "airlock has room to stand");
        boolean[][] seen = new boolean[nx][nz];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{si, sk}); seen[si][sk] = true;
        int count = 0;
        while (!q.isEmpty()) {
            int[] c = q.poll(); count++;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int a = c[0] + d[0], b = c[1] + d[1];
                if (a >= 0 && b >= 0 && a < nx && b < nz && free[a][b] && !seen[a][b]) { seen[a][b] = true; q.add(new int[]{a, b}); }
            }
        }
        double area = count * step * step;
        System.out.printf("  walkable floor reachable from the airlock: %.1f m^2%n", area);
        check(area > 25, "plenty of open floor (>25 square blocks)");
        Map<String, double[]> targets = new LinkedHashMap<>();
        for (SubmarineGeometry.Seat s : SubmarineGeometry.SEATS) targets.put(s.id() + " stand spot", s.standSpots()[0]);
        targets.put("port storage", new double[]{1.8, 1, -3.25});
        targets.put("starboard storage", new double[]{-1.8, 1, -3.25});
        targets.put("gadget station", new double[]{-2.1, 1, -0.25});
        targets.put("console (beside the chair)", new double[]{1.4, 1, 3.0});
        targets.put("light panel", new double[]{1.2, 1, -3.3});
        for (Map.Entry<String, double[]> e : targets.entrySet()) {
            double[] p = e.getValue();
            int i = (int) ((p[0] + 3.5) / step), k = (int) ((p[2] + 5.5) / step);
            boolean ok = false;
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                int ia = i + a, kb = k + b;
                if (ia >= 0 && kb >= 0 && ia < nx && kb < nz && seen[ia][kb]) ok = true;
            }
            check(ok, "reachable on foot: " + e.getKey());
        }
        for (SubmarineGeometry.Seat s : SubmarineGeometry.SEATS) {
            boolean any = false;
            for (double[] sp : s.standSpots()) any |= !LocalCollider.anyIntersect(Box.feet(sp[0], sp[1], sp[2], 0.3, 1.8), solid);
            check(any, "seat " + s.id() + " has a clear stand-up spot");
        }
    }

    /** Phase 2+3 in pure form: hull moves, turns and climbs while a player walks laps inside. */
    static void movingPlatform() {
        List<Box> solid = solids(true, true);
        SubFrame frame = new SubFrame(100, 40, -20, 10);
        // player world position, starting in the lounge aisle
        double px = frame.worldX(-1.0, 0), py = frame.worldY(1.0), pz = frame.worldZ(-1.0, 0);
        double vy = 0; boolean onGround = true;
        double maxErr = 0, minY = 9; boolean everInside = true, everOverlap = false;
        Random rnd = new Random(1);
        double walkX = 0, walkZ = 0.2;
        for (int t = 0; t < 600; t++) {
            if (t % 40 == 0) { double a = rnd.nextDouble() * Math.PI * 2; walkX = Math.cos(a) * 0.2; walkZ = Math.sin(a) * 0.2; }
            // 1) player moves against the frame it is attached to (client collisionFrame)
            vy = onGround ? -0.08 : Math.max(vy - 0.08, -3.9);
            double[] wv = frame.dirToWorld(walkX, walkZ);
            Box m = Box.feet(frame.localX(px, pz), frame.localY(py), frame.localZ(px, pz), 0.3, 1.8);
            double[] lv = frame.dirToLocal(wv[0], wv[1]);
            LocalCollider.Result r = LocalCollider.collide(m, lv[0], vy, lv[1], solid, 0.6, onGround);
            double[] dw = frame.dirToWorld(r.dx, r.dz);
            px += dw[0]; py += r.dy; pz += dw[1];
            onGround = r.onGround; if (r.collidedY) vy = 0;
            // 2) the hull moves: forward 0.4, yaw 2.5 deg, climbing 0.14 for half the run then diving
            double fwd = 0.4, dy = t < 300 ? 0.14 : -0.14;
            float yaw2 = frame.yaw + 2.5F;
            double r2 = Math.toRadians(yaw2);
            SubFrame next = new SubFrame(frame.x - Math.sin(r2) * fwd, frame.y + dy, frame.z + Math.cos(r2) * fwd, yaw2);
            // 3) carry + depenetrate (ClientTickEvent END)
            double[] c = frame.carry(next, px, py, pz);
            px = c[0]; py = c[1]; pz = c[2];
            frame = next;
            Box lb = Box.feet(frame.localX(px, pz), frame.localY(py), frame.localZ(px, pz), 0.3, 1.8);
            double[] push = LocalCollider.depenetrate(lb, solid, 0.6);
            double[] pw = frame.dirToWorld(push[0], push[2]);
            px += pw[0]; py += push[1]; pz += pw[1];
            lb = Box.feet(frame.localX(px, pz), frame.localY(py), frame.localZ(px, pz), 0.3, 1.8);
            if (LocalCollider.anyIntersect(lb, solid)) everOverlap = true;
            double ly = frame.localY(py);
            maxErr = Math.max(maxErr, Math.abs(ly - 1.0)); minY = Math.min(minY, ly);
            boolean inside = false;
            for (double[] v : SubmarineGeometry.CABIN) if (Box.of(v).inflate(0.01).contains(lb.centerX(), ly + 0.1, lb.centerZ())) inside = true;
            everInside &= inside;
        }
        System.out.printf("  600 ticks moving/turning/climbing: feet height range %.4f .. %.4f (floor 1.0; above 1 = stepped onto furniture)%n", minY, 1.0 + maxErr);
        check(everInside, "player never leaves the cabin while the hull moves and turns");
        check(minY > 0.999, "player never sinks below the floor while climbing or diving");
        check(!everOverlap, "player never ends a tick inside a wall");
    }

    static void airlock() {
        AirlockController a = new AirlockController();
        a.innerTarget = true; a.innerProgress = 1;
        a.clickOuter();
        boolean bothOpen = false, innerWet = false;
        for (int i = 0; i < 60; i++) {
            a.tick(true);
            if (a.outerProgress > 0 && a.innerProgress > 0) bothOpen = true;
            if (a.innerProgress > 0 && a.water > 0.01) innerWet = true;
        }
        check(a.outerProgress == 1 && a.innerProgress == 0 && a.water == 1, "underwater: outer opens after inner shuts and chamber floods");
        a.clickInner();
        for (int i = 0; i < 80; i++) {
            a.tick(true);
            if (a.outerProgress > 0 && a.innerProgress > 0) bothOpen = true;
            if (a.innerProgress > 0 && a.water > 0.01) innerWet = true;
        }
        check(a.innerProgress == 1 && a.outerProgress == 0 && a.water == 0, "underwater: inner opens after hatch shuts and chamber drains");
        check(!bothOpen, "never both doors open under water");
        check(!innerWet, "inner door never open while the chamber holds water");
        check(a.airlockDry(true), "airlock is dry after cycling in");
        AirlockController s = new AirlockController();
        s.clickOuter(); s.tick(false); s.clickInner();
        for (int i = 0; i < 20; i++) s.tick(false);
        check(s.outerProgress == 1 && s.innerProgress == 1, "above water both doors may be open");
        for (int i = 0; i < 20; i++) s.tick(true);
        check(s.innerProgress == 0, "diving with both doors open shuts the inner door");
    }

    static void physics() {
        SubPhysics p = new SubPhysics();
        SubPhysics.Tuning t = new SubPhysics.Tuning();
        SubPhysics.Env e = new SubPhysics.Env(); e.inWater = true; e.canRise = true;
        for (int i = 0; i < 100; i++) p.step(SubPhysics.FORWARD, e, t);
        check(near(p.forward, t.maxForward, 1e-9), "accelerates to top speed");
        int ticks = 0;
        while (p.forward > 0 && ticks < 200) { p.step(0, e, t); ticks++; }
        check(ticks > 20 && ticks < 120, "coasts smoothly to a stop (" + ticks + " ticks)");
        for (int i = 0; i < 30; i++) p.step(SubPhysics.UP, e, t);
        check(p.vertical > 0, "ascends");
        for (int i = 0; i < 30; i++) p.step(0, e, t);
        check(p.vertical == 0, "hovers when no vertical input");
        e.canRise = false;
        p.step(SubPhysics.UP, e, t);
        check(p.vertical <= 0, "stops rising at the surface");
        for (int i = 0; i < 30; i++) p.step(SubPhysics.RIGHT, e, t);
        check(near(p.yawRate, t.maxYawRate, 1e-9), "turn rate ramps to max");
        e.inWater = false;
        for (int i = 0; i < 5; i++) p.step(0, e, t);
        check(p.vertical < 0, "falls when out of water");
    }

    static void ray() {
        double[] b = SubmarineGeometry.Part.SEAT_SOFA_2.box;
        double t = LocalRay.hit(Box.of(b), 0, 2.6, -0.15, 1, -0.3, 0, 5);
        check(t > 0 && t < 3, "look ray from the aisle hits the middle sofa seat");
        check(LocalRay.hit(Box.of(b), 0, 2.6, -0.15, -1, 0, 0, 5) < 0, "looking away misses");
    }
}
