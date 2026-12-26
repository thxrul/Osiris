package myau.property.properties;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import myau.property.Property;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;

public class ItemSelectorProperty extends Property<String> {
    public static final class ItemEntry {
        public final String id;
        public final String displayName;
        public boolean enabled;
        public boolean autoColor;
        public int customColor;

        public ItemEntry(String id, String displayName, boolean enabled, boolean autoColor, int customColor) {
            this.id = id;
            this.displayName = displayName;
            this.enabled = enabled;
            this.autoColor = autoColor;
            this.customColor = customColor & 0xFFFFFF;
        }
    }

    private final List<ItemEntry> entries = new ArrayList<>();
    private final Map<String, ItemEntry> entriesById = new LinkedHashMap<>();
    private int selectedEntryIndex = 0;

    public ItemSelectorProperty(String name) {
        this(name, null);
    }

    public ItemSelectorProperty(String name, BooleanSupplier visibleChecker) {
        super(name, "", visibleChecker);
        this.registerDefaults();
    }

    private void registerDefaults() {
        // Enabled by default
        this.addEntry("emerald", "Emerald", true, 0x55FF55);
        this.addEntry("diamond", "Diamond", true, 0x55FFFF);
        this.addEntry("gold_ingot", "Gold Ingot", true, 0xFFFF55);
        this.addEntry("iron_ingot", "Iron Ingot", true, 0xFFFFFF);

        // Disabled by default
        this.addEntry("golden_apple", "Golden Apple", false, 0xFFD700);
        this.addEntry("ender_pearl", "Ender Pearl", false, 0x25B29A);
        this.addEntry("arrow", "Arrow", false, 0xCCCCCC);
        this.addEntry("fire_charge", "Fire Charge", false, 0xFF6B35);
        this.addEntry("diamond_sword", "Diamond Sword", false, 0x55FFFF);
        this.addEntry("iron_sword", "Iron Sword", false, 0xE0E0E0);
        this.addEntry("stone_sword", "Stone Sword", false, 0x9E9E9E);
        this.addEntry("bow", "Bow", false, 0xB8864B);
        this.addEntry("tnt", "TNT", false, 0xFF4B4B);
        this.addEntry("obsidian", "Obsidian", false, 0x4B2E6B);
        this.addEntry("wool", "Wool", false, 0xEAEAEA);
        this.addEntry("snowball", "Snowball", false, 0xF0F8FF);
        this.addEntry("egg", "Egg", false, 0xF5E6C4);
        this.addEntry("potion", "Potion", false, 0xB86BFF);
        this.addEntry("golden_carrot", "Golden Carrot", false, 0xFFCA3A);
        this.addEntry("diamond_helmet", "Diamond Helmet", false, 0x55FFFF);
        this.addEntry("diamond_chestplate", "Diamond Chestplate", false, 0x55FFFF);
        this.addEntry("diamond_leggings", "Diamond Leggings", false, 0x55FFFF);
        this.addEntry("diamond_boots", "Diamond Boots", false, 0x55FFFF);
        this.addEntry("emerald_block", "Emerald Block", false, 0x2ECC71);
        this.addEntry("diamond_block", "Diamond Block", false, 0x00D2FF);
        this.addEntry("gold_block", "Gold Block", false, 0xF1C40F);
        this.addEntry("iron_block", "Iron Block", false, 0xD5DBDB);
    }

    private void addEntry(String id, String displayName, boolean enabled, int customColor) {
        ItemEntry entry = new ItemEntry(id, displayName, enabled, true, customColor);
        this.entries.add(entry);
        this.entriesById.put(id, entry);
    }

    public List<ItemEntry> getEntries() {
        return Collections.unmodifiableList(this.entries);
    }

    public int getSelectedEntryIndex() {
        return this.selectedEntryIndex;
    }

    public void setSelectedEntryIndex(int index) {
        if (this.entries.isEmpty()) {
            this.selectedEntryIndex = 0;
            return;
        }
        this.selectedEntryIndex = Math.max(0, Math.min(this.entries.size() - 1, index));
    }

    public ItemEntry getSelectedEntry() {
        if (this.entries.isEmpty()) {
            return null;
        }
        return this.entries.get(this.selectedEntryIndex);
    }

    public int getEnabledCount() {
        int count = 0;
        for (ItemEntry entry : this.entries) {
            if (entry.enabled) {
                count++;
            }
        }
        return count;
    }

    public void setItemEnabled(String id, boolean enabled) {
        ItemEntry entry = this.findEntry(id);
        if (entry != null) {
            entry.enabled = enabled;
        }
    }

    public void setItemAutoColor(String id, boolean autoColor) {
        ItemEntry entry = this.findEntry(id);
        if (entry != null) {
            entry.autoColor = autoColor;
        }
    }

    public void setItemCustomColor(String id, int rgb) {
        ItemEntry entry = this.findEntry(id);
        if (entry != null) {
            entry.customColor = rgb & 0xFFFFFF;
            entry.autoColor = false;
        }
    }

    public ItemEntry matchItem(Item item) {
        if (item == null) {
            return null;
        }
        String registryPath = resolveRegistryPath(item);
        if (registryPath == null || registryPath.isEmpty()) {
            return null;
        }
        return this.matchRegistryName(registryPath);
    }

