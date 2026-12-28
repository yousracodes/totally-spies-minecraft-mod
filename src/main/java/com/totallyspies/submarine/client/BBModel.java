package com.totallyspies.submarine.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.Reader;
import java.util.*;

/**
 * Minimal reader for Blockbench .bbmodel files (free / generic format, per-face UV), so the game renders straight
 * from the editable project. Supports nested groups with pivots (used as animation pivots), element rotation,
 * hidden faces (texture null) and both the pre-4.10 outliner layout and the newer top-level "groups" array.
 */
public final class BBModel {
    public static final class Quad {
        public final float[] pos = new float[12];   // 4 corners, pixels, model space
        public final float[] uv = new float[8];     // normalised
        public float nx, ny, nz;
        public int texture;
    }

    public static final class Group {
        public String name = "";
        public float ox, oy, oz, rx, ry, rz;
        public boolean hasRotation;
        public boolean interior;
        public int animType, animIndex;
        public final List<Quad> quads = new ArrayList<>();
        public final List<Group> children = new ArrayList<>();
        public Quad[] quadArray = new Quad[0];
        public Group[] childArray = new Group[0];

        public void bakeArrays() {
            this.hasRotation = (rx != 0 || ry != 0 || rz != 0);
            this.quadArray = quads.toArray(new Quad[0]);
            this.childArray = children.toArray(new Group[0]);
            for (Group c : childArray) {
                c.bakeArrays();
            }
        }
    }

    public record Texture(ResourceLocation location, String name) {}

    public final Group root = new Group();
    public final List<Texture> textures = new ArrayList<>();

    public static BBModel load(ResourceManager rm, ResourceLocation loc, String defaultNamespace) throws Exception {
        try (Reader r = rm.getResourceOrThrow(loc).openAsReader()) {
            return parse(JsonParser.parseReader(r).getAsJsonObject(), defaultNamespace);
        }
    }

    public static BBModel parse(JsonObject json, String defaultNamespace) {
        BBModel m = new BBModel();
        Map<String, Integer> texByUuid = new HashMap<>();
        float resW = 16, resH = 16;
        if (json.has("resolution")) {
            resW = json.getAsJsonObject("resolution").get("width").getAsFloat();
            resH = json.getAsJsonObject("resolution").get("height").getAsFloat();
        }
        List<float[]> texSize = new ArrayList<>();
        for (JsonElement te : json.getAsJsonArray("textures")) {
            JsonObject t = te.getAsJsonObject();
            String name = t.get("name").getAsString();
            if (name.endsWith(".png")) name = name.substring(0, name.length() - 4);
            String ns = t.has("namespace") && !t.get("namespace").getAsString().isEmpty() ? t.get("namespace").getAsString() : defaultNamespace;
            String folder = t.has("folder") && !t.get("folder").getAsString().isEmpty() ? t.get("folder").getAsString() : "entity/submarine";
            m.textures.add(new Texture(new ResourceLocation(ns, "textures/" + folder + "/" + name + ".png"), name));
            if (t.has("uuid")) texByUuid.put(t.get("uuid").getAsString(), m.textures.size() - 1);
            float w = t.has("uv_width") ? t.get("uv_width").getAsFloat() : resW;
            float h = t.has("uv_height") ? t.get("uv_height").getAsFloat() : resH;
            texSize.add(new float[]{w, h});
        }
        Map<String, JsonObject> elements = new HashMap<>();
        for (JsonElement ee : json.getAsJsonArray("elements")) {
            JsonObject e = ee.getAsJsonObject();
            elements.put(e.get("uuid").getAsString(), e);
        }
        Map<String, JsonObject> groupDefs = new HashMap<>();
        if (json.has("groups")) for (JsonElement ge : json.getAsJsonArray("groups")) {
            JsonObject g = ge.getAsJsonObject();
            groupDefs.put(g.get("uuid").getAsString(), g);
        }
        Set<String> placed = new HashSet<>();
        m.readChildren(json.getAsJsonArray("outliner"), m.root, elements, groupDefs, texByUuid, texSize, placed);
        for (Map.Entry<String, JsonObject> e : elements.entrySet())   // elements outside any group
            if (!placed.contains(e.getKey())) m.addElement(e.getValue(), m.root, texByUuid, texSize);
        m.root.bakeArrays();
        return m;
    }

