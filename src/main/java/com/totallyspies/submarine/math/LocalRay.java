package com.totallyspies.submarine.math;

/** Slab ray test in the local frame. */
public final class LocalRay {
    private LocalRay() {}

    /** Distance along the (unnormalised) direction in units of the direction length, or -1 for a miss.
     *  A ray starting inside the box hits at 0. */
    public static double hit(Box b, double ox, double oy, double oz, double dx, double dy, double dz, double maxT) {
        double tmin = 0, tmax = maxT;
        double[] o = {ox, oy, oz}, d = {dx, dy, dz};
        double[] mn = {b.minX, b.minY, b.minZ}, mx = {b.maxX, b.maxY, b.maxZ};
        for (int i = 0; i < 3; i++) {
            if (Math.abs(d[i]) < 1e-12) {
                if (o[i] < mn[i] || o[i] > mx[i]) return -1;
            } else {
                double t1 = (mn[i] - o[i]) / d[i], t2 = (mx[i] - o[i]) / d[i];
                if (t1 > t2) { double t = t1; t1 = t2; t2 = t; }
                tmin = Math.max(tmin, t1); tmax = Math.min(tmax, t2);
                if (tmin > tmax) return -1;
            }
        }
        return tmin;
    }
}
