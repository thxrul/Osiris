package myau.module;

import myau.Myau;
import myau.module.modules.HUD;
import myau.util.KeyBindUtil;

public abstract class Module {
    public enum BindMode {
        TOGGLE,
        HOLD
    }

    protected final String name;
    protected final String description;
    protected final boolean defaultEnabled;
    protected final int defaultKey;
    protected final boolean defaultHidden;
    protected boolean enabled;
    protected int key;
    protected BindMode bindMode = BindMode.TOGGLE;
    protected boolean hidden;
    protected myau.property.properties.ModeProperty visualStyle = null;

    public myau.property.properties.ModeProperty ensureVisualStyleProperty() {
        if (this.visualStyle == null) {
            this.visualStyle = new myau.property.properties.ModeProperty(
                    "Visual Style",
                    0,
                    new String[]{"Follow GUI", "Osiris", "Hades", "Vape", "Rise"}
            );
            this.visualStyle.setOwner(this);
        }
        return this.visualStyle;
    }

    public myau.property.properties.ModeProperty getVisualStyleProperty() {
        return this.visualStyle;
    }

    /**
     * Resolves the effective visual theme index for this module:
     * 0 = Osiris, 1 = Hades, 2 = Vape, 3 = Rise.
     * When set to "Follow GUI" (0) or unset, tracks ClickGUIModule's active UI Theme.
     */
    public int getResolvedVisualStyle() {
        if (this.visualStyle != null && this.visualStyle.getValue() > 0) {
            return this.visualStyle.getValue() - 1;
        }
        myau.module.modules.ClickGUIModule gui = myau.ui.impl.clickgui.minimal.MinimalTheme.guiModule();
        return gui != null ? gui.uiTheme.getValue() : 0;
    }

    public boolean isVapeStyle() {
        return getResolvedVisualStyle() == 2;
    }

    public boolean isRiseStyle() {
        return getResolvedVisualStyle() == 3;
    }

    public boolean isHadesStyle() {
        return getResolvedVisualStyle() == 1;
    }

    public Module(String name, boolean enabled) {
        this(name, enabled, false, "");
    }

    public Module(String name, boolean enabled, boolean hidden) {
        this(name, enabled, hidden, "");
    }

    public Module(String name, boolean enabled, boolean hidden, String description) {
        this.name = name;
        this.description = description;
        this.enabled = this.defaultEnabled = enabled;
        this.key = this.defaultKey = 0;
        this.hidden = this.defaultHidden = hidden;
    }

    public String getName() {
        return this.name;
    }

    public String getDescription() {
        String catalog = ModuleCatalog.description(this.name);
        return catalog.isEmpty() ? this.description : catalog;
    }

    public String formatModule() {
        return String.format(
                "%s%s &r(%s&r)",
                this.key == 0 ? "" : String.format("&l[%s] &r", KeyBindUtil.getKeyName(this.key)),
                this.name,
                this.enabled ? "&a&lON" : "&c&lOFF"
        );
    }

    public String[] getSuffix() {
        return new String[0];
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public void setEnabled(boolean enabled) {
        if (this.enabled != enabled) {
            this.enabled = enabled;
            if (enabled) {
                this.onEnabled();
            } else {
                this.onDisabled();
            }
        }
    }

    public boolean toggle() {
        boolean enabled = !this.enabled;
        this.setEnabled(enabled);
        if (this.enabled == enabled) {
            HUD hud = Myau.moduleManager != null ? (HUD) Myau.moduleManager.modules.get(HUD.class) : null;
            if (hud != null && hud.toggleSound.getValue()) {
                if (myau.ui.impl.clickgui.minimal.MinimalTheme.isAstolfo()) {
                    myau.util.AstolfoSoundPlayer.playToggle(this.enabled);
                } else {
                    Myau.moduleManager.playSound();
                }
            }

            // Add a transient in-game notification for toggles
            try {
                if (Myau.notificationManager != null) {
                    String action = this.enabled ? "enabled" : "disabled";
                    // green for enabled, red for disabled
                    int color = this.enabled ? 0x00FF00 : 0xFF0000;
                    Myau.notificationManager.add(this.getName() + " " + action, color);
                }
            } catch (Exception ignored) {
            }

            return true;
        } else {
            return false;
        }
    }

    public int getKey() {
        return this.key;
    }

    public void setKey(int integer) {
        this.key = integer;
    }

    public BindMode getBindMode() {
        return this.bindMode == null ? BindMode.TOGGLE : this.bindMode;
    }

    public void setBindMode(BindMode mode) {
        this.bindMode = mode == null ? BindMode.TOGGLE : mode;
    }

    public boolean isHoldBind() {
        return this.getBindMode() == BindMode.HOLD;
    }

    public void toggleBindMode() {
        this.bindMode = this.isHoldBind() ? BindMode.TOGGLE : BindMode.HOLD;
    }

    public boolean isHidden() {
        return this.hidden;
    }

    public void setHidden(boolean boolean1) {
        this.hidden = boolean1;
    }

    public boolean isHiddenFromGui() {
        return false;
    }

    public void onEnabled() {
    }

    public void onDisabled() {
    }

    public void verifyValue(String string) {
    }

    public boolean shouldKeepSprint() {
        return false;
    }
}