    private void readChildren(JsonArray arr, Group parent, Map<String, JsonObject> elements, Map<String, JsonObject> groupDefs,
                              Map<String, Integer> texByUuid, List<float[]> texSize, Set<String> placed) {
        for (JsonElement c : arr) {
            if (c.isJsonPrimitive()) {
                String id = c.getAsString();
                JsonObject el = elements.get(id);
                if (el != null) { addElement(el, parent, texByUuid, texSize); placed.add(id); }
                continue;
            }
            JsonObject node = c.getAsJsonObject();
            JsonObject def = node.has("name") ? node : groupDefs.getOrDefault(node.get("uuid").getAsString(), node);
            if (def.has("visibility") && !def.get("visibility").getAsBoolean()) continue;
            Group g = new Group();
            g.name = def.has("name") ? def.get("name").getAsString() : "";
            if (def.has("origin")) { JsonArray o = def.getAsJsonArray("origin"); g.ox = o.get(0).getAsFloat(); g.oy = o.get(1).getAsFloat(); g.oz = o.get(2).getAsFloat(); }
            if (def.has("rotation")) { JsonArray o = def.getAsJsonArray("rotation"); g.rx = o.get(0).getAsFloat(); g.ry = o.get(1).getAsFloat(); g.rz = o.get(2).getAsFloat(); }
            parent.children.add(g);
            if (node.has("children")) readChildren(node.getAsJsonArray("children"), g, elements, groupDefs, texByUuid, texSize, placed);
        }
    }

    private static final String[] DIRS = {"north", "east", "south", "west", "up", "down"};

    private void addElement(JsonObject e, Group g, Map<String, Integer> texByUuid, List<float[]> texSize) {
        if (e.has("visibility") && !e.get("visibility").getAsBoolean()) return;
        if (e.has("export") && !e.get("export").getAsBoolean()) return;
        if (e.has("type") && !"cube".equals(e.get("type").getAsString())) return;
        float[] f = vec(e.getAsJsonArray("from")), t = vec(e.getAsJsonArray("to"));
        float inf = e.has("inflate") ? e.get("inflate").getAsFloat() : 0;
        for (int i = 0; i < 3; i++) { f[i] -= inf; t[i] += inf; }
        float[] origin = e.has("origin") ? vec(e.getAsJsonArray("origin")) : new float[3];
        float[] rot = e.has("rotation") ? vec(e.getAsJsonArray("rotation")) : new float[3];
        JsonObject faces = e.getAsJsonObject("faces");
        for (String d : DIRS) {
            if (!faces.has(d)) continue;
            JsonObject face = faces.getAsJsonObject(d);
            JsonElement tex = face.get("texture");
            if (tex == null || tex.isJsonNull()) continue;
            int ti = tex.getAsJsonPrimitive().isNumber() ? tex.getAsInt() : texByUuid.getOrDefault(tex.getAsString(), -1);
            if (ti < 0 || ti >= textures.size()) continue;
            JsonArray uv = face.getAsJsonArray("uv");
            float[] ts = texSize.get(ti);
            float u0 = uv.get(0).getAsFloat() / ts[0], v0 = uv.get(1).getAsFloat() / ts[1];
            float u1 = uv.get(2).getAsFloat() / ts[0], v1 = uv.get(3).getAsFloat() / ts[1];
            int faceRot = face.has("rotation") ? face.get("rotation").getAsInt() : 0;
            g.quads.add(makeQuad(d, f, t, u0, v0, u1, v1, faceRot, ti, origin, rot));
        }
    }

