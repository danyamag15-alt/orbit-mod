package orbit;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import org.lwjgl.glfw.GLFW;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Pictures come from config/orbit/1.png|jpg up to 8.png|jpg and are reloaded when the files change. */
public class OrbitClient implements ClientModInitializer {
    private static final double RADIUS = 1.2;
    private static final double HEIGHT = 1.1;
    private static final int FULL_BRIGHT = 0xF000F0;

    private final Path folder = FabricLoader.getInstance().getConfigDir().resolve("orbit");
    static final int MAX_PICTURES = 8;
    private final Identifier[] textures = new Identifier[MAX_PICTURES];
    private final String[] loaded = new String[MAX_PICTURES];
    private final boolean[] ready = new boolean[MAX_PICTURES];
    private int ticks;
    private double turns;
    private long lastFrame = System.currentTimeMillis();
    private Settings settings;

    @Override
    public void onInitializeClient() {
        settings = Settings.load(folder.resolve("settings.properties"));
        for (int i = 0; i < MAX_PICTURES; i++) {
            textures[i] = Identifier.fromNamespaceAndPath("orbit", "picture" + (i + 1));
        }
        KeyMapping menuKey = KeyBindingHelper.registerKeyBinding(
            new KeyMapping("key.orbit.menu", GLFW.GLFW_KEY_O, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.consumeClick()) {
                if (client.screen == null) client.setScreen(new OrbitScreen(this, settings));
            }
            if (ticks++ % 40 == 0) {
                for (int i = 0; i < MAX_PICTURES; i++) reload(client, i);
            }
        });
        WorldRenderEvents.AFTER_ENTITIES.register(this::render);
    }

    /** The texture of picture i, or null if there is no such picture. */
    Identifier picture(int i) {
        return ready[i] ? textures[i] : null;
    }

    private void reload(Minecraft client, int i) {
        try {
            Files.createDirectories(folder);
            Path file = folder.resolve((i + 1) + ".png");
            if (!Files.exists(file)) file = folder.resolve((i + 1) + ".jpg");
            String stamp = Files.exists(file) ? file + ":" + Files.getLastModifiedTime(file).toMillis() : "default";
            if (stamp.equals(loaded[i])) return;
            loaded[i] = stamp;
            ready[i] = false;
            // Only the first two have a placeholder; 3-8 show up when their file exists.
            if (i >= 2 && !Files.exists(file)) return;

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
            ready[i] = true;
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
        if (player == null || player.isInvisible()) return;
        List<Identifier> pictures = new ArrayList<>();
        for (int i = 0; i < MAX_PICTURES; i++) {
            if (ready[i] && !settings.isHidden(i)) pictures.add(textures[i]);
        }
        if (pictures.isEmpty()) return;

        CameraRenderState camera = context.worldState().cameraRenderState;
        Vec3 pos = player.getPosition(client.getDeltaTracker().getGameTimeDeltaPartialTick(true));
        long now = System.currentTimeMillis();
        turns = (turns + (now - lastFrame) / 1000.0 * settings.speed) % 1.0;
        lastFrame = now;
        PoseStack matrices = context.matrices();
        float half = (float) (settings.size / 2);

        for (int ring = 0; ring < settings.orbits; ring++) {
            double height = HEIGHT + (ring - (settings.orbits - 1) / 2.0) * 0.5;
            // Neighbouring orbits turn in opposite directions.
            double angle = (ring % 2 == 0 ? turns : -turns) * Math.PI * 2;
            for (int i = 0; i < settings.pictures; i++) {
                double a = angle + i * Math.PI * 2 / settings.pictures;
                matrices.pushPose();
                matrices.translate(
                    pos.x + Math.cos(a) * RADIUS - camera.pos.x,
                    pos.y + height - camera.pos.y,
                    pos.z + Math.sin(a) * RADIUS - camera.pos.z);
                matrices.mulPose(camera.orientation);
                context.commandQueue().submitCustomGeometry(matrices,
                    RenderTypes.entityTranslucent(pictures.get((ring + i) % pictures.size())),
                    (pose, buffer) -> {
                        vertex(pose, buffer, -half, -half, 0, 1);
                        vertex(pose, buffer, half, -half, 1, 1);
                        vertex(pose, buffer, half, half, 1, 0);
                        vertex(pose, buffer, -half, half, 0, 0);
                    });
                matrices.popPose();
            }
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float u, float v) {
        buffer.addVertex(pose, x, y, 0).setColor(-1).setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
