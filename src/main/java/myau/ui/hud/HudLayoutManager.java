package myau.ui.hud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Shared persistent layout store for draggable/resizable Osiris HUD elements.
 * Coordinates are in Minecraft scaled-screen pixels (unscaled by element scale).
 */
public final class HudLayoutManager {
    private static final File FILE = new File("./config/Osiris/hud_layout.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<String, ElementState> ELEMENTS = new LinkedHashMap<>();
    private static boolean loaded;

    public static final class ElementState {
        public float x;
        public float y;
        public float scale;
        public float lastW;
        public float lastH;

        public ElementState(float x, float y, float scale) {
            this.x = x;
            this.y = y;
            this.scale = clampScale(scale);
        }

        public void recordBounds(float x, float y, float w, float h) {
            this.x = x;
            this.y = y;
            this.lastW = Math.max(12f, w);
            this.lastH = Math.max(12f, h);
        }
    }

    private HudLayoutManager() {
    }

    public static synchronized void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        if (!FILE.exists()) {
            return;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(FILE))) {
            JsonElement parsed = new JsonParser().parse(reader);
            if (parsed != null && parsed.isJsonObject()) {
                JsonObject root = parsed.getAsJsonObject();
                for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
                    if (entry.getValue() != null && entry.getValue().isJsonObject()) {
                        JsonObject obj = entry.getValue().getAsJsonObject();
                        float x = obj.has("x") ? obj.get("x").getAsFloat() : 8f;
                        float y = obj.has("y") ? obj.get("y").getAsFloat() : 8f;
                        float scale = obj.has("scale") ? obj.get("scale").getAsFloat() : 1f;
                        ELEMENTS.put(entry.getKey(), new ElementState(x, y, scale));
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static synchronized ElementState get(String moduleName, float defaultX, float defaultY) {
        load();
        ElementState state = ELEMENTS.get(moduleName);
        if (state == null) {
            state = new ElementState(defaultX, defaultY, 1.0f);
            ELEMENTS.put(moduleName, state);
        }
        return state;
    }

    public static synchronized ElementState peek(String moduleName) {
        load();
        return ELEMENTS.get(moduleName);
    }

    public static synchronized Map<String, ElementState> snapshot() {
        load();
        return new LinkedHashMap<>(ELEMENTS);
    }

    public static synchronized void save() {
        try {
            File parent = FILE.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            JsonObject root = new JsonObject();
            for (Map.Entry<String, ElementState> entry : ELEMENTS.entrySet()) {
                ElementState s = entry.getValue();
                JsonObject obj = new JsonObject();
                obj.addProperty("x", s.x);
                obj.addProperty("y", s.y);
                obj.addProperty("scale", clampScale(s.scale));
                root.add(entry.getKey(), obj);
            }
            try (PrintWriter writer = new PrintWriter(new FileWriter(FILE))) {
                writer.println(GSON.toJson(root));
            }
        } catch (Throwable ignored) {
        }
    }

    public static float clampScale(float scale) {
        if (Float.isNaN(scale) || Float.isInfinite(scale)) {
            return 1.0f;
        }
        return Math.max(0.5f, Math.min(2.5f, scale));
    }
}
