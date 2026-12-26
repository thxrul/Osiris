package myau.ui.impl.clickgui.minimal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Supersampled, box-filtered mipmapped icons for {@link MinimalClickGui},
 * {@link myau.ui.impl.mainmenu.OsirisMainMenu}, and {@link myau.ui.hud.HudEditorScreen}.
 *
 * <p>Software-generated mipmap pyramids eliminate aliasing at any downscale ratio
 * (such as 512px -> 26px or 128px -> 15px) across all GPUs and OptiFine versions
 * without requiring GL 3.0 extensions.</p>
 */
public final class MinimalIcons {
    private static final Map<String, Integer> MIP_TEXTURES = new HashMap<>();
    private static final int VECTOR_TEX_SIZE = 128;

    private MinimalIcons() {
    }

    public static void drawLogoMonogram(float cx, float cy, float size, int accentRgb) {
        drawOsirisIcon(cx, cy, size, accentRgb, 0.56f);
    }

    /**
     * Draws the upscaled Osiris eye emblem tinted dynamically to {@code accentRgb}
     * with a soft matching silhouette glow behind it using full trilinear mipmaps.
     */
    public static void drawOsirisIcon(float cx, float cy, float size, int accentRgb, float glowAlpha) {
        if (size <= 0f) {
            return;
        }
        float half = size * 0.5f;
        float x0 = cx - half;
        float y0 = cy - half;
        int glyphRgb = blendRgb(accentRgb, 0xFFFFFF, 0.22f);

        int glowTex = getResourceMipTexture("/assets/myau/textures/osiris_icon_glow.png", "osiris_glow");
        int iconTex = getResourceMipTexture("/assets/myau/textures/osiris_icon.png", "osiris_icon");

        if (iconTex > 0) {
            if (glowAlpha > 0.01f) {
                MinimalRenderer.drawRadialGlow(cx, cy, size * 0.96f, accentRgb, glowAlpha * 0.34f);
            }
            if (glowTex > 0 && glowAlpha > 0.01f) {
                drawMipTexturedQuad(glowTex, x0, y0, size, size, accentRgb, glowAlpha);
            }
            drawMipTexturedQuad(iconTex, x0, y0, size, size, glyphRgb, 1.0f);
            return;
        }

        // Headless/fallback vector eye.
        MinimalRenderer.drawRadialGlow(cx, cy, size * 0.95f, accentRgb, Math.max(0.2f, glowAlpha * 0.6f));
        drawCategoryIcon(3, cx, cy, size * 0.85f, 0xFF000000 | glyphRgb, false, accentRgb);
    }

    public static void drawCategoryIcon(int index, float cx, float cy, float size, int color, boolean active, int accentRgb) {
        if (size <= 0f || ((color >>> 24) == 0)) {
            return;
        }
        if (active) {
            MinimalRenderer.drawRadialGlow(cx, cy, size * 1.15f, accentRgb, 0.38f);
        }
        String key;
        switch (index) {
            case 0: key = "cat_combat"; break;
            case 1: key = "cat_movement"; break;
            case 2: key = "cat_player"; break;
            case 3: key = "cat_render"; break;
            case 4:
            default: key = "cat_misc"; break;
        }
        drawCachedVectorIcon(key, cx, cy, size, color);
    }

    public static void drawCatalogCategoryIcon(String category, float cx, float cy, float size, int color) {
        if (size <= 0f || ((color >>> 24) == 0)) {
            return;
        }
        String key = category == null ? "misc" : category.toLowerCase(Locale.ROOT).trim();
        switch (key) {
            case "combat": drawCachedVectorIcon("cat_combat", cx, cy, size, color); break;
            case "movement": drawCachedVectorIcon("cat_movement", cx, cy, size, color); break;
            case "player": drawCachedVectorIcon("cat_player", cx, cy, size, color); break;
            case "render": drawCachedVectorIcon("cat_render", cx, cy, size, color); break;
            case "settings":
            case "configs":
                drawCachedVectorIcon("cat_hud", cx, cy, size, color); break;
            default:
                drawCachedVectorIcon("cat_misc", cx, cy, size, color); break;
        }
    }

    public static void drawHudEditorIcon(float cx, float cy, float size, int color) {
        drawCachedVectorIcon("cat_hud", cx, cy, size, color);
    }

    public static void drawPenIcon(float cx, float cy, float size, int color) {
        drawCachedVectorIcon("icon_pen", cx, cy, size, color);
    }

