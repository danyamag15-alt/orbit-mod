package dev.petrik;

import java.util.HashMap;
import java.util.Map;

/** Все анимации: что делает каждая часть тела в данный момент. Углы в градусах. */
public class Pose {
    public static class Bone {
        float rx, ry, rz;
        float dx, dy, dz;
        float sx = 1, sy = 1, sz = 1;
        boolean hidden;
    }

    private final Map<String, Bone> bones = new HashMap<>();

    Bone bone(String name) {
        return bones.computeIfAbsent(name, k -> new Bone());
    }

    private static float sin(float v) {
        return (float) Math.sin(v);
    }

    private static float smooth(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    static Pose of(Companion c, float delta) {
        Pose pose = new Pose();
        float time = c.age + delta;
        float hop = c.hopPhase(delta);
        float pet = c.petProgress(delta);
        boolean petted = pet >= 0;
        // плавный вход и выход из позы поглаживания
        float k = petted ? smooth(pet / 6f) * smooth((c.petLength() - pet) / 6f) : 0;

        boolean blink = time % 70 < 3;
        boolean eyesClosed = blink || k > 0.3f;
        pose.bone("eyes").hidden = eyesClosed;
        pose.bone("closed").hidden = !eyesClosed;

        if (c.kind == Companion.Kind.PETRIK) {
            bunny(pose, time, hop, k);
        } else {
            chick(pose, time, hop, pet, k);
        }
        return pose;
    }

    /** Заячий прыжок: толчок задними лапами, полёт, приземление на передние. */
    private static void bunny(Pose pose, float time, float hop, float k) {
        pose.bone("cabbage").hidden = k <= 0.05f;
        Bone body = pose.bone("body");
        if (hop >= 0) {
            float air = sin(hop * (float) Math.PI);
            float tilt = sin(hop * 2 * (float) Math.PI); // + на взлёте, - при посадке
            body.rx = -18 * tilt;
            body.sz = 1 + 0.12f * air;
            body.sy = 1 - 0.06f * air;
            float push = sin(Math.min(1, hop * 1.4f) * (float) Math.PI);
            float reach = sin(Math.max(0, hop * 1.4f - 0.4f) * (float) Math.PI);
            for (String n : new String[]{"hindL", "hindR"}) {
                pose.bone(n).rx = 55 * push;
                pose.bone(n).dy = 1.2f * air;
            }
            for (String n : new String[]{"frontL", "frontR"}) {
                pose.bone(n).rx = -40 * reach + 20 * push * (1 - reach);
                pose.bone(n).dy = 1.0f * air;
            }
            pose.bone("earL").rx = -38 * air;
            pose.bone("earR").rx = -38 * air;
            pose.bone("tail").rx = 20 * air;
            return;
        }
        // сидит: дышит, дёргает носом и ушами
        body.sy = 1 + 0.018f * sin(time * 0.18f) - 0.07f * k;
        body.sx = 1 + 0.05f * k;
        pose.bone("nose").dy = (time % 40 < 22 ? 0.18f * sin(time * 2.2f) : 0);
        float twitch = time % 90 < 10 ? 14 * sin(time * 1.9f) : 0;
        pose.bone("earL").rx = twitch - 55 * k;
        pose.bone("earR").rx = -55 * k;
        pose.bone("head").rz = 9 * sin(time * 0.3f) * k; // подставляет голову под руку
        pose.bone("head").rx = 8 * k;
        pose.bone("tail").ry = 18 * sin(time * 1.3f) * k;
        Bone cabbage = pose.bone("cabbage");
        cabbage.sx = cabbage.sy = cabbage.sz = Math.max(0.01f, k);
    }

    private static void chick(Pose pose, float time, float hop, float pet, float k) {
        if (hop >= 0) {
            float air = sin(hop * (float) Math.PI);
            float flap = 35 + 35 * sin(time * 2.4f);
            pose.bone("wingL").rz = -flap * air;
            pose.bone("wingR").rz = flap * air;
            pose.bone("legL").rx = 30 * air;
            pose.bone("legR").rx = -30 * air;
            pose.bone("body").rx = 8 * air;
            return;
        }
        pose.bone("body").sy = 1 + 0.02f * sin(time * 0.2f);
        pose.bone("head").rz = time % 100 < 30 ? 10 * sin(time * 0.21f) : 0;
        if (pet >= 0) {
            // оборот на 360 за первые 1,2 секунды с подскоком
            float spin = smooth(pet / 24f);
            pose.bone("root").ry = 360 * spin;
            pose.bone("root").dy = 4 * sin(spin * (float) Math.PI);
            float flap = 45 + 25 * sin(time * 1.8f);
            pose.bone("wingL").rz = -flap * k;
            pose.bone("wingR").rz = flap * k;
            pose.bone("head").rz = 8 * sin(time * 0.35f) * k;
        }
    }
}
