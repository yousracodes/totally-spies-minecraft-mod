package com.totallyspies.submarine.math;

/**
 * Two-door airlock. While the hatch is under water the doors are interlocked: the outer hatch only opens after
 * the inner door is shut and the chamber has flooded, and the inner door only opens after the hatch is shut and
 * the chamber has drained. The cabin therefore never floods. Above water both doors work freely.
 * Server-authoritative; clients receive the targets and water level and animate locally.
 */
public final class AirlockController {
    public static final float DOOR_SPEED = 0.1F;     // 10 ticks to open or close
    public static final float FLOOD_SPEED = 0.08F;   // ~13 ticks to flood
    public static final float DRAIN_SPEED = 0.04F;   // 25 ticks to drain

    public enum Pending { NONE, OPEN_OUTER, OPEN_INNER }

    public boolean outerTarget, innerTarget;
    public float outerProgress, innerProgress, water;
    public Pending pending = Pending.NONE;

    public void clickOuter() {
        if (outerTarget || pending == Pending.OPEN_OUTER) { outerTarget = false; pending = Pending.NONE; }
        else pending = Pending.OPEN_OUTER;
    }

    public void clickInner() {
        if (innerTarget || pending == Pending.OPEN_INNER) { innerTarget = false; pending = Pending.NONE; }
        else pending = Pending.OPEN_INNER;
    }

    public void tick(boolean submerged) {
        switch (pending) {
            case OPEN_OUTER -> {
                if (!submerged) { outerTarget = true; pending = Pending.NONE; }
                else {
                    innerTarget = false;
                    if (innerProgress <= 0) {
                        water = Math.min(1, water + FLOOD_SPEED);
                        if (water >= 1) { outerTarget = true; pending = Pending.NONE; }
                    }
                }
            }
            case OPEN_INNER -> {
                if (!submerged) { innerTarget = true; pending = Pending.NONE; break; }
                outerTarget = false;
                if (outerProgress <= 0) {
                    water = Math.max(0, water - DRAIN_SPEED);
                    if (water <= 0) { innerTarget = true; pending = Pending.NONE; }
                }
            }
            default -> {
                if (outerProgress <= 0 && water > 0) water = Math.max(0, water - DRAIN_SPEED);   // auto-drain
            }
        }
        if (submerged && outerProgress > 0) water = Math.max(water, Math.min(1, outerProgress * 2));
        if (!submerged && outerProgress > 0) water = Math.max(0, water - DRAIN_SPEED);
        if (submerged && outerTarget && innerTarget) innerTarget = false;   // dived with both open: protect the cabin
        outerProgress = approach(outerProgress, outerTarget ? 1 : 0);
        innerProgress = approach(innerProgress, innerTarget ? 1 : 0);
    }

    /** Client-side animation step from synced targets. */
    public void animate() {
        outerProgress = approach(outerProgress, outerTarget ? 1 : 0);
        innerProgress = approach(innerProgress, innerTarget ? 1 : 0);
    }

    public boolean outerSolid() { return outerProgress < 0.5F; }
    public boolean innerSolid() { return innerProgress < 0.7F; }

    /** The airlock chamber counts as dry once the hatch is shut and the water has drained (or it's above water). */
    public boolean airlockDry(boolean submerged) { return !submerged || (water <= 0.01F && outerProgress <= 0); }

    private static float approach(float cur, float target) {
        return cur < target ? Math.min(cur + DOOR_SPEED, target) : Math.max(cur - DOOR_SPEED, target);
    }
}
