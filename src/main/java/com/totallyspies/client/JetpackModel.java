package com.totallyspies.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totallyspies.TotallySpies;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/**
 * Dual-form 3D Blockbench mesh loader for the Heart Jetpack Backpack:
 * - Closed pink heart backpack with 5-petal yellow flower
 * - Split-heart winged jetpack with central thruster engine
 */
public final class JetpackModel {
    public static final ResourceLocation CLOSED_TEXTURE =
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/jetpack_backpack_closed.png");
    public static final ResourceLocation FLYING_TEXTURE =
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/jetpack_backpack_flying.png");

    private static final ResourceLocation CLOSED_MODEL =
            new ResourceLocation(TotallySpies.MOD_ID, "models/entity/jetpack_backpack_closed.json");
    private static final ResourceLocation FLYING_MODEL =
            new ResourceLocation(TotallySpies.MOD_ID, "models/entity/jetpack_backpack_flying.json");

    private static JetpackModel instance;

    private final List<Face> closedFaces;
    private final List<Face> flyingFaces;

    private JetpackModel(ResourceManager resources) {
        this.closedFaces = loadFaces(resources, CLOSED_MODEL);
        this.flyingFaces = loadFaces(resources, FLYING_MODEL);
    }

    private static List<Face> loadFaces(ResourceManager resources, ResourceLocation location) {
        List<Face> list = new ArrayList<>();
        try (Reader reader = resources.openAsReader(location)) {
            JsonArray modelFaces = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("faces");
            for (JsonElement value : modelFaces) {
                JsonObject face = value.getAsJsonObject();
                float[][] vertices = new float[4][5];
                for (int v = 0; v < 4; v++) {
                    JsonArray coords = face.getAsJsonArray("vertices").get(v).getAsJsonArray();
                    for (int c = 0; c < 5; c++) {
                        vertices[v][c] = coords.get(c).getAsFloat();
                    }
                }
                JsonArray normal = face.getAsJsonArray("normal");
                list.add(new Face(vertices, normal.get(0).getAsFloat(), normal.get(1).getAsFloat(), normal.get(2).getAsFloat()));
            }
        } catch (IOException | RuntimeException ex) {
            throw new IllegalStateException("Unable to load Jetpack model: " + location, ex);
        }
        return list;
    }

    public static JetpackModel get() {
        if (instance == null) {
            reload(Minecraft.getInstance().getResourceManager());
        }
        return instance;
    }

    public static void reload(ResourceManager resources) {
        instance = new JetpackModel(resources);
    }

    public void render(boolean flying, PoseStack pose, MultiBufferSource buffer, int light, int overlay, boolean foil) {
        ResourceLocation texture = flying ? FLYING_TEXTURE : CLOSED_TEXTURE;
        List<Face> faces = flying ? flyingFaces : closedFaces;
        VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(
                buffer, RenderType.entityCutoutNoCull(texture), true, foil);
        PoseStack.Pose transform = pose.last();
        for (Face face : faces) {
            for (float[] vertex : face.vertices) {
                consumer.vertex(transform.pose(), vertex[0], vertex[1], vertex[2])
                        .color(255, 255, 255, 255)
                        .uv(vertex[3], vertex[4])
                        .overlayCoords(overlay)
                        .uv2(light)
                        .normal(transform.normal(), face.nx, face.ny, face.nz)
                        .endVertex();
            }
        }
    }

    private record Face(float[][] vertices, float nx, float ny, float nz) {
    }
}
