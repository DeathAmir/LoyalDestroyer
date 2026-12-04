package com.deathamir.loyaldestroyer.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/** Real-world metadata of one aircraft, read from the JSON that tools/generate_assets.py writes next to the OBJ. */
public final class AircraftSpec {
    public record Bay(double z0, double z1, double width, double bottomY, double depth, double gap, int maxLayers) {
        public double length() { return z1 - z0; }
    }

    public record Flight(double maxSpeed, double takeoffSpeed, double stallSpeed, double accel) {
    }

    public record Part(String name, String type, double[] pivot, double[] axis, double angle, double dir,
                       String parent, boolean glass, boolean fpvOnly) {
    }

    public final String id;
    public final String name;
    public final double length;
    public final double wingspan;
    public final double height;
    public final double pivotY;
    public final double hitboxWidth;
    public final double hitboxHeight;
    public final double cameraDistance;
    public final double[][] seats;
    public final Bay bay;
    public final Flight flight;
    public final String[] hideInFirstPerson;
    public final Map<String, Part> parts;

    private AircraftSpec(JsonObject o) {
        id = o.get("id").getAsString();
        name = o.get("name").getAsString();
        length = o.get("length").getAsDouble();
        wingspan = o.get("wingspan").getAsDouble();
        height = o.get("height").getAsDouble();
        pivotY = o.get("pivot_y").getAsDouble();
        JsonArray hb = o.getAsJsonArray("hitbox");
        hitboxWidth = hb.get(0).getAsDouble();
        hitboxHeight = hb.get(1).getAsDouble();
        cameraDistance = o.get("camera_distance").getAsDouble();
        JsonArray s = o.getAsJsonArray("seats");
        seats = new double[s.size()][];
        for (int i = 0; i < s.size(); i++) {
            seats[i] = doubles(s.get(i).getAsJsonArray());
        }
        JsonObject b = o.getAsJsonObject("bay");
        bay = new Bay(b.get("z0").getAsDouble(), b.get("z1").getAsDouble(), b.get("width").getAsDouble(),
                b.get("bottom_y").getAsDouble(), b.get("depth").getAsDouble(), b.get("gap").getAsDouble(),
                b.get("max_layers").getAsInt());
        JsonObject f = o.getAsJsonObject("flight");
        flight = new Flight(f.get("max_speed").getAsDouble(), f.get("takeoff_speed").getAsDouble(),
                f.get("stall_speed").getAsDouble(), f.get("accel").getAsDouble());
        JsonArray hide = o.getAsJsonArray("hide_in_first_person");
        hideInFirstPerson = new String[hide.size()];
        for (int i = 0; i < hide.size(); i++) {
            hideInFirstPerson[i] = hide.get(i).getAsString();
        }
        parts = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("parts").entrySet()) {
            JsonObject p = e.getValue().getAsJsonObject();
            parts.put(e.getKey(), new Part(e.getKey(), p.get("type").getAsString(),
                    p.has("pivot") ? doubles(p.getAsJsonArray("pivot")) : null,
                    p.has("axis") ? doubles(p.getAsJsonArray("axis")) : null,
                    p.has("angle") ? p.get("angle").getAsDouble() : 0.0,
                    p.has("dir") ? p.get("dir").getAsDouble() : 1.0,
                    p.has("parent") ? p.get("parent").getAsString() : null,
                    p.has("glass") && p.get("glass").getAsBoolean(),
                    p.has("fpv_only") && p.get("fpv_only").getAsBoolean()));
        }
    }

    private static double[] doubles(JsonArray a) {
        double[] d = new double[a.size()];
        for (int i = 0; i < d.length; i++) {
            d[i] = a.get(i).getAsDouble();
        }
        return d;
    }

    public static AircraftSpec load(String id) {
        String path = "/assets/loyaldestroyer/models/obj/" + id + ".json";
        try (InputStream in = AircraftSpec.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Missing aircraft metadata " + path);
            }
            try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return new AircraftSpec(JsonParser.parseReader(r).getAsJsonObject());
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + path, e);
        }
    }
}
