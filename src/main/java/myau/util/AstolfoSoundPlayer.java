package myau.util;

import myau.ui.impl.clickgui.minimal.MinimalTheme;

/**
 * Plays AstolfoVisuals UI and module toggle sound effects when the AstolfoVisuals theme is active.
 */
public final class AstolfoSoundPlayer {
    private static long lastSliderSoundMs;

    private AstolfoSoundPlayer() {
    }

    public static void play(String eventName) {
        if (!MinimalTheme.isAstolfo()) {
            return;
        }
        try {
            SoundUtil.playSound("myau:" + eventName);
        } catch (Throwable ignored) {
        }
    }

    public static void playToggle(boolean enabled) {
        play(enabled ? "module_enable" : "module_disable");
    }

    public static void playGuiOpen() {
        play("clickgui_open");
    }

    public static void playCategorySwitch() {
        play("clickgui_category");
    }

    public static void playModuleClick() {
        play("clickgui_module");
    }

    public static void playSectionExpand() {
        play("clickgui_mode_open");
    }

    public static void playSearchClick() {
        play("clickgui_search");
    }

    public static void playSliderMove() {
        long now = System.currentTimeMillis();
        if (now - lastSliderSoundMs < 85L) {
            return;
        }
        lastSliderSoundMs = now;
        play("clickgui_slider");
    }
}
