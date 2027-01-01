package myau.ui.impl.clickgui.minimal;

import myau.module.modules.AutoClicker;
import myau.util.AstolfoSoundPlayer;
import myau.util.font.impl.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.input.Keyboard;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * Osiris-styled 10-second mouse click recorder window for AutoClicker's "Recorded Clicks" mode.
 * Displays a live CPS counter at the top, a countdown progress bar, and clickable pad.
 */
public class ClickRecorderScreen extends GuiScreen {
    public static final long RECORD_DURATION_MS = 10_000L;

    private static final float WIN_W = 320f;
    private static final float WIN_H = 246f;

    private final GuiScreen parent;
    private final List<Long> recordedOffsets = new ArrayList<Long>();
    private final Deque<Long> liveCpsWindow = new ArrayDeque<Long>();

    private boolean recording = false;
    private boolean finished = false;
    private boolean closing = false;
    private float openAnim = 0f;
    private long startMs = 0L;
    private float clickPulse = 0f;
    private long lastFrameNs = 0L;

    public ClickRecorderScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void initGui() {
        super.initGui();
        MinimalTheme.markFontsReady();
        closing = false;
        openAnim = 0f;
        lastFrameNs = System.nanoTime();
    }

    private float uiScale() {
        return Math.max(0.75f, Math.min(1.5f, width / 960f));
    }

    private float winX() {
        return (width / uiScale() - WIN_W) * 0.5f;
    }

    private float winY() {
        return (height / uiScale() - WIN_H) * 0.5f;
    }