    /** Face corners: top-left, bottom-left, bottom-right, top-right as seen from outside (CCW). Same UV convention
     *  as Minecraft block models / Blockbench. */
    private static Quad makeQuad(String d, float[] f, float[] t, float u0, float v0, float u1, float v1, int faceRot,
                                 int tex, float[] origin, float[] rot) {
        float x0 = f[0], y0 = f[1], z0 = f[2], x1 = t[0], y1 = t[1], z1 = t[2];
        float[][] o_eu_ev = switch (d) {
            case "north" -> new float[][]{{x1, y1, z0}, {x0 - x1, 0, 0}, {0, y0 - y1, 0}};
            case "south" -> new float[][]{{x0, y1, z1}, {x1 - x0, 0, 0}, {0, y0 - y1, 0}};
            case "east" -> new float[][]{{x1, y1, z1}, {0, 0, z0 - z1}, {0, y0 - y1, 0}};
            case "west" -> new float[][]{{x0, y1, z0}, {0, 0, z1 - z0}, {0, y0 - y1, 0}};
            case "up" -> new float[][]{{x0, y1, z0}, {x1 - x0, 0, 0}, {0, 0, z1 - z0}};
            default -> new float[][]{{x0, y0, z1}, {x1 - x0, 0, 0}, {0, 0, z0 - z1}};
        };
        float[][] st = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};
        float[][] uvs = {{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};
        int shift = ((faceRot / 90) % 4 + 4) % 4;
        Quad q = new Quad();
        q.texture = tex;
        for (int i = 0; i < 4; i++) {
            float[] p = new float[3];
            for (int k = 0; k < 3; k++) p[k] = o_eu_ev[0][k] + st[i][0] * o_eu_ev[1][k] + st[i][1] * o_eu_ev[2][k];
            rotate(p, origin, rot);
            System.arraycopy(p, 0, q.pos, i * 3, 3);
            float[] uv = uvs[(i + shift) % 4];
            q.uv[i * 2] = uv[0]; q.uv[i * 2 + 1] = uv[1];
        }
        float ax = q.pos[3] - q.pos[0], ay = q.pos[4] - q.pos[1], az = q.pos[5] - q.pos[2];
        float bx = q.pos[6] - q.pos[0], by = q.pos[7] - q.pos[1], bz = q.pos[8] - q.pos[2];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 1e-6) { q.nx = nx / len; q.ny = ny / len; q.nz = nz / len; }
        return q;
    }

    /** Blockbench Euler order (ZYX): X first, then Y, then Z, about the element origin. */
    static void rotate(float[] p, float[] o, float[] r) {
        if (r[0] == 0 && r[1] == 0 && r[2] == 0) return;
        double x = p[0] - o[0], y = p[1] - o[1], z = p[2] - o[2];
        double a = Math.toRadians(r[0]), b = Math.toRadians(r[1]), c = Math.toRadians(r[2]);
        double y1 = y * Math.cos(a) - z * Math.sin(a), z1 = y * Math.sin(a) + z * Math.cos(a); y = y1; z = z1;
        double x2 = x * Math.cos(b) + z * Math.sin(b), z2 = -x * Math.sin(b) + z * Math.cos(b); x = x2; z = z2;
        double x3 = x * Math.cos(c) - y * Math.sin(c), y3 = x * Math.sin(c) + y * Math.cos(c); x = x3; y = y3;
        p[0] = (float) (x + o[0]); p[1] = (float) (y + o[1]); p[2] = (float) (z + o[2]);
    }

    private static float[] vec(JsonArray a) { return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()}; }

    public Group find(String name) { return find(root, name); }

    private static Group find(Group g, String name) {
        if (name.equals(g.name)) return g;
        for (Group c : g.children) { Group r = find(c, name); if (r != null) return r; }
        return null;
    }
}
