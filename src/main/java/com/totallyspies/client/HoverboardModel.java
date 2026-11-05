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

/** One imported mesh shared by the placed board and every item display context. */
public final class HoverboardModel {
    public static final ResourceLocation TEXTURE = new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/hoverboard.png");
    private static final ResourceLocation MODEL = new ResourceLocation(TotallySpies.MOD_ID, "models/entity/hoverboard.json");
    private static HoverboardModel instance;
    private final List<Face> faces = new ArrayList<>();

    private HoverboardModel(ResourceManager resources) {
        try (Reader reader = resources.openAsReader(MODEL)) {
            JsonArray modelFaces = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("faces");
            for (JsonElement value : modelFaces) {
                JsonObject face = value.getAsJsonObject();
                float[][] vertices = new float[4][5];
                for (int vertex = 0; vertex < 4; vertex++) {
                    JsonArray coordinates = face.getAsJsonArray("vertices").get(vertex).getAsJsonArray();
                    for (int coordinate = 0; coordinate < 5; coordinate++) {
                        vertices[vertex][coordinate] = coordinates.get(coordinate).getAsFloat();
                    }
                }
                JsonArray normal = face.getAsJsonArray("normal");
                faces.add(new Face(vertices, normal.get(0).getAsFloat(), normal.get(1).getAsFloat(), normal.get(2).getAsFloat()));
            }
        } catch (IOException | RuntimeException exception) {
            throw new IllegalStateException("Unable to load the hoverboard model", exception);
        }
    }

    public static HoverboardModel get() {
        if (instance == null) {
            reload(Minecraft.getInstance().getResourceManager());
        }
        return instance;
    }

    public static void reload(ResourceManager resources) {
        instance = new HoverboardModel(resources);
    }

    public void render(PoseStack pose, MultiBufferSource buffer, int light, int overlay, boolean foil) {
        // The source has zero-thickness panels with separate front/back UVs.
        // Cull the back-facing quad so both sides never fight for the same depth.
        VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(buffer, RenderType.entityCutout(TEXTURE), true, foil);
        PoseStack.Pose transform = pose.last();
        for (Face face : faces) {
            for (float[] vertex : face.vertices) {
                consumer.vertex(transform.pose(), vertex[0], vertex[1], vertex[2])
                        .color(255, 255, 255, 255).uv(vertex[3], vertex[4])
                        .overlayCoords(overlay).uv2(light)
                        .normal(transform.normal(), face.nx, face.ny, face.nz).endVertex();
            }
        }
    }

    private record Face(float[][] vertices, float nx, float ny, float nz) {
    }
}
