package dev.petrik;

import com.google.gson.Gson;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Модель из эллипсоидов (assets/petrik/models/*.json), единица - 1/16 блока, морда смотрит в +Z. */
public class Model {
    public static class Group {
        String name;
        String parent;
        float[] pivot;
    }

    public static class Part {
        String g;
        float[] c;
        float[] r;
        String color;
        float[] rot;
    }

    static final int NU = 18, NV = 12;

    /** Готовая сетка одной группы: по 8 чисел на вершину (позиция, нормаль, uv) и цвет. */
    public static class Mesh {
        float[] data;
        int[] colors;
    }

    List<Group> groups;
    List<Part> parts;

    static Model load(String name) {
        String path = "/assets/petrik/models/" + name + ".json";
        try (InputStream in = Model.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Нет модели " + path);
            }
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return new Gson().fromJson(reader, Model.class);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    Mesh mesh(String group) {
        List<Part> own = parts.stream().filter(p -> p.g.equals(group)).toList();
        Mesh mesh = new Mesh();
        mesh.data = new float[own.size() * NU * NV * 4 * 8];
        mesh.colors = new int[own.size() * NU * NV * 4];
        int[][] corners = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
        int v = 0;
        for (Part p : own) {
            int color = Integer.parseInt(p.color.substring(1), 16);
            double rx = Math.toRadians(p.rot[0]), rz = Math.toRadians(p.rot[1]);
            for (int i = 0; i < NU; i++) {
                for (int j = 0; j < NV; j++) {
                    for (int[] corner : corners) {
                        int a = i + corner[0], b = j + corner[1];
                        double lon = 2 * Math.PI * a / NU, lat = Math.PI * b / NV - Math.PI / 2;
                        double ux = Math.cos(lat) * Math.sin(lon), uy = Math.sin(lat), uz = Math.cos(lat) * Math.cos(lon);
                        float[] pos = turn(ux * p.r[0], uy * p.r[1], uz * p.r[2], rx, rz);
                        float[] n = turn(ux / p.r[0], uy / p.r[1], uz / p.r[2], rx, rz);
                        float len = (float) Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]);
                        int at = v * 8;
                        for (int k = 0; k < 3; k++) {
                            mesh.data[at + k] = pos[k] + p.c[k];
                            mesh.data[at + 3 + k] = n[k] / len;
                        }
                        mesh.data[at + 6] = (float) a / NU;
                        mesh.data[at + 7] = (float) b / NV;
                        mesh.colors[v++] = color;
                    }
                }
            }
        }
        return mesh;
    }

    /** Сначала поворот вокруг Z, потом вокруг X. */
    private static float[] turn(double x, double y, double z, double rx, double rz) {
        double x1 = x * Math.cos(rz) - y * Math.sin(rz);
        double y1 = x * Math.sin(rz) + y * Math.cos(rz);
        double y2 = y1 * Math.cos(rx) - z * Math.sin(rx);
        double z2 = y1 * Math.sin(rx) + z * Math.cos(rx);
        return new float[]{(float) x1, (float) y2, (float) z2};
    }
}