    public ItemEntry matchRegistryName(String registryName) {
        String normalized = normalizeId(registryName);
        if (normalized == null) {
            return null;
        }
        ItemEntry exact = this.entriesById.get(normalized);
        if (exact != null) {
            return exact;
        }
        String group = resolveGroupId(normalized);
        return group != null ? this.entriesById.get(group) : null;
    }

    private ItemEntry findEntry(String id) {
        String normalized = normalizeId(id);
        return normalized == null ? null : this.entriesById.get(normalized);
    }

    private static String normalizeId(String raw) {
        if (raw == null) {
            return null;
        }
        String id = raw.trim().toLowerCase(Locale.ROOT);
        if (id.startsWith("minecraft:")) {
            id = id.substring("minecraft:".length());
        }
        return id.isEmpty() ? null : id;
    }

    private static String resolveRegistryPath(Item item) {
        try {
            if (Item.itemRegistry != null) {
                Object key = Item.itemRegistry.getNameForObject(item);
                if (key instanceof ResourceLocation) {
                    return normalizeId(((ResourceLocation) key).getResourcePath());
                }
                if (key != null) {
                    return normalizeId(key.toString());
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static String resolveGroupId(String path) {
        switch (path) {
            case "emerald_ore":
            case "emerald_block":
                return "emerald";
            case "diamond_ore":
            case "diamond_block":
                return "diamond";
            case "gold_ore":
            case "gold_nugget":
            case "gold_block":
                return "gold_ingot";
            case "iron_ore":
            case "iron_block":
                return "iron_ingot";
            default:
                return null;
        }
    }

    @Override
    public String getValuePrompt() {
        return "item_id [on|off]";
    }

    @Override
    public String formatValue() {
        return this.getEnabledCount() + " selected";
    }

    @Override
    public boolean parseString(String string) {
        if (string == null) {
            return false;
        }
        String trimmed = string.trim();
        if (trimmed.isEmpty()) {
            return false;
        }
        String[] parts = trimmed.split("\\s+");
        ItemEntry entry = this.findEntry(parts[0]);
        if (entry == null) {
            return false;
        }
        if (parts.length == 1) {
            entry.enabled = !entry.enabled;
            return true;
        }
        String state = parts[1].toLowerCase(Locale.ROOT);
        if (state.equals("on") || state.equals("true") || state.equals("1")
                || state.equals("enable") || state.equals("enabled")) {
            entry.enabled = true;
            return true;
        }
        if (state.equals("off") || state.equals("false") || state.equals("0")
                || state.equals("disable") || state.equals("disabled")) {
            entry.enabled = false;
            return true;
        }
        return false;
    }

    @Override
    public void write(JsonObject jsonObject) {
        JsonObject itemsObj = new JsonObject();
        for (ItemEntry entry : this.entries) {
            JsonObject entryObj = new JsonObject();
            entryObj.addProperty("enabled", entry.enabled);
            entryObj.addProperty("auto", entry.autoColor);
            entryObj.addProperty("color", String.format(Locale.ROOT, "%06X", entry.customColor & 0xFFFFFF));
            itemsObj.add(entry.id, entryObj);
        }
        jsonObject.add(this.getName(), itemsObj);
    }

    @Override
    public boolean read(JsonObject jsonObject) {
        if (jsonObject == null || !jsonObject.has(this.getName())) {
            return false;
        }
        JsonElement rootElement = jsonObject.get(this.getName());
        if (rootElement == null || !rootElement.isJsonObject()) {
            return false;
        }
        JsonObject itemsObj = rootElement.getAsJsonObject();
        boolean updated = false;
        for (Map.Entry<String, JsonElement> mapEntry : itemsObj.entrySet()) {
            ItemEntry entry = this.findEntry(mapEntry.getKey());
            JsonElement value = mapEntry.getValue();
            if (entry == null || value == null || !value.isJsonObject()) {
                continue;
            }
            JsonObject entryObj = value.getAsJsonObject();
            if (entryObj.has("enabled") && entryObj.get("enabled").isJsonPrimitive()
                    && entryObj.get("enabled").getAsJsonPrimitive().isBoolean()) {
                entry.enabled = entryObj.get("enabled").getAsBoolean();
                updated = true;
            }
            if (entryObj.has("auto") && entryObj.get("auto").isJsonPrimitive()
                    && entryObj.get("auto").getAsJsonPrimitive().isBoolean()) {
                entry.autoColor = entryObj.get("auto").getAsBoolean();
                updated = true;
            }
            if (entryObj.has("color") && entryObj.get("color").isJsonPrimitive()) {
                Integer parsed = parseHexColor(entryObj.get("color").getAsString());
                if (parsed != null) {
                    entry.customColor = parsed;
                    updated = true;
                }
            }
        }
        return updated || itemsObj.entrySet().isEmpty();
    }

    private static Integer parseHexColor(String raw) {
        if (raw == null) {
            return null;
        }
        String hex = raw.trim();
        if (hex.startsWith("#")) {
            hex = hex.substring(1);
        }
        if (hex.length() == 8) {
            hex = hex.substring(2);
        }
        if (hex.length() != 6) {
            return null;
        }
        try {
            return Integer.parseInt(hex, 16) & 0xFFFFFF;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
