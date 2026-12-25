package dev.petrik;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Optional;

public class PetrikMod implements ClientModInitializer {
    public static final String ID = "petrik";
    private static final double REACH = 3.5;

    private final Companion petrik = new Companion(Companion.Kind.PETRIK, 0.9);
    private final Companion zheltik = new Companion(Companion.Kind.ZHELTIK, -0.9);
    private final List<Companion> all = List.of(petrik, zheltik);

    private ClientWorld lastWorld;
    private Companion hinted;

    @Override
    public void onInitializeClient() {
        CompanionRenderer renderer = new CompanionRenderer();
        Settings.load(all);
        KeyBinding menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.petrik.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, KeyBinding.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.wasPressed()) {
                if (mc.currentScreen == null) {
                    mc.setScreen(new MenuScreen(all));
                }
            }
        });
        // START, а не END: надо забрать нажатие E раньше, чем игра откроет инвентарь.
        ClientTickEvents.START_CLIENT_TICK.register(this::handleInput);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        WorldRenderEvents.BEFORE_ENTITIES.register(context -> {
            if (lastWorld != null && MinecraftClient.getInstance().world == lastWorld) {
                renderer.render(context, all);
            }
        });
    }

    private void handleInput(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.world != lastWorld
                || mc.currentScreen != null || mc.player.isSpectator()) {
            hinted = null;
            return;
        }
        Companion target = lookedAt(mc);
        if (target == null) {
            hinted = null;
            return; // не смотрим на зверька - E открывает инвентарь как обычно
        }
        if (target != hinted && !target.isPetted()) {
            mc.player.sendMessage(Text.literal("[" + mc.options.inventoryKey.getBoundKeyLocalizedText().getString()
                    + "] погладить: " + target.kind.title), true);
            hinted = target;
        }
        boolean pressed = false;
        while (mc.options.inventoryKey.wasPressed()) {
            pressed = true;
        }
        if (pressed) {
            target.pet(mc);
        }
    }

    private Companion lookedAt(MinecraftClient mc) {
        Vec3d eye = mc.player.getCameraPosVec(1.0f);
        Vec3d end = eye.add(mc.player.getRotationVec(1.0f).multiply(REACH));
        double best = REACH * REACH;

        // сквозь стены гладить нельзя (траву и цветы не считаем)
        HitResult hit = mc.crosshairTarget;
        if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK
                && !mc.world.getBlockState(block.getBlockPos()).getCollisionShape(mc.world, block.getBlockPos()).isEmpty()) {
            best = Math.min(best, eye.squaredDistanceTo(hit.getPos()));
        }

        Companion found = null;
        for (Companion c : all) {
            if (!c.enabled) {
                continue;
            }
            Box box = new Box(c.x - 0.45, c.y, c.z - 0.45, c.x + 0.45, c.y + 1.15, c.z + 0.45);
            Optional<Vec3d> point = box.raycast(eye, end);
            if (point.isPresent() && eye.squaredDistanceTo(point.get()) < best) {
                best = eye.squaredDistanceTo(point.get());
                found = c;
            }
        }
        return found;
    }

    private void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) {
            lastWorld = null;
            return;
        }
        if (mc.world != lastWorld) {
            lastWorld = mc.world;
            all.forEach(c -> c.spawnNear(mc));
        }
        if (mc.isPaused()) {
            return;
        }
        for (Companion c : all) {
            if (!c.enabled) {
                continue;
            }
            c.tick(mc, c == petrik ? zheltik : petrik);
            if (c.isPetted() && c.petAge() % 7 == 0) {
                double dx = (mc.world.random.nextDouble() - 0.5) * 0.7;
                double dz = (mc.world.random.nextDouble() - 0.5) * 0.7;
                mc.world.addParticleClient(ParticleTypes.HEART, c.x + dx, c.y + 1.1, c.z + dz, 0, 0, 0);
            }
        }
    }
}