    private int getLiveCps(long now) {
        while (!liveCpsWindow.isEmpty() && now - liveCpsWindow.peekFirst() > 1000L) {
            liveCpsWindow.pollFirst();
        }
        return liveCpsWindow.size();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        long nowNs = System.nanoTime();
        float delta = lastFrameNs == 0L ? 0.016f : Math.min(0.05f, (nowNs - lastFrameNs) / 1_000_000_000f);
        lastFrameNs = nowNs;
        clickPulse = Math.max(0f, clickPulse - delta * 5.5f);
        openAnim = myau.util.AnimationUtil.animateSmooth(closing ? 0f : 1f, openAnim, closing ? 22f : 16f, delta);
        if (closing && openAnim <= 0.02f) {
            closing = false;
            mc.displayGuiScreen(parent);
            return;
        }

        long now = System.currentTimeMillis();
        if (recording && now - startMs >= RECORD_DURATION_MS) {
            recording = false;
            finished = true;
            AutoClicker.saveRecordedClicks(recordedOffsets);
        }

        float scale = uiScale();
        float vs = 0.94f + openAnim * 0.06f;
        float mx = mouseX / scale;
        float my = mouseY / scale;
        float wx = winX();
        float wy = winY();
        int accent = MinimalTheme.resolveTargetAccent();

        drawRect(0, 0, width, height, Math.round(0x80 * openAnim) << 24);

        GlStateManager.pushMatrix();
        GlStateManager.translate(width * 0.5f, height * 0.5f + (1f - openAnim) * 8f, 0f);
        GlStateManager.scale(vs, vs, 1f);
        GlStateManager.translate(-width * 0.5f, -height * 0.5f, 0f);
        GlStateManager.scale(scale, scale, 1f);
        try {
            float rad = MinimalTheme.panelRadius();
            MinimalRenderer.drawShadow(wx, wy, WIN_W, WIN_H, rad, 18f, 0.55f);
            MinimalRenderer.drawRoundedRectBorder(wx, wy, WIN_W, WIN_H, rad, 1f,
                    MinimalTheme.windowBg(true), MinimalTheme.windowBorder());

            FontRenderer titleF = MinimalTheme.titleFont();
            FontRenderer bodyF = MinimalTheme.bodyFont();
            FontRenderer smallF = MinimalTheme.smallFont();

            // Header title + top CPS counter pill
            MinimalTheme.drawText(titleF, "Click Recorder", wx + 14f, wy + 13f, MinimalTheme.textPrimary());

            int displayCps = finished
                    ? Math.round(recordedOffsets.size() / 10.0f)
                    : getLiveCps(now);
            String cpsText = displayCps + " CPS";
            float cpsW = Math.max(58f, MinimalTheme.textWidth(titleF, cpsText) + 18f);
            float cpsX = wx + WIN_W - 14f - cpsW;
            float cpsY = wy + 10f;
            MinimalRenderer.drawRoundedRectBorder(cpsX, cpsY, cpsW, 22f, 6f, 0.9f,
                    MinimalTheme.withAlpha(accent, 0.18f), MinimalTheme.withAlpha(accent, 0.65f));
            float tw = MinimalTheme.textWidth(titleF, cpsText);
            MinimalTheme.drawText(titleF, cpsText, cpsX + (cpsW - tw) * 0.5f,
                    cpsY + (22f - MinimalTheme.textHeight(titleF)) * 0.5f + 0.5f, MinimalTheme.textPrimary());

            // Progress bar (10 seconds)
            float barX = wx + 14f;
            float barY = wy + 40f;
            float barW = WIN_W - 28f;
            float barH = 6f;
            float progress = finished ? 1f : (recording ? Math.min(1f, (now - startMs) / (float) RECORD_DURATION_MS) : 0f);
            MinimalRenderer.drawRoundedRect(barX, barY, barW, barH, 3f, MinimalTheme.controlBg());
            if (progress > 0f) {
                MinimalRenderer.drawRoundedRect(barX, barY, Math.max(6f, barW * progress), barH, 3f, accent);
            }

            // Status line
            String status;
            if (finished) {
                status = String.format(Locale.US, "Saved %d clicks (avg %.1f CPS) — shuffled into 10 segments",
                        recordedOffsets.size(), recordedOffsets.size() / 10.0f);
            } else if (recording) {
                float rem = Math.max(0f, (RECORD_DURATION_MS - (now - startMs)) / 1000.0f);
                status = String.format(Locale.US, "Recording... %.1fs remaining (%d clicks)", rem, recordedOffsets.size());
            } else {
                status = "Click inside the pad below to start a 10s recording";
            }
            MinimalTheme.drawText(smallF, MinimalTheme.fit(smallF, status, barW), barX, barY + 11f, MinimalTheme.textSecondary());

            // Click pad
            float padX = wx + 14f;
            float padY = wy + 68f;
            float padW = WIN_W - 28f;
            float padH = 128f;
            boolean padHover = over(mx, my, padX, padY, padW, padH);
            int padBg = MinimalTheme.blend(MinimalTheme.cardBg(padHover || recording),
                    MinimalTheme.withAlpha(accent, 0.25f), clickPulse * 0.7f);
            int padBorder = recording
                    ? MinimalTheme.withAlpha(accent, 0.78f)
                    : MinimalTheme.blend(MinimalTheme.railBorder(), MinimalTheme.withAlpha(accent, 0.55f), clickPulse);
            MinimalRenderer.drawRoundedRectBorder(padX, padY, padW, padH, 8f, 1f, padBg, padBorder);

            String padTitle = finished ? "Recording Complete" : recording ? "Keep Clicking!" : "Click Here to Record";
            String padSub = finished
                    ? "Press Restart to record again or Save & Close"
                    : "Left-click naturally for 10 seconds";
            float ptw = MinimalTheme.textWidth(titleF, padTitle);
            float psw = MinimalTheme.textWidth(smallF, padSub);
            MinimalTheme.drawText(titleF, padTitle, padX + (padW - ptw) * 0.5f, padY + 46f,
                    finished ? accent : MinimalTheme.textPrimary());
            MinimalTheme.drawText(smallF, padSub, padX + (padW - psw) * 0.5f, padY + 66f, MinimalTheme.textSecondary());

            // Bottom buttons: Restart, Clear, Save & Close
            float btnY = wy + WIN_H - 36f;
            float btnH = 22f;
            float gap = 8f;
            float btnW = (WIN_W - 28f - gap * 2f) / 3f;
            drawButton(wx + 14f, btnY, btnW, btnH, "Restart", mx, my, bodyF, accent, false);
            drawButton(wx + 14f + btnW + gap, btnY, btnW, btnH, "Clear", mx, my, bodyF, accent, false);
            drawButton(wx + 14f + (btnW + gap) * 2f, btnY, btnW, btnH, "Save & Close", mx, my, bodyF, accent, true);
        } finally {
            GlStateManager.popMatrix();
        }
    }

