package myau.ui.impl.clickgui.minimal;

import myau.config.Config;
import myau.util.font.impl.FontRenderer;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatAllowedCharacters;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Osiris Config Menu opened from the player-head button at the bottom of the ClickGUI rail.
 * Lets users create/save configs with custom names and Minecraft block icons.
 */
public class OsirisConfigMenu extends GuiScreen {
    private static final float PANEL_W = 460f;
    private static final float PANEL_H = 340f;
    private static final float PAD = 14f;
    private static final float ROW_H = 36f;
    private static final float ROW_GAP = 6f;

    private static final Block[] PICKER_BLOCKS = {
            Blocks.grass, Blocks.diamond_block, Blocks.emerald_block, Blocks.gold_block,
            Blocks.iron_block, Blocks.redstone_block, Blocks.lapis_block, Blocks.obsidian,
            Blocks.end_stone, Blocks.wool, Blocks.bed, Blocks.tnt,
            Blocks.ender_chest, Blocks.chest, Blocks.anvil, Blocks.beacon,
            Blocks.bookshelf, Blocks.slime_block, Blocks.packed_ice, Blocks.glowstone,
            Blocks.sea_lantern, Blocks.quartz_block, Blocks.nether_brick, Blocks.brick_block,
            Blocks.crafting_table, Blocks.furnace, Blocks.enchanting_table, Blocks.sponge,
            Blocks.pumpkin, Blocks.melon_block, Blocks.cake, Blocks.dragon_egg
    };

    private final GuiScreen parent;
    private final List<Config.ConfigMeta> configs = new ArrayList<>();
    private String nameInput = "";
    private boolean inputFocused;
    private String selectedIconId = "minecraft:diamond_block";
    private boolean pickerOpen;
    private float scroll;
    private String statusText = "";
    private long statusUntil;

    private float px, py;