    public static void drawAccentButton(float cx, float cy, float radius, int accentRgb, boolean open, boolean hover, boolean rainbow) {
        if (radius <= 0f) {
            return;
        }
        if (open || hover) {
            MinimalRenderer.drawRadialGlow(cx, cy, radius * 2.15f, accentRgb, open ? 0.42f : 0.25f);
        }
        float fillRadius = Math.max(0.5f, radius - 0.3f);
        if (rainbow) {
            MinimalRenderer.drawRainbowCircle(cx, cy, fillRadius);
        } else {
            MinimalRenderer.drawCircle(cx, cy, fillRadius, 0xFF000000 | (accentRgb & 0xFFFFFF));
        }

        int ringColor;
        if (open) {
            ringColor = 0xFF000000 | blendRgb(accentRgb, 0xFFFFFF, 0.55f);
        } else if (hover) {
            ringColor = 0xCCFFFFFF;
        } else {
            ringColor = 0x30FFFFFF;
        }
        MinimalRenderer.drawCircleOutline(cx, cy, radius, 1.2f, ringColor);
    }

    private static void drawCachedVectorIcon(String key, float cx, float cy, float size, int argb) {
        int texId = getVectorMipTexture(key);
        float alpha = ((argb >>> 24) & 0xFF) / 255f;
        if (texId > 0) {
            drawMipTexturedQuad(texId, cx - size * 0.5f, cy - size * 0.5f, size, size, argb & 0xFFFFFF, alpha);
            return;
        }
        // Minimal fallback for headless tests or before GL context exists.
        MinimalRenderer.drawRoundedRect(cx - size * 0.35f, cy - size * 0.35f, size * 0.7f, size * 0.7f, size * 0.2f, argb);
    }