    private void drawButton(float x, float y, float w, float h, String label,
                            float mx, float my, FontRenderer f, int accent, boolean primary) {
        boolean hov = over(mx, my, x, y, w, h);
        int bg = primary
                ? MinimalTheme.withAlpha(accent, hov ? 0.36f : 0.24f)
                : hov ? MinimalTheme.cardBg(true) : MinimalTheme.controlBg();
        int border = primary
                ? MinimalTheme.withAlpha(accent, 0.85f)
                : hov ? MinimalTheme.withAlpha(accent, 0.5f) : MinimalTheme.railBorder();
        MinimalRenderer.drawRoundedRectBorder(x, y, w, h, 5f, 0.9f, bg, border);
        float tw = MinimalTheme.textWidth(f, label);
        MinimalTheme.drawText(f, label, x + (w - tw) * 0.5f,
                y + (h - MinimalTheme.textHeight(f)) * 0.5f + 0.5f,
                primary || hov ? MinimalTheme.textPrimary() : MinimalTheme.textSecondary());
    }

    private void restartRecording() {
        recordedOffsets.clear();
        liveCpsWindow.clear();
        recording = false;
        finished = false;
        startMs = 0L;
        clickPulse = 0f;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        super.mouseClicked(mouseX, mouseY, button);
        if (button != 0) return;

        float scale = uiScale();
        float mx = mouseX / scale;
        float my = mouseY / scale;
        float wx = winX();
        float wy = winY();

        float btnY = wy + WIN_H - 36f;
        float btnH = 22f;
        float gap = 8f;
        float btnW = (WIN_W - 28f - gap * 2f) / 3f;

        if (over(mx, my, wx + 14f, btnY, btnW, btnH)) {
            restartRecording();
            AstolfoSoundPlayer.playModuleClick();
            return;
        }
        if (over(mx, my, wx + 14f + btnW + gap, btnY, btnW, btnH)) {
            restartRecording();
            AutoClicker.saveRecordedClicks(recordedOffsets);
            AstolfoSoundPlayer.playModuleClick();
            return;
        }
        if (over(mx, my, wx + 14f + (btnW + gap) * 2f, btnY, btnW, btnH)) {
            if (!recordedOffsets.isEmpty()) {
                AutoClicker.saveRecordedClicks(recordedOffsets);
            }
            closing = true;
            return;
        }

        float padX = wx + 14f;
        float padY = wy + 68f;
        float padW = WIN_W - 28f;
        float padH = 128f;
        if (over(mx, my, padX, padY, padW, padH) && !finished) {
            long now = System.currentTimeMillis();
            if (!recording) {
                recording = true;
                startMs = now;
                recordedOffsets.clear();
                liveCpsWindow.clear();
            }
            long offset = now - startMs;
            if (offset <= RECORD_DURATION_MS) {
                recordedOffsets.add(offset);
                liveCpsWindow.addLast(now);
                clickPulse = 1f;
            }
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            if (!recordedOffsets.isEmpty()) {
                AutoClicker.saveRecordedClicks(recordedOffsets);
            }
            closing = true;
        }
    }

    private static boolean over(float mx, float my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}
