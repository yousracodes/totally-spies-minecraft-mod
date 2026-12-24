package com.totallyspies.submarine;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/** Loaded submarines per level (client and server), so per-entity hooks can find nearby hulls cheaply. */
public final class SubmarineTracker {
    private static final Map<Level, List<SubmarineEntity>> BY_LEVEL = Collections.synchronizedMap(new WeakHashMap<>());
    /** Hulls tracked on any side. Lets the every-entity mixin hooks skip the locked map entirely when there are none
     *  (the usual case). Only a hint: an unloaded level dropped by the WeakHashMap can leave it too high, never too low. */
    private static volatile int trackedCount;

    private SubmarineTracker() {}

    static void add(SubmarineEntity e) {
        synchronized (BY_LEVEL) {
            if (BY_LEVEL.computeIfAbsent(e.level(), l -> new CopyOnWriteArrayList<>()).add(e)) trackedCount++;
        }
    }

    static void remove(SubmarineEntity e) {
        synchronized (BY_LEVEL) {
            List<SubmarineEntity> l = BY_LEVEL.get(e.level());
            if (l != null && l.remove(e)) trackedCount--;
        }
    }

    public static List<SubmarineEntity> all(Level level) {
        if (trackedCount <= 0) return List.of();
        List<SubmarineEntity> l = BY_LEVEL.get(level);
        return l == null ? List.of() : l;
    }

    /** Hulls whose bounding box comes within {@code margin} of {@code box}. Usually 0 or 1 entries. */
    public static List<SubmarineEntity> near(Level level, AABB box, double margin) {
        if (trackedCount <= 0) return List.of();
        List<SubmarineEntity> l = BY_LEVEL.get(level);
        if (l == null || l.isEmpty()) return List.of();
        List<SubmarineEntity> out = null;
        AABB q = box.inflate(margin);
        for (SubmarineEntity s : l) {
            if (!s.isRemoved() && s.getBoundingBox().intersects(q)) {
                if (out == null) out = new ArrayList<>(2);
                out.add(s);
            }
        }
        return out == null ? List.of() : out;
    }
}
