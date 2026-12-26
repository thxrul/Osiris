package myau.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

/** Persists the selected main menu style: Vanilla (default) or Osiris. */
public final class MenuConfig {
    private static final File FILE = new File("./config/Osiris/menu.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static boolean loaded;
    private static boolean osirisMenu;

    private MenuConfig() {
    }

    public static synchronized void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        osirisMenu = false;

        if (!FILE.exists()) {
            return;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(FILE))) {
            JsonElement parsed = new JsonParser().parse(reader);
            if (parsed != null && parsed.isJsonObject()) {
                JsonObject object = parsed.getAsJsonObject();
                if (object.has("osirisMenu")) {
                    osirisMenu = object.get("osirisMenu").getAsBoolean();
                } else if (object.has("menuMode")) {
                    osirisMenu = "osiris".equalsIgnoreCase(object.get("menuMode").getAsString());
                }
            }
        } catch (Exception ignored) {
            osirisMenu = false;
        }
    }

    public static synchronized boolean isOsirisMenu() {
        load();
        return osirisMenu;
    }

    public static synchronized void setOsirisMenu(boolean enabled) {
        load();
        osirisMenu = enabled;
    }

    public static synchronized boolean toggleMenuMode() {
        load();
        osirisMenu = !osirisMenu;
        save();
        return osirisMenu;
    }

    public static synchronized void save() {
        try {
            File parent = FILE.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }

            JsonObject object = new JsonObject();
            object.addProperty("osirisMenu", osirisMenu);
            object.addProperty("menuMode", osirisMenu ? "osiris" : "vanilla");

            try (PrintWriter writer = new PrintWriter(new FileWriter(FILE))) {
                writer.println(GSON.toJson(object));
            }
        } catch (IOException ignored) {
        }
    }
}
