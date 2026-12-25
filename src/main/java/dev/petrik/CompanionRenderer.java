package dev.petrik;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CompanionRenderer {
    private static final float SCALE = 1f / 16f;

    private final Model bunny = Model.load("bunny");
    private final Model chick = Model.load("chick");
    private final Map<String, Model.Mesh> meshes = new HashMap<>();
    private final RenderLayer layer =
            RenderLayers.entityCutoutNoCull(Identifier.of(PetrikMod.ID, "textures/fur.png"));

    void render(WorldRenderContext context, List<Companion> companions) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float delta = mc.getRenderTickCounter().getTickProgress(false);
        Vec3d camera = context.worldState().cameraRenderState.pos;
        MatrixStack matrices = context.matrices();

        for (Companion c : companions) {
            if (!c.enabled) {
                continue;
            }
            double x = MathHelper.lerp(delta, c.prevX, c.x);
            double y = MathHelper.lerp(delta, c.prevY, c.y);
            double z = MathHelper.lerp(delta, c.prevZ, c.z);
            float yaw = MathHelper.lerpAngleDegrees(delta, c.prevYaw, c.yaw);
            int light = WorldRenderer.getLightmapCoordinates(mc.world, BlockPos.ofFloored(x, y + 0.5, z));
            Model model = c.kind == Companion.Kind.PETRIK ? bunny : chick;

            matrices.push();
            matrices.translate(x - camera.x, y - camera.y, z - camera.z);
            matrices.multiply(new Quaternionf().rotationY((float) Math.toRadians(-yaw)));
            matrices.scale(SCALE, SCALE, SCALE);
            draw(context, matrices, model, c.kind.name(), null, Pose.of(c, delta), light);
            matrices.pop();
        }
    }

    /** Рисует все группы с данным родителем и их потомков. */
    private void draw(WorldRenderContext context, MatrixStack matrices, Model model, String key,
                      String parent, Pose pose, int light) {
        for (Model.Group group : model.groups) {
            if (parent == null ? group.parent != null : !parent.equals(group.parent)) {
                continue;
            }
            Pose.Bone bone = pose.bone(group.name);
            if (bone.hidden) {
                continue;
            }
            float[] p = group.pivot;
            matrices.push();
            matrices.translate(p[0] + bone.dx, p[1] + bone.dy, p[2] + bone.dz);
            matrices.multiply(new Quaternionf()
                    .rotationY((float) Math.toRadians(bone.ry))
                    .rotateZ((float) Math.toRadians(bone.rz))
                    .rotateX((float) Math.toRadians(bone.rx)));
            matrices.scale(bone.sx, bone.sy, bone.sz);
            matrices.translate(-p[0], -p[1], -p[2]);

            Model.Mesh mesh = meshes.computeIfAbsent(key + "/" + group.name, k -> model.mesh(group.name));
            if (mesh.colors.length > 0) {
                context.commandQueue().submitCustom(matrices, layer, (entry, buffer) -> {
                    float[] d = mesh.data;
                    for (int i = 0; i < mesh.colors.length; i++) {
                        int at = i * 8, color = mesh.colors[i];
                        buffer.vertex(entry, d[at], d[at + 1], d[at + 2])
                                .color((color >> 16) & 255, (color >> 8) & 255, color & 255, 255)
                                .texture(d[at + 6], d[at + 7])
                                .overlay(OverlayTexture.DEFAULT_UV)
                                .light(light)
                                .normal(entry, d[at + 3], d[at + 4], d[at + 5]);
                    }
                });
            }
            draw(context, matrices, model, key, group.name, pose, light);
            matrices.pop();
        }
    }
}
