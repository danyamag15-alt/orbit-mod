package dev.petrik;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.shape.VoxelShape;

/** Зверёк живёт только на клиенте: это не сущность, сервер о нём не знает. */
public class Companion {
    public enum Kind {
        PETRIK("Петрик", 6, 0.55),
        ZHELTIK("Жёлтик", 5, 0.3);

        public final String title;
        final int hopTicks;
        final double hopHeight;

        Kind(String title, int hopTicks, double hopHeight) {
            this.title = title;
            this.hopTicks = hopTicks;
            this.hopHeight = hopHeight;
        }
    }

    // длины нарезанных фраз в тиках (petrik1..petrik8)
    private static final int[] PETRIK_CLIPS = {15, 18, 32, 37, 24, 62, 41, 26};
    private static final int ZHELTIK_CLIP = 80;

    public final Kind kind;
    private final double side;
    boolean enabled = true;

    public double x, y, z;
    double prevX, prevY, prevZ;
    float yaw, prevYaw;
    int age;

    private int hop = -1; // тик внутри прыжка, -1 = сидит
    private double fromX, fromY, fromZ, toX, toY, toZ;
    private int petTicks = 0, petLength = 0, nextClip = 0, stuck = 0;

    public Companion(Kind kind, double side) {
        this.kind = kind;
        this.side = side;
    }

    public boolean isPetted() {
        return petTicks < petLength;
    }

    public int petAge() {
        return petTicks;
    }

    float petProgress(float delta) {
        return isPetted() ? petTicks + delta : -1f;
    }

    int petLength() {
        return petLength;
    }

    /** 0..1 внутри прыжка, -1 если стоит. */
    float hopPhase(float delta) {
        return hop < 0 ? -1f : Math.min(1f, (hop + delta) / kind.hopTicks);
    }

    void spawnNear(MinecraftClient mc) {
        double angle = Math.toRadians(mc.player.getYaw());
        // чуть впереди и сбоку, чтобы сразу было видно
        x = mc.player.getX() - Math.sin(angle) * 1.8 - Math.cos(angle) * side;
        z = mc.player.getZ() + Math.cos(angle) * 1.8 - Math.sin(angle) * side;
        double ground = groundY(mc.world, x, mc.player.getY(), z);
        y = Double.isNaN(ground) ? mc.player.getY() : ground;
        prevX = x;
        prevY = y;
        prevZ = z;
        yaw = prevYaw = mc.player.getYaw() + 180f;
        hop = -1;
        petLength = 0;
        stuck = 0;
    }

    void pet(MinecraftClient mc) {
        if (isPetted()) {
            return; // не перебиваем звук повторными нажатиями
        }
        String sound;
        if (kind == Kind.PETRIK) {
            sound = "petrik" + (nextClip + 1);
            petLength = Math.max(40, PETRIK_CLIPS[nextClip] + 5);
            nextClip = (nextClip + 1) % PETRIK_CLIPS.length;
        } else {
            sound = "zheltik_hello";
            petLength = ZHELTIK_CLIP;
        }
        petTicks = 0;
        mc.getSoundManager().play(new PositionedSoundInstance(
                SoundEvent.of(Identifier.of(PetrikMod.ID, sound)), SoundCategory.NEUTRAL,
                1.0f, 1.0f, SoundInstance.createRandom(), x, y + 0.5, z));
    }

    void tick(MinecraftClient mc, Companion other) {
        age++;
        prevX = x;
        prevY = y;
        prevZ = z;
        prevYaw = yaw;
        if (petTicks < petLength) {
            petTicks++;
        }

        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
        double dx = px - x, dz = pz - z;
        double dist = Math.sqrt(dx * dx + dz * dz);

        if (dist > 14 || Math.abs(py - y) > 10 && mc.player.isOnGround() || stuck > 30) {
            spawnNear(mc);
            return;
        }

        if (hop >= 0) {
            hop++;
            double t = Math.min(1.0, (double) hop / kind.hopTicks);
            x = MathHelper.lerp(t, fromX, toX);
            z = MathHelper.lerp(t, fromZ, toZ);
            y = MathHelper.lerp(t, fromY, toY) + 4 * t * (1 - t) * kind.hopHeight;
            if (hop >= kind.hopTicks) {
                hop = -1;
            }
            return;
        }

        // упал блок под лапами - опускаемся
        double ground = groundY(mc.world, x, y, z);
        if (!Double.isNaN(ground) && ground != y) {
            y = ground > y ? ground : Math.max(ground, y - 0.4);
        }
        if (isPetted()) {
            face(px, pz);
            return;
        }

        double ox = x - other.x, oz = z - other.z;
        boolean crowded = other.enabled && ox * ox + oz * oz < 0.6 && side > 0;
        if (dist > 2.6 || crowded) {
            // цель: чуть не доходя до игрока и немного сбоку
            double nx = dist < 0.01 ? 1 : dx / dist, nz = dist < 0.01 ? 0 : dz / dist;
            double goalX = px - nx * 1.6 - nz * side;
            double goalZ = pz - nz * 1.6 + nx * side;
            double gx = goalX - x, gz = goalZ - z;
            double len = Math.sqrt(gx * gx + gz * gz);
            if (len > 0.25) {
                double step = Math.min(len, dist > 5 ? 2.4 : 1.3);
                startHop(mc, x + gx / len * step, z + gz / len * step, py);
                return;
            }
        }
        stuck = 0;
        face(px, pz);
    }

    private void startHop(MinecraftClient mc, double tx, double tz, double playerY) {
        double ground = groundY(mc.world, tx, y, tz);
        if (Double.isNaN(ground)) {
            // под нами пропасть или игрок летит
            ground = mc.player.isOnGround() ? playerY : y;
        }
        if (ground - y > 1.3) {
            stuck++; // стена
            face(tx, tz);
            return;
        }
        stuck = 0;
        fromX = x;
        fromY = y;
        fromZ = z;
        toX = tx;
        toY = ground;
        toZ = tz;
        face(tx, tz);
        hop = 0;
    }

    private void face(double tx, double tz) {
        float wanted = (float) Math.toDegrees(Math.atan2(-(tx - x), tz - z));
        yaw += MathHelper.wrapDegrees(wanted - yaw) * 0.45f;
    }

    /** Высота опоры в колонке (x, z) рядом с высотой fromY; NaN, если опоры нет. */
    private static double groundY(ClientWorld world, double x, double fromY, double z) {
        int top = MathHelper.floor(fromY + 1.3);
        for (int by = top; by >= top - 7; by--) {
            BlockPos pos = BlockPos.ofFloored(x, by, z);
            BlockState state = world.getBlockState(pos);
            VoxelShape shape = state.getCollisionShape(world, pos);
            if (!shape.isEmpty()) {
                return by + shape.getMax(Direction.Axis.Y);
            }
            if (!world.getFluidState(pos).isEmpty()) {
                return by + 0.7; // держится на воде
            }
        }
        return Double.NaN;
    }
}