    private static void drawMipTexturedQuad(int texId, float x, float y, float w, float h, int rgb, float alpha) {
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.disableAlpha();
        GlStateManager.disableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.bindTexture(texId);
        GlStateManager.color(
                ((rgb >> 16) & 0xFF) / 255f,
                ((rgb >> 8) & 0xFF) / 255f,
                (rgb & 0xFF) / 255f,
                Math.max(0f, Math.min(1f, alpha))
        );
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0f, 0f);
        GL11.glVertex2f(x, y);
        GL11.glTexCoord2f(0f, 1f);
        GL11.glVertex2f(x, y + h);
        GL11.glTexCoord2f(1f, 1f);
        GL11.glVertex2f(x + w, y + h);
        GL11.glTexCoord2f(1f, 0f);
        GL11.glVertex2f(x + w, y);
        GL11.glEnd();
        GlStateManager.bindTexture(0);
        GlStateManager.enableCull();
        GlStateManager.enableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static int getResourceMipTexture(String resourcePath, String key) {
        Integer cached = MIP_TEXTURES.get(key);
        if (cached != null) {
            return cached;
        }
        try {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc == null) {
                return -1;
            }
            try (InputStream in = MinimalIcons.class.getResourceAsStream(resourcePath)) {
                if (in == null) {
                    MIP_TEXTURES.put(key, -1);
                    return -1;
                }
                BufferedImage img = ImageIO.read(in);
                if (img == null) {
                    MIP_TEXTURES.put(key, -1);
                    return -1;
                }
                int texId = uploadMipmappedImage(img);
                MIP_TEXTURES.put(key, texId);
                return texId;
            }
        } catch (Throwable ignored) {
            MIP_TEXTURES.put(key, -1);
            return -1;
        }
    }

    private static int getVectorMipTexture(String key) {
        Integer cached = MIP_TEXTURES.get(key);
        if (cached != null) {
            return cached;
        }
        try {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc == null) {
                return -1;
            }
            BufferedImage img = renderVectorIcon(key, VECTOR_TEX_SIZE);
            int texId = uploadMipmappedImage(img);
            MIP_TEXTURES.put(key, texId);
            return texId;
        } catch (Throwable ignored) {
            MIP_TEXTURES.put(key, -1);
            return -1;
        }
    }

    /** Uploads an ARGB BufferedImage with a complete box-filtered mipmap pyramid for alias-free downscaling. */
    private static int uploadMipmappedImage(BufferedImage source) {
        int size = source.getWidth();
        // Ensure power-of-two square image for universal GL 1.x / OptiFine compatibility.
        int pot = 1;
        while (pot < size || pot < source.getHeight()) {
            pot <<= 1;
        }
        BufferedImage level = new BufferedImage(pot, pot, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = level.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(source, 0, 0, pot, pot, null);
        g.dispose();

        int texId = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texId);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);

        int maxLevel = 0;
        int dim = pot;
        while (dim >= 1) {
            uploadLevel(level, maxLevel);
            if (dim == 1) {
                break;
            }
            int nextDim = Math.max(1, dim >> 1);
            level = downsampleBoxPremultiplied(level, nextDim);
            dim = nextDim;
            maxLevel++;
        }
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, maxLevel);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        return texId;
    }

    private static void uploadLevel(BufferedImage img, int mipLevel) {
        int w = img.getWidth();
        int h = img.getHeight();
        int[] pixels = new int[w * h];
        img.getRGB(0, 0, w, h, pixels, 0, w);
        ByteBuffer buf = BufferUtils.createByteBuffer(w * h * 4);
        for (int p : pixels) {
            buf.put((byte) ((p >> 16) & 0xFF));
            buf.put((byte) ((p >> 8) & 0xFF));
            buf.put((byte) (p & 0xFF));
            buf.put((byte) ((p >>> 24) & 0xFF));
        }
        buf.flip();
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, mipLevel, GL11.GL_RGBA, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);
    }

    private static BufferedImage downsampleBoxPremultiplied(BufferedImage src, int nextSize) {
        int srcSize = src.getWidth();
        int[] srcPixels = new int[srcSize * srcSize];
        src.getRGB(0, 0, srcSize, srcSize, srcPixels, 0, srcSize);
        int[] dstPixels = new int[nextSize * nextSize];
        for (int y = 0; y < nextSize; y++) {
            int row0 = (y * 2) * srcSize;
            int row1 = row0 + srcSize;
            int dstRow = y * nextSize;
            for (int x = 0; x < nextSize; x++) {
                int sx = x * 2;
                float aSum = 0f, rSum = 0f, gSum = 0f, bSum = 0f;
                for (int i = 0; i < 4; i++) {
                    int argb = srcPixels[(i < 2 ? row0 : row1) + sx + (i & 1)];
                    float a = ((argb >>> 24) & 0xFF) / 255f;
                    aSum += a;
                    rSum += ((argb >> 16) & 0xFF) * a;
                    gSum += ((argb >> 8) & 0xFF) * a;
                    bSum += (argb & 0xFF) * a;
                }
                int aOut = Math.max(0, Math.min(255, Math.round((aSum * 0.25f) * 255f)));
                int rOut, gOut, bOut;
                if (aSum > 0.001f) {
                    rOut = Math.max(0, Math.min(255, Math.round(rSum / aSum)));
                    gOut = Math.max(0, Math.min(255, Math.round(gSum / aSum)));
                    bOut = Math.max(0, Math.min(255, Math.round(bSum / aSum)));
                } else {
                    rOut = gOut = bOut = 255;
                }
                dstPixels[dstRow + x] = (aOut << 24) | (rOut << 16) | (gOut << 8) | bOut;
            }
        }
        BufferedImage dst = new BufferedImage(nextSize, nextSize, BufferedImage.TYPE_INT_ARGB);
        dst.setRGB(0, 0, nextSize, nextSize, dstPixels, 0, nextSize);
        return dst;
    }

    private static BufferedImage renderVectorIcon(String key, int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setColor(Color.WHITE);

        float s = size;
        float c = s * 0.5f;
        float strokeW = s * 0.088f;
        g.setStroke(new BasicStroke(strokeW, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        switch (key) {
            case "cat_combat": {
                // Smooth crossed swords
                for (int dir : new int[]{-1, 1}) {
                    Graphics2D sg = (Graphics2D) g.create();
                    sg.translate(c, c);
                    sg.rotate(Math.toRadians(dir * 45));
                    Path2D blade = new Path2D.Float();
                    blade.moveTo(-s * 0.055f, s * 0.06f);
                    blade.lineTo(-s * 0.055f, -s * 0.25f);
                    blade.lineTo(0f, -s * 0.36f);
                    blade.lineTo(s * 0.055f, -s * 0.25f);
                    blade.lineTo(s * 0.055f, s * 0.06f);
                    blade.closePath();
                    sg.fill(blade);
                    sg.fill(new RoundRectangle2D.Float(-s * 0.14f, s * 0.06f, s * 0.28f, s * 0.065f, s * 0.03f, s * 0.03f));
                    sg.fill(new RoundRectangle2D.Float(-s * 0.032f, s * 0.12f, s * 0.064f, s * 0.17f, s * 0.02f, s * 0.02f));
                    sg.fillOval(Math.round(-s * 0.05f), Math.round(s * 0.265f), Math.round(s * 0.10f), Math.round(s * 0.10f));
                    sg.dispose();
                }
                break;
            }
            case "cat_movement": {
                // Crisp double right chevrons >>
                for (float dx : new float[]{-s * 0.15f, s * 0.09f}) {
                    Path2D ch = new Path2D.Float();
                    ch.moveTo(c + dx - s * 0.11f, c - s * 0.22f);
                    ch.lineTo(c + dx + s * 0.11f, c);
                    ch.lineTo(c + dx - s * 0.11f, c + s * 0.22f);
                    g.draw(ch);
                }
                break;
            }
            case "cat_player": {
                // Clean user silhouette
                float hr = s * 0.16f;
                g.fillOval(Math.round(c - hr), Math.round(s * 0.18f), Math.round(hr * 2f), Math.round(hr * 2f));
                Path2D shoulders = new Path2D.Float();
                shoulders.moveTo(s * 0.20f, s * 0.80f);
                shoulders.curveTo(s * 0.20f, s * 0.52f, s * 0.80f, s * 0.52f, s * 0.80f, s * 0.80f);
                shoulders.closePath();
                g.fill(shoulders);
                break;
            }
            case "cat_render": {
                // Crisp smooth eye icon
                Path2D eye = new Path2D.Float();
                eye.moveTo(s * 0.13f, c);
                eye.quadTo(c, s * 0.16f, s * 0.87f, c);
                eye.quadTo(c, s * 0.84f, s * 0.13f, c);
                eye.closePath();
                g.setStroke(new BasicStroke(strokeW * 0.92f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(eye);
                float pr = s * 0.13f;
                g.fillOval(Math.round(c - pr), Math.round(c - pr), Math.round(pr * 2f), Math.round(pr * 2f));
                break;
            }
            case "cat_hud": {
                // Clean 4-panel HUD layout customize grid icon
                float r = s * 0.08f;
                g.fill(new RoundRectangle2D.Float(s * 0.16f, s * 0.16f, s * 0.30f, s * 0.38f, r, r));
                g.fill(new RoundRectangle2D.Float(s * 0.54f, s * 0.16f, s * 0.30f, s * 0.22f, r, r));
                g.fill(new RoundRectangle2D.Float(s * 0.54f, s * 0.46f, s * 0.30f, s * 0.38f, r, r));
                g.fill(new RoundRectangle2D.Float(s * 0.16f, s * 0.62f, s * 0.30f, s * 0.22f, r, r));
                break;
            }
            case "icon_pen": {
                // Crisp diagonal edit pen icon
                Graphics2D pg = (Graphics2D) g.create();
                pg.translate(c, c);
                pg.rotate(Math.toRadians(45));
                pg.fill(new RoundRectangle2D.Float(-s * 0.10f, -s * 0.26f, s * 0.20f, s * 0.40f, s * 0.04f, s * 0.04f));
                Path2D tip = new Path2D.Float();
                tip.moveTo(-s * 0.10f, s * 0.18f);
                tip.lineTo(s * 0.10f, s * 0.18f);
                tip.lineTo(0f, s * 0.36f);
                tip.closePath();
                pg.fill(tip);
                pg.dispose();
                break;
            }
            case "cat_misc":
            default: {
                // Crisp shuffle / outward crossing arrows
                Path2D p1 = new Path2D.Float();
                p1.moveTo(s * 0.20f, s * 0.26f);
                p1.lineTo(s * 0.78f, s * 0.74f);
                g.draw(p1);
                Path2D p2 = new Path2D.Float();
                p2.moveTo(s * 0.20f, s * 0.74f);
                p2.lineTo(s * 0.78f, s * 0.26f);
                g.draw(p2);
                Path2D h1 = new Path2D.Float();
                h1.moveTo(s * 0.62f, s * 0.24f);
                h1.lineTo(s * 0.80f, s * 0.24f);
                h1.lineTo(s * 0.80f, s * 0.42f);
                g.draw(h1);
                Path2D h2 = new Path2D.Float();
                h2.moveTo(s * 0.62f, s * 0.76f);
                h2.lineTo(s * 0.80f, s * 0.76f);
                h2.lineTo(s * 0.80f, s * 0.58f);
                g.draw(h2);
                break;
            }
        }
        g.dispose();
        return img;
    }

    private static int blendRgb(int c1, int c2, float t) {
        float k = Math.max(0f, Math.min(1f, t));
        int r1 = (c1 >> 16) & 0xFF;
        int g1 = (c1 >> 8) & 0xFF;
        int b1 = c1 & 0xFF;
        int r2 = (c2 >> 16) & 0xFF;
        int g2 = (c2 >> 8) & 0xFF;
        int b2 = c2 & 0xFF;
        int r = Math.round(r1 + (r2 - r1) * k);
        int g = Math.round(g1 + (g2 - g1) * k);
        int b = Math.round(b1 + (b2 - b1) * k);
        return (r << 16) | (g << 8) | b;
    }
}
