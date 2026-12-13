package com.johnjewnior.jewnior.totem;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_804;
import net.minecraft.class_811;
import org.joml.Matrix3f;
import org.joml.Vector3f;

public final class JsonTotemModel {
    private static final int[][][] FACE_CORNERS = {
        {{0, 0, 1}, {0, 0, 0}, {1, 0, 0}, {1, 0, 1}}, // down
        {{0, 1, 0}, {0, 1, 1}, {1, 1, 1}, {1, 1, 0}}, // up
        {{1, 1, 0}, {1, 0, 0}, {0, 0, 0}, {0, 1, 0}}, // north
        {{0, 1, 1}, {0, 0, 1}, {1, 0, 1}, {1, 1, 1}}, // south
        {{0, 1, 0}, {0, 0, 0}, {0, 0, 1}, {0, 1, 1}}, // west
        {{1, 1, 1}, {1, 0, 1}, {1, 0, 0}, {1, 1, 0}}, // east
    };
    private static final String[] FACE_NAMES = {"down", "up", "north", "south", "west", "east"};

    public static final JsonTotemModel PLAYER_3D = load("player_3d.json");
    public static final JsonTotemModel PLUSHIE = load("plushie.json");

    private record Quad(Vector3f[] pos, float[] u, float[] v, Vector3f normal) {}

    private final List<Quad> quads = new ArrayList<>();
    private final Map<class_811, class_804> display = new EnumMap<>(class_811.class);

    private JsonTotemModel(JsonObject json) {
        for (JsonElement el : json.getAsJsonArray("elements")) {
            addElement(el.getAsJsonObject());
        }
        if (json.has("display")) {
            JsonObject d = json.getAsJsonObject("display");
            for (class_811 ctx : class_811.values()) {
                String key = ctx.method_15434();
                if (d.has(key)) display.put(ctx, parseTransform(d.getAsJsonObject(key)));
            }
        }
    }

    private static JsonTotemModel load(String name) {
        String path = "/assets/jewnior/totem_models/" + name;
        try (InputStream in = JsonTotemModel.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Missing " + path);
            return new JsonTotemModel(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
        } catch (Exception e) {
            throw new RuntimeException("Failed to load totem model " + path, e);
        }
    }

    public class_804 transform(class_811 ctx) {
        class_804 t = display.get(ctx);
        if (t == null) {
            if (ctx == class_811.field_4321) {
                t = display.get(class_811.field_4320);
            } else if (ctx == class_811.field_4323) {
                t = display.get(class_811.field_4322);
            }
        }
        return t != null ? t : class_804.field_4284;
    }

    public void render(class_4587.class_4665 pose, class_4588 vc, int light, int overlay) {
        Vector3f n = new Vector3f();
        for (Quad q : quads) {
            pose.method_56821(q.normal, n);
            for (int i = 0; i < 4; i++) {
                Vector3f p = q.pos[i];
                vc.method_56824(pose, p.x, p.y, p.z)
                    .method_39415(-1)
                    .method_22913(q.u[i], q.v[i])
                    .method_22922(overlay)
                    .method_60803(light)
                    .method_22914(n.x, n.y, n.z);
            }
        }
    }

    private static Vector3f vec(JsonArray a) {
        return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat());
    }

    private static class_804 parseTransform(JsonObject o) {
        Vector3f rot = o.has("rotation") ? vec(o.getAsJsonArray("rotation")) : new Vector3f();
        Vector3f tr = o.has("translation") ? vec(o.getAsJsonArray("translation")) : new Vector3f();
        tr.mul(0.0625f);
        tr.set(clamp(tr.x, 5f), clamp(tr.y, 5f), clamp(tr.z, 5f));
        Vector3f sc = o.has("scale") ? vec(o.getAsJsonArray("scale")) : new Vector3f(1, 1, 1);
        sc.set(clamp(sc.x, 4f), clamp(sc.y, 4f), clamp(sc.z, 4f));
        return new class_804(rot, tr, sc);
    }

    private static float clamp(float v, float m) {
        return Math.max(-m, Math.min(m, v));
    }

    private void addElement(JsonObject e) {
        Vector3f from = vec(e.getAsJsonArray("from")).mul(1f / 16f);
        Vector3f to = vec(e.getAsJsonArray("to")).mul(1f / 16f);
        Matrix3f rot = new Matrix3f();
        Vector3f origin = new Vector3f();
        if (e.has("rotation")) {
            JsonObject r = e.getAsJsonObject("rotation");
            float angle = (float) Math.toRadians(r.get("angle").getAsFloat());
            origin = vec(r.getAsJsonArray("origin")).mul(1f / 16f);
            switch (r.get("axis").getAsString()) {
                case "x" -> rot.rotationX(angle);
                case "y" -> rot.rotationY(angle);
                default -> rot.rotationZ(angle);
            }
        }
        JsonObject faces = e.getAsJsonObject("faces");
        float[] xs = {from.x, to.x}, ys = {from.y, to.y}, zs = {from.z, to.z};
        for (int f = 0; f < 6; f++) {
            if (!faces.has(FACE_NAMES[f])) continue;
            JsonObject face = faces.getAsJsonObject(FACE_NAMES[f]);
            Vector3f[] pos = new Vector3f[4];
            for (int i = 0; i < 4; i++) {
                int[] c = FACE_CORNERS[f][i];
                Vector3f p = new Vector3f(xs[c[0]], ys[c[1]], zs[c[2]]).sub(origin);
                rot.transform(p).add(origin);
                pos[i] = p;
            }
            Vector3f normal = new Vector3f(pos[2]).sub(pos[1]).cross(new Vector3f(pos[0]).sub(pos[1])).normalize();

            float u0, v0, u1, v1;
            if (face.has("uv")) {
                JsonArray uv = face.getAsJsonArray("uv");
                u0 = uv.get(0).getAsFloat(); v0 = uv.get(1).getAsFloat();
                u1 = uv.get(2).getAsFloat(); v1 = uv.get(3).getAsFloat();
            } else {
                u0 = 0; v0 = 0; u1 = 16; v1 = 16;
            }
            float[] bu = {u0, u0, u1, u1};
            float[] bv = {v0, v1, v1, v0};
            int shift = face.has("rotation") ? (face.get("rotation").getAsInt() / 90) & 3 : 0;
            float[] us = new float[4], vs = new float[4];
            for (int i = 0; i < 4; i++) {
                int j = (i + shift) & 3;
                us[i] = bu[j] / 16f;
                vs[i] = bv[j] / 16f;
            }
            quads.add(new Quad(pos, us, vs, normal));
        }
    }
}
