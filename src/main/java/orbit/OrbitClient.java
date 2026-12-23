package orbit;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Pictures come from config/orbit/1.png|jpg and 2.png|jpg and are reloaded when the files change. */
public class OrbitClient implements ClientModInitializer {
    private static final double RADIUS = 1.2;
    private static final double HEIGHT = 1.1;
    private static final float HALF_SIZE = 0.25f;
    private static final double PERIOD_MS = 3000.0;
    private static final int FULL_BRIGHT = 0xF000F0;

    private final Path folder = FabricLoader.getInstance().getConfigDir().resolve("orbit");
    private final Identifier[] textures = {
        Identifier.fromNamespaceAndPath("orbit", "picture1"),
        Identifier.fromNamespaceAndPath("orbit", "picture2")
    };
    private final String[] loaded = new String[2];
    private int ticks;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (ticks++ % 40 == 0) {
                for (int i = 0; i < 2; i++) reload(client, i);
            }
        });
        WorldRenderEvents.AFTER_ENTITIES.register(this::render);
    }

    private void reload(Minecraft client, int i) {
        try {
            Files.createDirectories(folder);
            Path file = folder.resolve((i + 1) + ".png");
            if (!Files.exists(file)) file = folder.resolve((i + 1) + ".jpg");
            String stamp = Files.exists(file) ? file + ":" + Files.getLastModifiedTime(file).toMillis() : "default";
            if (stamp.equals(loaded[i])) return;
            loaded[i] = stamp;

            BufferedImage source = Files.exists(file) ? ImageIO.read(file.toFile()) : placeholder(i);
            if (source == null) throw new IOException("Not a PNG or JPG: " + file);
            double scale = Math.min(1.0, 512.0 / Math.max(source.getWidth(), source.getHeight()));
            int w = Math.max(1, (int) (source.getWidth() * scale));
            int h = Math.max(1, (int) (source.getHeight() * scale));
            int side = Math.max(w, h);
            BufferedImage square = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = square.createGraphics();
            g.drawImage(source, (side - w) / 2, (side - h) / 2, w, h, null);
            g.dispose();

            ByteArrayOutputStream png = new ByteArrayOutputStream();
            ImageIO.write(square, "png", png);
            NativeImage image = NativeImage.read(png.toByteArray());
            client.getTextureManager().register(textures[i], new DynamicTexture(() -> "orbit picture", image));
        } catch (IOException e) {
            System.err.println("[orbit] " + e.getMessage());
        }
    }

    private static BufferedImage placeholder(int i) {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setColor(i == 0 ? new Color(0xFFD35C) : new Color(0xFF8FC7));
        g.fillOval(4, 4, 56, 56);
        g.dispose();
        return image;
    }

    private void render(WorldRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null || player.isInvisible() || loaded[0] == null || loaded[1] == null) return;

        CameraRenderState camera = context.worldState().cameraRenderState;
        Vec3 pos = player.getPosition(client.getDeltaTracker().getGameTimeDeltaPartialTick(true));
        double angle = (System.currentTimeMillis() % (long) PERIOD_MS) / PERIOD_MS * Math.PI * 2;
        PoseStack matrices = context.matrices();

        for (int i = 0; i < 2; i++) {
            double a = angle + i * Math.PI;
            matrices.pushPose();
            matrices.translate(
                pos.x + Math.cos(a) * RADIUS - camera.pos.x,
                pos.y + HEIGHT - camera.pos.y,
                pos.z + Math.sin(a) * RADIUS - camera.pos.z);
            matrices.mulPose(camera.orientation);
            context.commandQueue().submitCustomGeometry(matrices, RenderTypes.entityTranslucent(textures[i]),
                (pose, buffer) -> {
                    vertex(pose, buffer, -HALF_SIZE, -HALF_SIZE, 0, 1);
                    vertex(pose, buffer, HALF_SIZE, -HALF_SIZE, 1, 1);
                    vertex(pose, buffer, HALF_SIZE, HALF_SIZE, 1, 0);
                    vertex(pose, buffer, -HALF_SIZE, HALF_SIZE, 0, 0);
                });
            matrices.popPose();
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float u, float v) {
        buffer.addVertex(pose, x, y, 0).setColor(-1).setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
