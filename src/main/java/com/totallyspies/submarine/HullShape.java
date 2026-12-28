package com.totallyspies.submarine;

import com.totallyspies.submarine.math.Box;

import java.util.ArrayList;
import java.util.List;

/** Immutable local-space geometry of one kind of walkable hull: what is solid, where people sit, what can be clicked. */
public final class HullShape {
    /** Synched slots every hull entity reserves; shapes may use fewer. */
    public static final int MAX_SEATS = 5, MAX_TABLES = 8;

    public enum Action {
        SEAT, HATCH_OUTER, DOOR_INNER, STORAGE_PORT, STORAGE_STARBOARD, ENGINE, CONSOLE, LIGHT_PANEL, TABLE
    }

    /** A clickable box. id is its position in {@link #parts}; index picks the seat or table spot. */
    public record Part(int id, Action action, int index, Box box) {}

    static Part part(Action action, int index, double... box) { return new Part(-1, action, index, Box.of(box)); }

    public static final HullShape SUBMARINE = submarine();
    public static final HullShape JET = jet();

    public final List<Box> terrain, cabin, airlock;
    /** World bounds of the entity, and the (possibly smaller) part of it that is tested against terrain. */
    public final Box extent, terrainExtent;
    public final List<Part> parts;
    public final SubmarineGeometry.Seat[] seats;
    public final SubmarineGeometry.TableSpot[] tables;
    /** Middle of the headlights. */
    public final double lampY, lampZ;
    private final List<Box>[] solidByDoors;

    @SuppressWarnings("unchecked")
    private HullShape(double[][] solid, double[][] outerClosed, double[][] outerOpen, double[][] innerClosed, double[][] terrain,
                      double[][] cabin, double[][] airlock, Box extent, List<Part> parts, SubmarineGeometry.Seat[] seats,
                      SubmarineGeometry.TableSpot[] tables, double lampY, double lampZ) {
        if (seats.length > MAX_SEATS || tables.length > MAX_TABLES) throw new IllegalArgumentException("too many seats or table spots");
        this.terrain = boxes(terrain);
        this.cabin = boxes(cabin);
        this.airlock = boxes(airlock);
        this.solidByDoors = new List[4];
        for (int m = 0; m < 4; m++) {
            List<Box> l = new ArrayList<>(boxes(solid));
            l.addAll(boxes((m & 1) != 0 ? outerClosed : outerOpen));
            if ((m & 2) != 0) l.addAll(boxes(innerClosed));
            solidByDoors[m] = List.copyOf(l);
        }
        this.terrainExtent = extent != null ? extent : bounds(this.terrain);
        if (extent == null) {
            List<Box> all = new ArrayList<>(this.terrain);
            all.addAll(solidByDoors[0]);
            all.addAll(solidByDoors[3]);
            extent = bounds(all);
        }
        this.extent = extent;
        List<Part> numbered = new ArrayList<>(parts.size());
        for (Part p : parts) numbered.add(new Part(numbered.size(), p.action, p.index, p.box));
        this.parts = List.copyOf(numbered);
        this.seats = seats;
        this.tables = tables;
        this.lampY = lampY;
        this.lampZ = lampZ;
    }

    public List<Box> solid(boolean outerClosed, boolean innerClosed) {
        return solidByDoors[(outerClosed ? 1 : 0) | (innerClosed ? 2 : 0)];
    }

    private static List<Box> boxes(double[][] a) {
        List<Box> l = new ArrayList<>(a.length);
        for (double[] b : a) l.add(Box.of(b));
        return List.copyOf(l);
    }

    private static Box bounds(List<Box> l) {
        Box r = l.get(0);
        for (Box b : l) r = new Box(Math.min(r.minX, b.minX), Math.min(r.minY, b.minY), Math.min(r.minZ, b.minZ),
                Math.max(r.maxX, b.maxX), Math.max(r.maxY, b.maxY), Math.max(r.maxZ, b.maxZ));
        return r;
    }

    private static HullShape submarine() {
        List<Part> parts = new ArrayList<>();
        for (SubmarineGeometry.Part p : SubmarineGeometry.Part.values()) {
            switch (p) {
                case SEAT_PILOT -> parts.add(part(Action.SEAT, 0, p.box));
                case SEAT_SOFA_1 -> parts.add(part(Action.SEAT, 1, p.box));
                case SEAT_SOFA_2 -> parts.add(part(Action.SEAT, 2, p.box));
                case SEAT_SOFA_3 -> parts.add(part(Action.SEAT, 3, p.box));
                case TABLE_COFFEE_1 -> parts.add(part(Action.TABLE, 0, p.box));
                case TABLE_COFFEE_2 -> parts.add(part(Action.TABLE, 1, p.box));
                case TABLE_COFFEE_3 -> parts.add(part(Action.TABLE, 2, p.box));
                case TABLE_CORNER_1 -> parts.add(part(Action.TABLE, 3, p.box));
                case TABLE_CORNER_2 -> parts.add(part(Action.TABLE, 4, p.box));
                default -> parts.add(part(Action.valueOf(p.name()), 0, p.box));
            }
        }
        Box extent = new Box(-SubmarineGeometry.HALF_WIDTH, 0, -SubmarineGeometry.HALF_LENGTH,
                SubmarineGeometry.HALF_WIDTH, SubmarineGeometry.HEIGHT, SubmarineGeometry.HALF_LENGTH);
        return new HullShape(SubmarineGeometry.SOLID, SubmarineGeometry.HATCH_OUTER, new double[0][], SubmarineGeometry.DOOR_INNER,
                SubmarineGeometry.TERRAIN, SubmarineGeometry.CABIN, SubmarineGeometry.AIRLOCK, extent, parts,
                SubmarineGeometry.SEATS, SubmarineGeometry.TABLE_SPOTS, 1.125, 5.75);
    }

    private static HullShape jet() {
        return new HullShape(JetGeometry.SOLID, JetGeometry.DOOR_CLOSED, JetGeometry.DOOR_OPEN, new double[0][],
                JetGeometry.TERRAIN, JetGeometry.CABIN, new double[0][], null, List.of(JetGeometry.PARTS),
                JetGeometry.SEATS, JetGeometry.TABLE_SPOTS, 2.0, 10.75);
    }
}
