package myau.config;

import com.google.gson.*;
import myau.Myau;
import myau.mixin.IAccessorMinecraft;
import myau.module.Module;
import myau.util.ChatUtil;
import myau.property.Property;
import net.minecraft.client.Minecraft;

import java.io.*;
import java.util.ArrayList;
import java.util.Map;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;

public class Config {
    public static Minecraft mc = Minecraft.getMinecraft();
    public static Gson gson = new GsonBuilder().setPrettyPrinting().create();
    public String name;
    public File file;

    public static String lastConfig = "default";

    public Config(String name, boolean newConfig) {
        this.name = name;
        lastConfig = name;
        if (name.equals("!") || name.equals("default")) {
            this.name = "default";
        }
        this.file = new File("./config/Osiris/", String.format("%s.json", this.name));
        try {
            file.getParentFile().mkdirs();
            if (newConfig) {
                ((IAccessorMinecraft) mc).getLogger().info(String.format("Created: %s", this.file.getName()));
            }
        } catch (Exception e) {
            ((IAccessorMinecraft) mc).getLogger().error(e.getMessage());
        }
    }

    public void load() {
        try {

            if (!file.exists()) {
                ChatUtil.sendFormatted(String.format("%sConfig file not found (&c&o%s&r). Creating default config...&r", Myau.clientName, file.getName()));
                save();
                return;
            }

            JsonElement parsed;
            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                parsed = new JsonParser().parse(reader);
            }
            if (parsed == null || !parsed.isJsonObject()) {
                ChatUtil.sendFormatted(String.format("%sInvalid config format (&c&o%s&r)&r", Myau.clientName, file.getName()));
                return;
            }

            JsonObject jsonObject = parsed.getAsJsonObject();
            for (Module module : Myau.moduleManager.allModules()) {
                JsonElement moduleObj = findModuleObject(jsonObject, module.getName());
                if (moduleObj != null && moduleObj.isJsonObject()) {
                    JsonObject object = moduleObj.getAsJsonObject();

                    ArrayList<Property<?>> list = Myau.propertyManager.properties.get(module);
                    if (list != null) {
                        for (Property<?> property : list) {
                            JsonObject source = findPropertyObject(object, property.getName());
                            if (source != null) {
                                try {
                                    property.read(source);
                                } catch (Exception e) {
                                    ((IAccessorMinecraft) mc).getLogger().warn(String.format("Failed to load property %s for module %s", property.getName(), module.getName()));
                                }
                            }
                        }
                    }

                    if (object.has("key")) {
                        JsonElement key = object.get("key");
                        if (key != null && key.isJsonPrimitive()) {
                            module.setKey(key.getAsInt());
                        }
                    }

                    if (object.has("holdBind")) {
                        JsonElement holdBind = object.get("holdBind");
                        if (holdBind != null && holdBind.isJsonPrimitive()) {
                            module.setBindMode(holdBind.getAsBoolean() ? Module.BindMode.HOLD : Module.BindMode.TOGGLE);
                        }
                    }

                    if (object.has("hidden")) {
                        JsonElement hidden = object.get("hidden");
                        if (hidden != null && hidden.isJsonPrimitive()) {
                            module.setHidden(hidden.getAsBoolean());
                        }
                    }

                    if (object.has("toggled")) {
                        JsonElement toggled = object.get("toggled");
                        if (toggled != null && toggled.isJsonPrimitive()) {
                            module.setEnabled(toggled.getAsBoolean());
                        }
                    }
                }
            }
            ChatUtil.sendFormatted(String.format("%sConfig has been loaded (&a&o%s&r)&r", Myau.clientName, file.getName()));
        } catch (FileNotFoundException e) {
            ChatUtil.sendFormatted(String.format("%sConfig file not found (&c&o%s&r)&r", Myau.clientName, file.getName()));
        } catch (JsonSyntaxException e) {
            ChatUtil.sendFormatted(String.format("%sConfig has invalid JSON syntax (&c&o%s&r)&r", Myau.clientName, file.getName()));
            ((IAccessorMinecraft) mc).getLogger().error("JSON Syntax Error: " + e.getMessage());
        } catch (Exception e) {
            ((IAccessorMinecraft) mc).getLogger().error("Error loading config: " + e.getMessage());
            ChatUtil.sendFormatted(String.format("%sConfig couldn't be loaded (&c&o%s&r)&r", Myau.clientName, file.getName()));
        }
    }

    public void save() {
        try {
            if (!file.getParentFile().exists()) {
                file.getParentFile().mkdirs();
            }

            JsonObject object = new JsonObject();
            for (Module module : Myau.moduleManager.allModules()) {
                JsonObject moduleObject = new JsonObject();
                moduleObject.addProperty("toggled", module.isEnabled());
                moduleObject.addProperty("key", module.getKey());
                moduleObject.addProperty("holdBind", module.isHoldBind());
                moduleObject.addProperty("hidden", module.isHidden());

                ArrayList<Property<?>> list = Myau.propertyManager.properties.get(module);
                if (list != null) {
                    for (Property<?> property : list) {
                        try {
                            property.write(moduleObject);
                        } catch (Exception e) {
                            ((IAccessorMinecraft) mc).getLogger().warn(String.format("Failed to save property %s for module %s", property.getName(), module.getName()));
                        }
                    }
                }
                object.add(module.getName(), moduleObject);
            }

            writeJson(file, object);
            ChatUtil.sendFormatted(String.format("%sConfig has been saved (&a&o%s&r)&r", Myau.clientName, file.getName()));
        } catch (IOException e) {
            ((IAccessorMinecraft) mc).getLogger().error("Error saving config: " + e.getMessage());
            ChatUtil.sendFormatted(String.format("%sConfig couldn't be saved (&c&o%s&r)&r", Myau.clientName, file.getName()));
        }
    }

    public static final class ConfigMeta {
        public final String name;
        public final String displayName;
        public final String iconId;

        public ConfigMeta(String name, String displayName, String iconId) {
            this.name = name;
            this.displayName = (displayName == null || displayName.trim().isEmpty()) ? name : displayName.trim();
            this.iconId = (iconId == null || iconId.trim().isEmpty()) ? "minecraft:grass" : iconId.trim();
        }
    }

    public void saveWithMeta(String displayName, String iconId) {
        try {
            if (!file.getParentFile().exists()) {
                file.getParentFile().mkdirs();
            }

            JsonObject object = new JsonObject();
            JsonObject meta = new JsonObject();
            meta.addProperty("displayName", (displayName == null || displayName.trim().isEmpty()) ? this.name : displayName.trim());
            meta.addProperty("icon", (iconId == null || iconId.trim().isEmpty()) ? "minecraft:grass" : iconId.trim());
            object.add("_meta", meta);

            for (Module module : Myau.moduleManager.allModules()) {
                JsonObject moduleObject = new JsonObject();
                moduleObject.addProperty("toggled", module.isEnabled());
                moduleObject.addProperty("key", module.getKey());
                moduleObject.addProperty("holdBind", module.isHoldBind());
                moduleObject.addProperty("hidden", module.isHidden());

                ArrayList<Property<?>> list = Myau.propertyManager.properties.get(module);
                if (list != null) {
                    for (Property<?> property : list) {
                        try {
                            property.write(moduleObject);
                        } catch (Exception e) {
                            ((IAccessorMinecraft) mc).getLogger().warn(String.format("Failed to save property %s for module %s", property.getName(), module.getName()));
                        }
                    }
                }
                object.add(module.getName(), moduleObject);
            }

            writeJson(file, object);
            ChatUtil.sendFormatted(String.format("%sConfig has been saved (&a&o%s&r)&r", Myau.clientName, file.getName()));
        } catch (IOException e) {
            ((IAccessorMinecraft) mc).getLogger().error("Error saving config: " + e.getMessage());
            ChatUtil.sendFormatted(String.format("%sConfig couldn't be saved (&c&o%s&r)&r", Myau.clientName, file.getName()));
        }
    }

    public static ConfigMeta readMeta(String configName) {
        File cfgFile = new File("./config/Osiris/", String.format("%s.json", configName));
        if (!cfgFile.exists()) {
            return new ConfigMeta(configName, configName, "minecraft:grass");
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(cfgFile))) {
            JsonElement parsed = new JsonParser().parse(reader);
            if (parsed != null && parsed.isJsonObject()) {
                JsonObject obj = parsed.getAsJsonObject();
                if (obj.has("_meta") && obj.get("_meta").isJsonObject()) {
                    JsonObject meta = obj.getAsJsonObject("_meta");
                    String dn = meta.has("displayName") ? meta.get("displayName").getAsString() : configName;
                    String icon = meta.has("icon") ? meta.get("icon").getAsString() : "minecraft:grass";
                    return new ConfigMeta(configName, dn, icon);
                }
            }
        } catch (Throwable ignored) {
        }
        return new ConfigMeta(configName, configName, "minecraft:grass");
    }

    public static ArrayList<ConfigMeta> listConfigs() {
        ArrayList<ConfigMeta> result = new ArrayList<>();
        File dir = new File("./config/Osiris/");
        if (!dir.exists() || !dir.isDirectory()) {
            return result;
        }
        File[] files = dir.listFiles((d, name) -> name.endsWith(".json")
                && !name.equalsIgnoreCase("menu.json")
                && !name.equalsIgnoreCase("hud_layout.json"));
        if (files == null) {
            return result;
        }
        java.util.Arrays.sort(files, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        for (File f : files) {
            String base = f.getName().substring(0, f.getName().length() - 5);
            result.add(readMeta(base));
        }
        return result;
    }

    public static boolean deleteConfig(String configName) {
        if (configName == null || configName.trim().isEmpty()) {
            return false;
        }
        File cfgFile = new File("./config/Osiris/", String.format("%s.json", configName));
        return cfgFile.exists() && cfgFile.delete();
    }

    static void writeJson(File destination, JsonObject object) throws IOException {
        Path target = destination.toPath().toAbsolutePath();
        Path temporary = Files.createTempFile(target.getParent(), "myau-config-", ".tmp");
        try {
            // Writer propagates I/O failures; PrintWriter silently swallowed them.
            try (Writer writer = new FileWriter(temporary.toFile())) {
                gson.toJson(object, writer);
            }
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    static JsonElement findModuleObject(JsonObject root, String moduleName) {
        JsonElement exact = root.get(moduleName);
        if (exact != null) {
            return exact;
        }
        for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(moduleName)) {
                return entry.getValue();
            }
        }
        return null;
    }

    static JsonObject findPropertyObject(JsonObject moduleObject, String propertyName) {
        if (moduleObject.has(propertyName)) {
            return moduleObject;
        }
        String target = normalize(propertyName);
        for (Map.Entry<String, JsonElement> entry : moduleObject.entrySet()) {
            if (normalize(entry.getKey()).equalsIgnoreCase(target)) {
                JsonObject temp = new JsonObject();
                temp.add(propertyName, entry.getValue());
                return temp;
            }
        }
        return null;
    }

    private static String normalize(String value) {
        return value.replace("-", "").replace("_", "").replace(" ", "");
    }
}
