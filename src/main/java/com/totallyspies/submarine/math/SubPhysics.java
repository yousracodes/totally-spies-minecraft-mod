package com.totallyspies.submarine.math;

/**
 * Velocity model for the submarine, server-side only. Pure so it can be unit-tested.
 * Speeds are blocks per tick, yaw rate is degrees per tick (positive = turning right / clockwise from above).
 */
public final class SubPhysics {
    public static final int FORWARD = 1, BACK = 2, LEFT = 4, RIGHT = 8, UP = 16, DOWN = 32, LIGHTS_TOGGLE = 64, BOOST = 128;
    public static final int MOVE_MASK = FORWARD | BACK | LEFT | RIGHT | UP | DOWN;

    public static final class Tuning {
        public double maxForward = 0.40, maxReverse = 0.18, accel = 0.010, brake = 0.030, coastDrag = 0.95;
        public double maxYawRate = 2.5, yawAccel = 0.25, yawDamp = 0.80;
        public double maxVertical = 0.14, verticalAccel = 0.012, gravity = 0.04, terminal = 1.0;
        public double landFriction = 0.6;
    }

    /** Environment sampled from the world each tick. */
    public static final class Env {
        public boolean inWater;      // keel is in water: hull is buoyant and can hover
        public boolean canRise;      // floor level is still under water (stop rising once the deck reaches the surface)
        public boolean onGround;     // last vertical move was blocked from below
    }

    public double forward, yawRate, vertical;

    public void step(int input, Env env, Tuning t) {
        boolean f = (input & FORWARD) != 0, b = (input & BACK) != 0;
        if (f && !b) forward += forward < 0 ? t.brake : t.accel;
        else if (b && !f) forward -= forward > 0 ? t.brake : t.accel;
        else forward *= t.coastDrag;
        if (Math.abs(forward) < 0.002) forward = 0;
        forward = clamp(forward, -t.maxReverse, t.maxForward);
        if (!env.inWater) forward *= t.landFriction;

        int turn = ((input & RIGHT) != 0 ? 1 : 0) - ((input & LEFT) != 0 ? 1 : 0);
        double turnScale = env.inWater ? 1.0 : 0.3;
        if (turn != 0) yawRate = approach(yawRate, turn * t.maxYawRate * turnScale, t.yawAccel);
        else yawRate *= t.yawDamp;
        if (Math.abs(yawRate) < 0.01) yawRate = 0;

        if (env.inWater) {
            int v = ((input & UP) != 0 ? 1 : 0) - ((input & DOWN) != 0 ? 1 : 0);
            vertical = approach(vertical, v * t.maxVertical, t.verticalAccel);   // v == 0 -> neutral hover
            if (!env.canRise && vertical > 0) vertical = 0;
        } else {
            vertical = Math.max(vertical - t.gravity, -t.terminal);
            if (env.onGround && vertical < 0) vertical = Math.max(vertical, -t.gravity);
        }
    }

    public void stop() { forward = 0; yawRate = 0; vertical = 0; }

    static double approach(double cur, double target, double step) {
        return cur < target ? Math.min(cur + step, target) : Math.max(cur - step, target);
    }

    static double clamp(double v, double lo, double hi) { return v < lo ? lo : Math.min(v, hi); }
}