    public OsirisConfigMenu(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        MinimalTheme.markFontsReady();
        Keyboard.enableRepeatEvents(true);
        px = (this.width - PANEL_W) * 0.5f;
        py = (this.height - PANEL_H) * 0.5f;
        refreshConfigs();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private void refreshConfigs() {
        configs.clear();
        configs.addAll(Config.listConfigs());
    }

    private void setStatus(String text) {
        this.statusText = text;
        this.statusUntil = System.currentTimeMillis() + 2200L;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        MinimalTheme.markFontsReady();
        int accent = MinimalTheme.resolveTargetAccent();

        // Dimmed backdrop behind modal.
        drawRect(0, 0, this.width, this.height, 0x7A090A0F);

        px = (this.width - PANEL_W) * 0.5f;
        py = (this.height - PANEL_H) * 0.5f;

        MinimalRenderer.drawShadow(px, py, PANEL_W, PANEL_H, 12f, 20f, 0.55f);
        MinimalRenderer.drawRoundedRectBorder(px, py, PANEL_W, PANEL_H, MinimalTheme.panelRadius(), 1f,
                MinimalTheme.windowBg(MinimalTheme.isAstolfo()), MinimalTheme.windowBorder());

        FontRenderer titleFont = MinimalTheme.titleFont();
        FontRenderer bodyFont = MinimalTheme.bodyFont();
        FontRenderer smallFont = MinimalTheme.smallFont();

        // Header.
        MinimalTheme.drawText(titleFont, "Configs", px + PAD, py + 14f, MinimalTheme.textPrimary());
        if (System.currentTimeMillis() < statusUntil && !statusText.isEmpty()) {
            float sw = MinimalTheme.textWidth(smallFont, statusText);
            MinimalTheme.drawText(smallFont, statusText, px + PANEL_W - PAD - 28f - sw, py + 17f, MinimalTheme.lighten(accent, 0.25f));
        }

        // Close button (X).
        float closeX = px + PANEL_W - PAD - 20f;
        float closeY = py + 11f;
        boolean closeHover = over(mouseX, mouseY, closeX, closeY, 20f, 20f);
        MinimalRenderer.drawRoundedRectBorder(closeX, closeY, 20f, 20f, 5f, 1f,
                closeHover ? MinimalTheme.cardBg(true) : MinimalTheme.controlBg(),
                closeHover ? MinimalTheme.withAlpha(accent, 0.65f) : MinimalTheme.windowBorder());
        MinimalRenderer.drawLine(closeX + 6f, closeY + 6f, closeX + 14f, closeY + 14f, 1.3f, MinimalTheme.textSecondary());
        MinimalRenderer.drawLine(closeX + 14f, closeY + 6f, closeX + 6f, closeY + 14f, 1.3f, MinimalTheme.textSecondary());

        // Save/Create bar: [Block Icon] [Config name input...] [Save]
        float barY = py + 42f;
        float iconBtnX = px + PAD;
        float iconBtnSize = 28f;
        boolean iconHover = over(mouseX, mouseY, iconBtnX, barY, iconBtnSize, iconBtnSize);
        MinimalRenderer.drawRoundedRectBorder(iconBtnX, barY, iconBtnSize, iconBtnSize, 6f, 1f,
                pickerOpen ? MinimalTheme.cardBg(true) : MinimalTheme.controlBg(),
                (pickerOpen || iconHover) ? MinimalTheme.withAlpha(accent, 0.78f) : MinimalTheme.windowBorder());
        drawBlockIcon(resolveBlock(selectedIconId), iconBtnX + 6f, barY + 6f);

        float saveW = 64f;
        float inputX = iconBtnX + iconBtnSize + 8f;
        float inputW = PANEL_W - PAD * 2f - iconBtnSize - saveW - 16f;
        int inputBorder = inputFocused ? MinimalTheme.withAlpha(accent, 0.8f) : MinimalTheme.windowBorder();
        MinimalRenderer.drawRoundedRectBorder(inputX, barY, inputW, 28f, 6f, 1f, MinimalTheme.controlBg(), inputBorder);
        boolean blink = inputFocused && ((System.currentTimeMillis() / 450L) & 1L) == 0L;
        String shown = nameInput.isEmpty()
                ? (blink ? "| Config name..." : "Config name...")
                : MinimalTheme.fit(bodyFont, nameInput + (blink ? "|" : ""), inputW - 16f);
        MinimalTheme.drawText(bodyFont, shown, inputX + 8f, barY + 9f,
                nameInput.isEmpty() ? MinimalTheme.textDisabled() : MinimalTheme.textPrimary());

        float saveX = inputX + inputW + 8f;
        boolean saveHover = over(mouseX, mouseY, saveX, barY, saveW, 28f);
        MinimalRenderer.drawRoundedRectBorder(saveX, barY, saveW, 28f, 6f, 1f,
                saveHover ? MinimalTheme.withAlpha(accent, 0.38f) : MinimalTheme.withAlpha(accent, 0.22f),
                MinimalTheme.withAlpha(accent, saveHover ? 0.9f : 0.55f));
        float saveTw = MinimalTheme.textWidth(bodyFont, "Save");
        MinimalTheme.drawText(bodyFont, "Save", saveX + (saveW - saveTw) * 0.5f, barY + 9f, MinimalTheme.textPrimary());

        // Saved configs list.
        float listY = barY + 40f;
        float listH = PANEL_H - (listY - py) - PAD;
        if (configs.isEmpty()) {
            String empty = "No saved configs yet";
            float ew = MinimalTheme.textWidth(bodyFont, empty);
            MinimalTheme.drawText(bodyFont, empty, px + (PANEL_W - ew) * 0.5f, listY + 40f, MinimalTheme.textDisabled());
        } else {
            float ry = listY - scroll;
            float listBottom = listY + listH;
            for (Config.ConfigMeta meta : configs) {
                if (ry + ROW_H >= listY && ry <= listBottom) {
                    boolean active = meta.name.equalsIgnoreCase(Config.lastConfig);
                    int rowBorder = active ? MinimalTheme.withAlpha(accent, 0.55f) : MinimalTheme.CARD_BORDER_DISABLED;
                    MinimalRenderer.drawRoundedRectBorder(px + PAD, ry, PANEL_W - PAD * 2f, ROW_H, 7f, 1f,
                            active ? MinimalTheme.cardBg(true) : MinimalTheme.cardBg(false), rowBorder);

                    drawBlockIcon(resolveBlock(meta.iconId), px + PAD + 9f, ry + 10f);

                    float textX = px + PAD + 32f;
                    MinimalTheme.drawText(bodyFont, MinimalTheme.fit(bodyFont, meta.displayName, 210f), textX, ry + 8f,
                            active ? MinimalTheme.textPrimary() : MinimalTheme.textSecondary());
                    MinimalTheme.drawText(smallFont, meta.name + ".json", textX, ry + 20f, MinimalTheme.textDisabled());

                    float btnY = ry + 8f;
                    float delX = px + PANEL_W - PAD - 28f;
                    float loadX = delX - 54f;
                    float ovwX = loadX - 54f;

                    drawMiniButton(ovwX, btnY, 48f, 20f, "Save", mouseX, mouseY, accent, false, smallFont);
                    drawMiniButton(loadX, btnY, 48f, 20f, "Load", mouseX, mouseY, accent, true, smallFont);
                    drawMiniButton(delX, btnY, 22f, 20f, "X", mouseX, mouseY, 0xFFFF5555, false, smallFont);
                }
                ry += ROW_H + ROW_GAP;
            }
        }

        // In-game Minecraft Block Icon Picker popover.
        if (pickerOpen) {
            drawBlockPicker(iconBtnX, barY + iconBtnSize + 6f, mouseX, mouseY, accent, smallFont);
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void drawBlockPicker(float x, float y, int mx, int my, int accent, FontRenderer smallFont) {
        int cols = 8;
        int cell = 24;
        int gap = 4;
        int rows = (PICKER_BLOCKS.length + cols - 1) / cols;
        float pad = 8f;
        float w = cols * cell + (cols - 1) * gap + pad * 2f;
        float h = rows * cell + (rows - 1) * gap + pad * 2f + 16f;

        MinimalRenderer.drawShadow(x, y, w, h, 8f, 14f, 0.58f);
        MinimalRenderer.drawRoundedRectBorder(x, y, w, h, 8f, 1f, MinimalTheme.popoverBg(),
                MinimalTheme.withAlpha(accent, 0.45f));
        MinimalTheme.drawText(smallFont, "Select block icon", x + pad, y + 6f, MinimalTheme.textSecondary());

        float gx0 = x + pad;
        float gy0 = y + 20f;
        for (int i = 0; i < PICKER_BLOCKS.length; i++) {
            int col = i % cols;
            int row = i / cols;
            float cx = gx0 + col * (cell + gap);
            float cy = gy0 + row * (cell + gap);
            Block b = PICKER_BLOCKS[i];
            String id = blockId(b);
            boolean selected = id.equalsIgnoreCase(selectedIconId);
            boolean hover = over(mx, my, cx, cy, cell, cell);
            MinimalRenderer.drawRoundedRectBorder(cx, cy, cell, cell, 5f, 1f,
                    hover ? MinimalTheme.cardBg(true) : MinimalTheme.controlBg(),
                    selected ? accent : (hover ? MinimalTheme.withAlpha(accent, 0.55f) : MinimalTheme.windowBorder()));
            drawBlockIcon(b, cx + 4f, cy + 4f);
        }
    }

    private void drawMiniButton(float x, float y, float w, float h, String label, int mx, int my, int accent, boolean primary, FontRenderer font) {
        boolean hover = over(mx, my, x, y, w, h);
        int bg = primary
                ? (hover ? MinimalTheme.withAlpha(accent, 0.42f) : MinimalTheme.withAlpha(accent, 0.22f))
                : (hover ? MinimalTheme.cardBg(true) : MinimalTheme.controlBg());
        int border = primary
                ? MinimalTheme.withAlpha(accent, hover ? 0.9f : 0.55f)
                : (hover ? MinimalTheme.withAlpha(accent, 0.6f) : MinimalTheme.windowBorder());
        MinimalRenderer.drawRoundedRectBorder(x, y, w, h, 4.5f, 1f, bg, border);
        float tw = MinimalTheme.textWidth(font, label);
        float th = MinimalTheme.textHeight(font);
        MinimalTheme.drawText(font, label, x + (w - tw) * 0.5f, y + (h - th) * 0.5f + 0.5f,
                hover ? MinimalTheme.textPrimary() : MinimalTheme.textSecondary());
    }

    private void drawBlockIcon(Block block, float x, float y) {
        if (block == null || this.mc == null || this.mc.getRenderItem() == null) {
            return;
        }
        ItemStack stack = resolveIconStack(block);
        if (stack == null || stack.getItem() == null) {
            return;
        }
        GlStateManager.pushMatrix();
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.enableDepth();
        GlStateManager.enableRescaleNormal();
        GlStateManager.color(1f, 1f, 1f, 1f);
        try {
            this.mc.getRenderItem().renderItemIntoGUI(stack, Math.round(x), Math.round(y));
        } finally {
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableRescaleNormal();
            GlStateManager.disableLighting();
            GlStateManager.disableDepth();
            GlStateManager.popMatrix();
        }
    }

    private static ItemStack resolveIconStack(Block block) {
        if (block == Blocks.bed) {
            return new ItemStack(Items.bed, 1, 0);
        }
        if (block == Blocks.cake) {
            return new ItemStack(Items.cake, 1, 0);
        }
        if (block == Blocks.dragon_egg) {
            Item eggItem = Item.getItemFromBlock(Blocks.dragon_egg);
            return eggItem != null ? new ItemStack(eggItem, 1, 0) : new ItemStack(Items.ender_eye, 1, 0);
        }
        Item item = Item.getItemFromBlock(block);
        return item != null ? new ItemStack(item, 1, 0) : new ItemStack(Items.diamond, 1, 0);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (button != 0) {
            super.mouseClicked(mouseX, mouseY, button);
            return;
        }

        float barY = py + 42f;
        float iconBtnX = px + PAD;
        float iconBtnSize = 28f;

        if (pickerOpen) {
            int cols = 8;
            int cell = 24;
            int gap = 4;
            float gx0 = iconBtnX + 8f;
            float gy0 = barY + iconBtnSize + 6f + 20f;
            for (int i = 0; i < PICKER_BLOCKS.length; i++) {
                float cx = gx0 + (i % cols) * (cell + gap);
                float cy = gy0 + (i / cols) * (cell + gap);
                if (over(mouseX, mouseY, cx, cy, cell, cell)) {
                    selectedIconId = blockId(PICKER_BLOCKS[i]);
                    pickerOpen = false;
                    return;
                }
            }
            pickerOpen = false;
            return;
        }

        // Close button.
        float closeX = px + PANEL_W - PAD - 20f;
        float closeY = py + 11f;
        if (over(mouseX, mouseY, closeX, closeY, 20f, 20f) || !over(mouseX, mouseY, px, py, PANEL_W, PANEL_H)) {
            this.mc.displayGuiScreen(this.parent);
            return;
        }

        // Block icon picker button.
        if (over(mouseX, mouseY, iconBtnX, barY, iconBtnSize, iconBtnSize)) {
            pickerOpen = !pickerOpen;
            inputFocused = false;
            return;
        }

        // Name input.
        float saveW = 64f;
        float inputX = iconBtnX + iconBtnSize + 8f;
        float inputW = PANEL_W - PAD * 2f - iconBtnSize - saveW - 16f;
        if (over(mouseX, mouseY, inputX, barY, inputW, 28f)) {
            inputFocused = true;
            return;
        }
        inputFocused = false;

        // Save new config button.
        float saveX = inputX + inputW + 8f;
        if (over(mouseX, mouseY, saveX, barY, saveW, 28f)) {
            saveNewConfig();
            return;
        }

        // Saved config rows.
        float listY = barY + 40f;
        float listH = PANEL_H - (listY - py) - PAD;
        if (over(mouseX, mouseY, px + PAD, listY, PANEL_W - PAD * 2f, listH)) {
            float ry = listY - scroll;
            for (Config.ConfigMeta meta : configs) {
                if (over(mouseX, mouseY, px + PAD, ry, PANEL_W - PAD * 2f, ROW_H)) {
                    float btnY = ry + 8f;
                    float delX = px + PANEL_W - PAD - 28f;
                    float loadX = delX - 54f;
                    float ovwX = loadX - 54f;
                    if (over(mouseX, mouseY, ovwX, btnY, 48f, 20f)) {
                        new Config(meta.name, false).saveWithMeta(meta.displayName, selectedIconId);
                        refreshConfigs();
                        setStatus("Saved " + meta.displayName);
                        return;
                    }
                    if (over(mouseX, mouseY, loadX, btnY, 48f, 20f)) {
                        new Config(meta.name, false).load();
                        setStatus("Loaded " + meta.displayName);
                        return;
                    }
                    if (over(mouseX, mouseY, delX, btnY, 22f, 20f)) {
                        if (Config.deleteConfig(meta.name)) {
                            refreshConfigs();
                            setStatus("Deleted " + meta.displayName);
                        }
                        return;
                    }
                }
                ry += ROW_H + ROW_GAP;
            }
        }
    }

    private void saveNewConfig() {
        String raw = nameInput.trim();
        String safeFile = raw.replaceAll("[^a-zA-Z0-9_\\- ]", "").trim().replace(' ', '_');
        if (safeFile.isEmpty()) {
            safeFile = (Config.lastConfig == null || Config.lastConfig.isEmpty()) ? "default" : Config.lastConfig;
        }
        String display = raw.isEmpty() ? safeFile : raw;
        new Config(safeFile, true).saveWithMeta(display, selectedIconId);
        nameInput = "";
        refreshConfigs();
        setStatus("Saved " + display);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            if (pickerOpen) {
                pickerOpen = false;
            } else {
                this.mc.displayGuiScreen(this.parent);
            }
            return;
        }
        if (inputFocused) {
            if (keyCode == Keyboard.KEY_BACK && !nameInput.isEmpty()) {
                nameInput = nameInput.substring(0, nameInput.length() - 1);
            } else if (keyCode == Keyboard.KEY_RETURN) {
                saveNewConfig();
            } else if (ChatAllowedCharacters.isAllowedCharacter(typedChar) && nameInput.length() < 28) {
                nameInput += typedChar;
            }
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && !pickerOpen) {
            float max = Math.max(0f, configs.size() * (ROW_H + ROW_GAP) - (PANEL_H - 96f));
            scroll = Math.max(0f, Math.min(max, scroll + (wheel > 0 ? -28f : 28f)));
        }
    }

    private static String blockId(Block block) {
        Object key = Block.blockRegistry.getNameForObject(block);
        return key != null ? key.toString() : "minecraft:grass";
    }

    private static Block resolveBlock(String id) {
        if (id != null && !id.isEmpty()) {
            Block b = Block.getBlockFromName(id);
            if (b != null && b != Blocks.air) {
                return b;
            }
        }
        return Blocks.grass;
    }

    private static boolean over(float mx, float my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}
