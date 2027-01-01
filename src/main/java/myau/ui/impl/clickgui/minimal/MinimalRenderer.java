package myau.ui.impl.clickgui.minimal;

import myau.util.OptifineUtil;
import myau.util.shader.BlurUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;

/**
 * Local-UV GLSL 1.20 renderer for {@link MinimalClickGui}.
 * Every shader evaluates positions in local quad coordinates ({@code gl_TexCoord[0].st * u_size})
 * so responsive scaling and opening zoom stay pixel-accurate.
 */
public final class MinimalRenderer {
    private static final String SHARED_VERT =
            "#version 120\n" +
            "void main() {\n" +
            "    gl_TexCoord[0] = gl_MultiTexCoord0;\n" +
            "    gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex;\n" +
            "}\n";

    private static final String SDF_UTILS =
            "float sdRoundedBox(vec2 p, vec2 halfSize, float r) {\n" +
            "    vec2 q = abs(p) - halfSize + r;\n" +
            "    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;\n" +
            "}\n";

    private static final String HSV_UTILS =
            "vec3 hsv2rgb(vec3 c) {\n" +
            "    vec4 K = vec4(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);\n" +
            "    vec3 p = abs(fract(c.xxx + K.xyz) * 6.0 - K.www);\n" +
            "    return c.z * mix(K.xxx, clamp(p - K.xxx, 0.0, 1.0), c.y);\n" +
            "}\n";

    private static final String ROUNDED_RECT_FRAG =
            "#version 120\n" +
            "uniform vec2 u_size;\n" +
            "uniform float u_radius;\n" +
            "uniform vec4 u_color;\n" +
            SDF_UTILS +
            "void main() {\n" +
            "    vec2 pos = gl_TexCoord[0].st * u_size;\n" +
            "    vec2 halfSize = u_size * 0.5;\n" +
            "    float r = min(u_radius, min(halfSize.x, halfSize.y));\n" +
            "    float d = sdRoundedBox(pos - halfSize, halfSize, r);\n" +
            "    float alpha = clamp(0.5 - d, 0.0, 1.0) * u_color.a;\n" +
            "    gl_FragColor = vec4(u_color.rgb, alpha);\n" +
            "}\n";

    private static final String ROUNDED_BORDER_FRAG =
            "#version 120\n" +
            "uniform vec2 u_size;\n" +
            "uniform float u_radius;\n" +
            "uniform float u_borderWidth;\n" +
            "uniform vec4 u_fill;\n" +
            "uniform vec4 u_border;\n" +
            SDF_UTILS +
            "void main() {\n" +
            "    vec2 pos = gl_TexCoord[0].st * u_size;\n" +
            "    vec2 halfSize = u_size * 0.5;\n" +
            "    float r = min(u_radius, min(halfSize.x, halfSize.y));\n" +
            "    float d = sdRoundedBox(pos - halfSize, halfSize, r);\n" +
            "    float outer = clamp(0.5 - d, 0.0, 1.0);\n" +
            "    float inner = clamp(0.5 - (d + u_borderWidth), 0.0, 1.0);\n" +
            "    float borderFrac = clamp(outer * (1.0 - inner), 0.0, 1.0);\n" +
            "    float bA = u_border.a * borderFrac;\n" +
            "    float fA = u_fill.a * outer;\n" +
            "    float outA = bA + fA * (1.0 - bA);\n" +
            "    vec3 outPM = u_border.rgb * bA + u_fill.rgb * fA * (1.0 - bA);\n" +
            "    vec3 outRGB = outA > 0.0001 ? outPM / outA : vec3(0.0);\n" +
            "    gl_FragColor = vec4(outRGB, outA);\n" +
            "}\n";

    private static final String GLOW_CARD_FRAG =
            "#version 120\n" +
            "uniform vec2 u_size;\n" +
            "uniform float u_radius;\n" +
            "uniform vec4 u_base;\n" +
            "uniform vec3 u_accent;\n" +
            "uniform float u_mix;\n" +
            "uniform vec2 u_glowPos;\n" +
            SDF_UTILS +
            "void main() {\n" +
            "    vec2 pos = gl_TexCoord[0].st * u_size;\n" +
            "    vec2 halfSize = u_size * 0.5;\n" +
            "    float r = min(u_radius, min(halfSize.x, halfSize.y));\n" +
            "    float d = sdRoundedBox(pos - halfSize, halfSize, r);\n" +
            "    float outer = clamp(0.5 - d, 0.0, 1.0);\n" +
            "    if (outer <= 0.001) discard;\n" +
            "    float inner = clamp(0.5 - (d + 1.0), 0.0, 1.0);\n" +
            "    float borderFrac = clamp(outer * (1.0 - inner), 0.0, 1.0);\n" +
            "    float distPx = length(pos - u_glowPos);\n" +
            "    float maxSpan = max(length(u_size), 1.0);\n" +
            "    float minDim = min(u_size.x, u_size.y);\n" +
            "    float nearPool = exp(-distPx / max(minDim * 0.65, 42.0));\n" +
            "    float broadPool = exp(-distPx / (maxSpan * 0.72));\n" +
            "    float diag = clamp((pos.x / max(u_size.x, 1.0)) * 0.65 + (1.0 - pos.y / max(u_size.y, 1.0)) * 0.35, 0.0, 1.0);\n" +
            "    float sheen = pow(diag, 2.0) * 0.032;\n" +
            "    float glowAlpha = (0.135 * nearPool + 0.045 * broadPool + sheen) * clamp(u_mix, 0.0, 1.0);\n" +
            "    vec3 glowRGB = mix(u_accent, vec3(1.0), 0.14 * nearPool);\n" +
            "    float fillA = glowAlpha + u_base.a * (1.0 - glowAlpha);\n" +
            "    vec3 fillPM = glowRGB * glowAlpha + u_base.rgb * u_base.a * (1.0 - glowAlpha);\n" +
            "    vec3 fillRGB = fillA > 0.0001 ? fillPM / fillA : vec3(0.0);\n" +
            "    vec4 offBorder = vec4(1.0, 1.0, 1.0, 0.055);\n" +
            "    float bDist = distPx / max(maxSpan * 0.62, 1.0);\n" +
            "    float bHot = exp(-distPx / max(minDim * 0.55, 48.0));\n" +
            "    float bFade = clamp(1.0 - bDist * 0.85, 0.0, 1.0);\n" +
            "    float bFactor = clamp(0.68 * bHot + 0.38 * bFade * bFade, 0.0, 1.0);\n" +
            "    vec3 hotRGB = mix(vec3(1.0), u_accent, 0.85);\n" +
            "    vec3 edgeRGB = mix(vec3(1.0), hotRGB, 0.55 + 0.45 * bHot);\n" +
            "    vec4 onBorder = mix(vec4(1.0, 1.0, 1.0, 0.06), vec4(edgeRGB, 0.65), bFactor);\n" +
            "    vec4 borderCol = mix(offBorder, onBorder, clamp(u_mix, 0.0, 1.0));\n" +
            "    float bA = borderCol.a * borderFrac;\n" +
            "    float fA = fillA * outer;\n" +
            "    float outA = bA + fA * (1.0 - bA);\n" +
            "    vec3 outPM = borderCol.rgb * bA + fillRGB * fA * (1.0 - bA);\n" +
            "    vec3 outRGB = outA > 0.0001 ? outPM / outA : vec3(0.0);\n" +
            "    gl_FragColor = vec4(outRGB, outA);\n" +
            "}\n";

    private static final String RADIAL_GLOW_FRAG =
            "#version 120\n" +
            "uniform vec3 u_color;\n" +
            "uniform float u_alpha;\n" +
            "void main() {\n" +
            "    vec2 p = gl_TexCoord[0].st * 2.0 - 1.0;\n" +
            "    float dist = length(p);\n" +
            "    float falloff = pow(clamp(1.0 - dist, 0.0, 1.0), 2.2);\n" +
            "    gl_FragColor = vec4(u_color, u_alpha * falloff);\n" +
            "}\n";

    private static final String SHADOW_FRAG =
            "#version 120\n" +
            "uniform vec2 u_size;\n" +
            "uniform float u_radius;\n" +
            "uniform float u_spread;\n" +
            "uniform float u_alpha;\n" +
            SDF_UTILS +
            "void main() {\n" +
            "    vec2 pos = gl_TexCoord[0].st * u_size;\n" +
            "    vec2 halfSize = u_size * 0.5;\n" +
            "    float r = min(u_radius, min(halfSize.x, halfSize.y));\n" +
            "    float d = sdRoundedBox(pos - halfSize, halfSize, r);\n" +
            "    float t = clamp(d / max(u_spread, 0.001), 0.0, 1.0);\n" +
            "    float falloff = (1.0 - t) * (1.0 - t) * exp(-1.5 * t);\n" +
            "    gl_FragColor = vec4(0.0, 0.0, 0.01, u_alpha * falloff);\n" +
            "}\n";

    private static final String HSV_SQUARE_FRAG =
            "#version 120\n" +
            "uniform vec2 u_size;\n" +
            "uniform float u_radius;\n" +
            "uniform float u_hue;\n" +
            SDF_UTILS +
            HSV_UTILS +
            "void main() {\n" +
            "    vec2 st = gl_TexCoord[0].st;\n" +
            "    vec2 pos = st * u_size;\n" +
            "    vec2 halfSize = u_size * 0.5;\n" +
            "    float r = min(u_radius, min(halfSize.x, halfSize.y));\n" +
            "    float d = sdRoundedBox(pos - halfSize, halfSize, r);\n" +
            "    float outer = clamp(0.5 - d, 0.0, 1.0);\n" +
            "    if (outer <= 0.001) discard;\n" +
            "    float inner = clamp(0.5 - (d + 1.0), 0.0, 1.0);\n" +
            "    float borderFrac = clamp(outer * (1.0 - inner), 0.0, 1.0);\n" +
            "    vec3 col = hsv2rgb(vec3(u_hue, clamp(st.x, 0.0, 1.0), clamp(1.0 - st.y, 0.0, 1.0)));\n" +
            "    float bA = 0.12 * borderFrac;\n" +
            "    float outA = bA + outer * (1.0 - bA);\n" +
            "    vec3 outRGB = outA > 0.0001 ? (vec3(1.0) * bA + col * outer * (1.0 - bA)) / outA : vec3(0.0);\n" +
            "    gl_FragColor = vec4(outRGB, outA);\n" +
            "}\n";

    private static final String HUE_BAR_FRAG =
            "#version 120\n" +
            "uniform vec2 u_size;\n" +
            "uniform float u_radius;\n" +
            SDF_UTILS +
            HSV_UTILS +
            "void main() {\n" +
            "    vec2 st = gl_TexCoord[0].st;\n" +
            "    vec2 pos = st * u_size;\n" +
            "    vec2 halfSize = u_size * 0.5;\n" +
            "    float r = min(u_radius, min(halfSize.x, halfSize.y));\n" +
            "    float d = sdRoundedBox(pos - halfSize, halfSize, r);\n" +
            "    float outer = clamp(0.5 - d, 0.0, 1.0);\n" +
            "    if (outer <= 0.001) discard;\n" +
            "    float inner = clamp(0.5 - (d + 1.0), 0.0, 1.0);\n" +
            "    float borderFrac = clamp(outer * (1.0 - inner), 0.0, 1.0);\n" +
            "    vec3 col = hsv2rgb(vec3(clamp(st.x, 0.0, 1.0), 1.0, 1.0));\n" +
            "    float bA = 0.10 * borderFrac;\n" +
            "    float outA = bA + outer * (1.0 - bA);\n" +
            "    vec3 outRGB = outA > 0.0001 ? (vec3(1.0) * bA + col * outer * (1.0 - bA)) / outA : vec3(0.0);\n" +
            "    gl_FragColor = vec4(outRGB, outA);\n" +
            "}\n";

    private static final String HUE_CIRCLE_FRAG =
            "#version 120\n" +
            "uniform float u_radius;\n" +
            HSV_UTILS +
            "void main() {\n" +
            "    vec2 p = gl_TexCoord[0].st * 2.0 - 1.0;\n" +
            "    float dist = length(p);\n" +
            "    float distPx = (dist - 1.0) * u_radius;\n" +
            "    float alpha = clamp(0.5 - distPx, 0.0, 1.0);\n" +
            "    if (alpha <= 0.001) discard;\n" +
            "    float hue = fract(atan(p.y, p.x) / 6.2831853 + 1.0);\n" +
            "    float sat = mix(0.28, 0.94, clamp(dist * 1.15, 0.0, 1.0));\n" +
            "    gl_FragColor = vec4(hsv2rgb(vec3(hue, sat, 1.0)), alpha);\n" +
            "}\n";

    private static final String AVATAR_FRAG =
            "#version 120\n" +
            "uniform sampler2D u_tex;\n" +
            "uniform float u_radius;\n" +
            "void main() {\n" +
            "    vec2 rawSt = gl_TexCoord[0].st;\n" +
            "    vec2 p = rawSt * 2.0 - 1.0;\n" +
            "    float distPx = (length(p) - 1.0) * u_radius;\n" +
            "    float alpha = clamp(0.5 - distPx, 0.0, 1.0);\n" +
            "    if (alpha <= 0.001) discard;\n" +
            "    vec2 st = clamp(rawSt, 0.0, 1.0);\n" +
            "    vec2 baseUV = vec2(8.0 / 64.0, 8.0 / 64.0) + st * (8.0 / 64.0);\n" +
            "    vec2 hatUV = vec2(40.0 / 64.0, 8.0 / 64.0) + st * (8.0 / 64.0);\n" +
            "    vec4 baseCol = texture2D(u_tex, baseUV);\n" +
            "    vec4 hatCol = texture2D(u_tex, hatUV);\n" +
            "    vec3 backed = mix(vec3(0.086, 0.086, 0.125), baseCol.rgb, baseCol.a);\n" +
            "    vec3 rgb = mix(backed, hatCol.rgb, hatCol.a);\n" +
            "    gl_FragColor = vec4(rgb, alpha);\n" +
            "}\n";

    private static final float AA_PAD = 1.5f;

    private static boolean shadersInitialized;
    private static int roundedRectProg;
    private static int rrSize, rrRadius, rrColor;

    private static int roundedBorderProg;
    private static int rbSize, rbRadius, rbWidth, rbFill, rbBorder;

    private static int glowCardProg;
    private static int gcSize, gcRadius, gcBase, gcAccent, gcMix, gcGlowPos;

    private static int radialGlowProg;
    private static int rgColor, rgAlpha;

    private static int shadowProg;
    private static int shSize, shRadius, shSpread, shAlpha;

    private static int hsvSquareProg;
    private static int hsSize, hsRadius, hsHue;

    private static int hueBarProg;
    private static int hbSize, hbRadius;

    private static int hueCircleProg;
    private static int hcRadius;

    private static int avatarProg;
    private static int avTex, avRadius;

    private MinimalRenderer() {
    }

    private static void initShaders() {
        if (shadersInitialized) {
            return;
        }
        shadersInitialized = true;

        roundedRectProg = compileProgram(ROUNDED_RECT_FRAG);
        if (roundedRectProg != 0) {
            rrSize = GL20.glGetUniformLocation(roundedRectProg, "u_size");
            rrRadius = GL20.glGetUniformLocation(roundedRectProg, "u_radius");
            rrColor = GL20.glGetUniformLocation(roundedRectProg, "u_color");
        }

        roundedBorderProg = compileProgram(ROUNDED_BORDER_FRAG);
        if (roundedBorderProg != 0) {
            rbSize = GL20.glGetUniformLocation(roundedBorderProg, "u_size");
            rbRadius = GL20.glGetUniformLocation(roundedBorderProg, "u_radius");
            rbWidth = GL20.glGetUniformLocation(roundedBorderProg, "u_borderWidth");
            rbFill = GL20.glGetUniformLocation(roundedBorderProg, "u_fill");
            rbBorder = GL20.glGetUniformLocation(roundedBorderProg, "u_border");
        }

        glowCardProg = compileProgram(GLOW_CARD_FRAG);
        if (glowCardProg != 0) {
            gcSize = GL20.glGetUniformLocation(glowCardProg, "u_size");
            gcRadius = GL20.glGetUniformLocation(glowCardProg, "u_radius");
            gcBase = GL20.glGetUniformLocation(glowCardProg, "u_base");
            gcAccent = GL20.glGetUniformLocation(glowCardProg, "u_accent");
            gcMix = GL20.glGetUniformLocation(glowCardProg, "u_mix");
            gcGlowPos = GL20.glGetUniformLocation(glowCardProg, "u_glowPos");
        }

        radialGlowProg = compileProgram(RADIAL_GLOW_FRAG);
        if (radialGlowProg != 0) {
            rgColor = GL20.glGetUniformLocation(radialGlowProg, "u_color");
            rgAlpha = GL20.glGetUniformLocation(radialGlowProg, "u_alpha");
        }

        shadowProg = compileProgram(SHADOW_FRAG);
        if (shadowProg != 0) {
            shSize = GL20.glGetUniformLocation(shadowProg, "u_size");
            shRadius = GL20.glGetUniformLocation(shadowProg, "u_radius");
            shSpread = GL20.glGetUniformLocation(shadowProg, "u_spread");
            shAlpha = GL20.glGetUniformLocation(shadowProg, "u_alpha");
        }

        hsvSquareProg = compileProgram(HSV_SQUARE_FRAG);
        if (hsvSquareProg != 0) {
            hsSize = GL20.glGetUniformLocation(hsvSquareProg, "u_size");
            hsRadius = GL20.glGetUniformLocation(hsvSquareProg, "u_radius");
            hsHue = GL20.glGetUniformLocation(hsvSquareProg, "u_hue");
        }

        hueBarProg = compileProgram(HUE_BAR_FRAG);
        if (hueBarProg != 0) {
            hbSize = GL20.glGetUniformLocation(hueBarProg, "u_size");
            hbRadius = GL20.glGetUniformLocation(hueBarProg, "u_radius");
        }

        hueCircleProg = compileProgram(HUE_CIRCLE_FRAG);
        if (hueCircleProg != 0) {
            hcRadius = GL20.glGetUniformLocation(hueCircleProg, "u_radius");
        }

        avatarProg = compileProgram(AVATAR_FRAG);
        if (avatarProg != 0) {
            avTex = GL20.glGetUniformLocation(avatarProg, "u_tex");
            avRadius = GL20.glGetUniformLocation(avatarProg, "u_radius");
        }
    }

    private static int compileProgram(String fragSource) {
        int vertId = 0;
        int fragId = 0;
        int programId = 0;
        try {
            vertId = GL20.glCreateShader(GL20.GL_VERTEX_SHADER);
            GL20.glShaderSource(vertId, SHARED_VERT);
            GL20.glCompileShader(vertId);
            if (GL20.glGetShaderi(vertId, GL20.GL_COMPILE_STATUS) == 0) {
                throw new IllegalStateException(GL20.glGetShaderInfoLog(vertId, 2048));
            }

            fragId = GL20.glCreateShader(GL20.GL_FRAGMENT_SHADER);
            GL20.glShaderSource(fragId, fragSource);
            GL20.glCompileShader(fragId);
            if (GL20.glGetShaderi(fragId, GL20.GL_COMPILE_STATUS) == 0) {
                throw new IllegalStateException(GL20.glGetShaderInfoLog(fragId, 2048));
            }

            programId = GL20.glCreateProgram();
            if (programId == 0) {
                throw new IllegalStateException("glCreateProgram returned 0");
            }
            GL20.glAttachShader(programId, vertId);
            GL20.glAttachShader(programId, fragId);
            GL20.glLinkProgram(programId);
            if (GL20.glGetProgrami(programId, GL20.GL_LINK_STATUS) == 0) {
                throw new IllegalStateException(GL20.glGetProgramInfoLog(programId, 2048));
            }
            return programId;
        } catch (Throwable t) {
            if (programId != 0) {
                try {
                    GL20.glDeleteProgram(programId);
                } catch (Throwable ignored) {
                }
            }
            return 0;
        } finally {
            if (vertId != 0) {
                try {
                    GL20.glDeleteShader(vertId);
                } catch (Throwable ignored) {
                }
            }
            if (fragId != 0) {
                try {
                    GL20.glDeleteShader(fragId);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public static void drawRoundedRect(float x, float y, float w, float h, float r, int color) {
        if (w <= 0f || h <= 0f || ((color >>> 24) == 0)) {
            return;
        }
        float clampedR = clampRadius(r, w, h);
        initShaders();
        if (roundedRectProg == 0) {
            drawRoundedRectFallback(x, y, w, h, clampedR, color);
            return;
        }

        beginShapeState(false);
        try {
            GL20.glUseProgram(roundedRectProg);
            GL20.glUniform2f(rrSize, w, h);
            GL20.glUniform1f(rrRadius, clampedR);
            setUniformColor4(rrColor, color);
            emitPaddedQuad(x, y, w, h, AA_PAD);
        } finally {
            endShapeState(true);
        }
    }

    public static void drawRoundedRectBorder(float x, float y, float w, float h, float r, float borderW, int fillColor, int borderColor) {
        if (w <= 0f || h <= 0f) {
            return;
        }
        if (((fillColor >>> 24) == 0) && ((borderColor >>> 24) == 0)) {
            return;
        }
        float clampedR = clampRadius(r, w, h);
        float bw = Math.max(0f, borderW);
        initShaders();
        if (roundedBorderProg == 0) {
            if ((fillColor >>> 24) != 0) {
                drawRoundedRectFallback(x, y, w, h, clampedR, fillColor);
            }
            if ((borderColor >>> 24) != 0 && bw > 0f) {
                drawRoundedOutlineFallback(x, y, w, h, clampedR, bw, borderColor);
            }
            return;
        }

        beginShapeState(false);
        try {
            GL20.glUseProgram(roundedBorderProg);
            GL20.glUniform2f(rbSize, w, h);
            GL20.glUniform1f(rbRadius, clampedR);
            GL20.glUniform1f(rbWidth, bw);
            setUniformColor4(rbFill, fillColor);
            setUniformColor4(rbBorder, borderColor);
            emitPaddedQuad(x, y, w, h, AA_PAD);
        } finally {
            endShapeState(true);
        }
    }

    public static void drawGlowCard(float x, float y, float w, float h, float r, int baseColor, int accentRgb, float enabledMix, float glowCenterX, float glowCenterY) {
        if (w <= 0f || h <= 0f) {
            return;
        }
        float clampedR = clampRadius(r, w, h);
        float mix = clamp01(enabledMix);
        initShaders();
        if (glowCardProg == 0) {
            drawRoundedRectFallback(x, y, w, h, clampedR, baseColor);
            int fallbackBorder = mix > 0.01f
                    ? ((((int) (20 + 115 * mix)) << 24) | (accentRgb & 0xFFFFFF))
                    : 0x0EFFFFFF;
            drawRoundedOutlineFallback(x, y, w, h, clampedR, 1f, fallbackBorder);
            return;
        }

        beginShapeState(false);
        try {
            GL20.glUseProgram(glowCardProg);
            GL20.glUniform2f(gcSize, w, h);
            GL20.glUniform1f(gcRadius, clampedR);
            setUniformColor4(gcBase, baseColor);
            setUniformRgb3(gcAccent, accentRgb);
            GL20.glUniform1f(gcMix, mix);
            GL20.glUniform2f(gcGlowPos, glowCenterX, glowCenterY);
            emitPaddedQuad(x, y, w, h, AA_PAD);
        } finally {
            endShapeState(true);
        }
    }

    public static void drawRadialGlow(float cx, float cy, float radius, int rgb, float alpha) {
        if (radius <= 0f || alpha <= 0f) {
            return;
        }
        float a = clamp01(alpha);
        initShaders();
        if (radialGlowProg == 0) {
            drawRadialGlowFallback(cx, cy, radius, rgb, a);
            return;
        }

        beginShapeState(false);
        try {
            GL20.glUseProgram(radialGlowProg);
            setUniformRgb3(rgColor, rgb);
            GL20.glUniform1f(rgAlpha, a);
            emitUnitQuad(cx - radius, cy - radius, radius * 2f, radius * 2f);
        } finally {
            endShapeState(true);
        }
    }

    public static void drawShadow(float x, float y, float w, float h, float r, float spread, float alpha) {
        if (w <= 0f || h <= 0f || spread <= 0f || alpha <= 0f) {
            return;
        }
        float clampedR = clampRadius(r, w, h);
        float a = clamp01(alpha);
        initShaders();
        if (shadowProg == 0) {
            int steps = 4;
            for (int i = steps; i >= 1; i--) {
                float pad = spread * (i / (float) steps);
                float sa = a * (0.22f / i);
                drawRoundedRectFallback(x - pad, y - pad, w + pad * 2f, h + pad * 2f, clampedR + pad,
                        (((int) (sa * 255f)) << 24) | 0x000003);
            }
            return;
        }

        beginShapeState(false);
        try {
            GL20.glUseProgram(shadowProg);
            GL20.glUniform2f(shSize, w, h);
            GL20.glUniform1f(shRadius, clampedR);
            GL20.glUniform1f(shSpread, spread);
            GL20.glUniform1f(shAlpha, a);
            emitPaddedQuad(x, y, w, h, spread);
        } finally {
            endShapeState(true);
        }
    }

    public static void drawCircle(float cx, float cy, float r, int color) {
        drawRoundedRect(cx - r, cy - r, r * 2f, r * 2f, r, color);
    }

    public static void drawCircleOutline(float cx, float cy, float r, float lineW, int color) {
        drawRoundedRectBorder(cx - r, cy - r, r * 2f, r * 2f, r, lineW, 0, color);
    }

    public static void drawHsvSquare(float x, float y, float w, float h, float hue) {
        if (w <= 0f || h <= 0f) {
            return;
        }
        float wrappedHue = hue - (float) Math.floor(hue);
        float clampedR = clampRadius(5f, w, h);
        initShaders();
        if (hsvSquareProg == 0) {
            drawHsvSquareFallback(x, y, w, h, wrappedHue);
            return;
        }

        beginShapeState(false);
        try {
            GL20.glUseProgram(hsvSquareProg);
            GL20.glUniform2f(hsSize, w, h);
            GL20.glUniform1f(hsRadius, clampedR);
            GL20.glUniform1f(hsHue, wrappedHue);
            emitPaddedQuad(x, y, w, h, AA_PAD);
        } finally {
            endShapeState(true);
        }
    }

    public static void drawHueBar(float x, float y, float w, float h) {
        if (w <= 0f || h <= 0f) {
            return;
        }
        float clampedR = clampRadius(h * 0.5f, w, h);
        initShaders();
        if (hueBarProg == 0) {
            drawHueBarFallback(x, y, w, h);
            return;
        }

        beginShapeState(false);
        try {
            GL20.glUseProgram(hueBarProg);
            GL20.glUniform2f(hbSize, w, h);
            GL20.glUniform1f(hbRadius, clampedR);
            emitPaddedQuad(x, y, w, h, AA_PAD);
        } finally {
            endShapeState(true);
        }
    }

    static void drawRainbowCircle(float cx, float cy, float radius) {
        if (radius <= 0f) {
            return;
        }
        initShaders();
        if (hueCircleProg == 0) {
            drawRainbowCircleFallback(cx, cy, radius);
            return;
        }

        beginShapeState(false);
        try {
            GL20.glUseProgram(hueCircleProg);
            GL20.glUniform1f(hcRadius, radius);
            emitPaddedQuad(cx - radius, cy - radius, radius * 2f, radius * 2f, AA_PAD);
        } finally {
            endShapeState(true);
        }
    }

    public static void drawCaret(float cx, float cy, float size, boolean up, int color) {
        if (size <= 0f || (color >>> 24) == 0) {
            return;
        }
        float hw = size * 0.92f;
        float hh = size * 0.52f;
        beginShapeState(false);
        try {
            setGlColor(color);
            GL11.glEnable(GL11.GL_POLYGON_SMOOTH);
            GL11.glHint(GL11.GL_POLYGON_SMOOTH_HINT, GL11.GL_NICEST);
            GL11.glBegin(GL11.GL_TRIANGLES);
            if (up) {
                GL11.glVertex2f(cx, cy - hh);
                GL11.glVertex2f(cx - hw, cy + hh);
                GL11.glVertex2f(cx + hw, cy + hh);
            } else {
                GL11.glVertex2f(cx, cy + hh);
                GL11.glVertex2f(cx + hw, cy - hh);
                GL11.glVertex2f(cx - hw, cy - hh);
            }
            GL11.glEnd();
            GL11.glDisable(GL11.GL_POLYGON_SMOOTH);
        } finally {
            endShapeState(false);
        }
    }

    public static void drawLine(float x1, float y1, float x2, float y2, float width, int color) {
        if (width <= 0f || (color >>> 24) == 0) {
            return;
        }
        beginShapeState(false);
        try {
            setGlColor(color);
            GL11.glLineWidth(width);
            GL11.glEnable(GL11.GL_LINE_SMOOTH);
            GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);
            GL11.glBegin(GL11.GL_LINES);
            GL11.glVertex2f(x1, y1);
            GL11.glVertex2f(x2, y2);
            GL11.glEnd();
            GL11.glDisable(GL11.GL_LINE_SMOOTH);
            GL11.glLineWidth(1f);
        } finally {
            endShapeState(false);
        }
    }

    public static void drawPlayerAvatar(float cx, float cy, float radius, int rimColor) {
        if (radius <= 0f) {
            return;
        }
        boolean drewSkin = false;
        Minecraft mc = Minecraft.getMinecraft();
        ResourceLocation skin = null;
        if (mc != null && mc.thePlayer != null && mc.getTextureManager() != null) {
            try {
                skin = mc.thePlayer.getLocationSkin();
            } catch (Throwable ignored) {
            }
        }

        if (skin != null) {
            initShaders();
            if (avatarProg != 0) {
                beginShapeState(true);
                try {
                    GlStateManager.setActiveTexture(GL13.GL_TEXTURE0);
                    mc.getTextureManager().bindTexture(skin);
                    GL20.glUseProgram(avatarProg);
                    GL20.glUniform1i(avTex, 0);
                    GL20.glUniform1f(avRadius, radius);
                    emitPaddedQuad(cx - radius, cy - radius, radius * 2f, radius * 2f, AA_PAD);
                    drewSkin = true;
                } catch (Throwable ignored) {
                } finally {
                    GlStateManager.bindTexture(0);
                    endShapeState(true);
                }
            }
        }

        if (!drewSkin) {
            drawCircle(cx, cy, radius, 0xFF1A1A26);
            drawCircle(cx, cy - radius * 0.24f, radius * 0.28f, 0xFF6E6E82);
            drawRoundedRect(cx - radius * 0.46f, cy + radius * 0.14f, radius * 0.92f, radius * 0.46f,
                    radius * 0.23f, 0xFF6E6E82);
        }

        if ((rimColor >>> 24) != 0) {
            drawCircleOutline(cx, cy, radius, 1.2f, rimColor);
        }
    }

    public static void drawSafeBlur(float x, float y, float w, float h, float r, float scale, float visualScale,
                                    int screenW, int screenH, boolean useGlass, float openProgress) {
        if (useGlass && !OptifineUtil.shouldBypassBlur()) {
            boolean blurPrepared = false;
            int savedBeforeBlur = OptifineUtil.saveProgram();
            try {
                BlurUtils.prepareBlur();
                blurPrepared = true;
                GlStateManager.pushMatrix();
                try {
                    GlStateManager.translate(screenW / 2f, screenH / 2f, 0f);
                    GlStateManager.scale(visualScale, visualScale, 1f);
                    GlStateManager.translate(-screenW / 2f, -screenH / 2f, 0f);
                    GlStateManager.scale(scale, scale, 1f);
                    drawRoundedRect(x, y, w, h, r, 0xFFFFFFFF);
                } finally {
                    GlStateManager.popMatrix();
                }
                BlurUtils.blurEnd(2, 2.5f);
                GlStateManager.setActiveTexture(GL13.GL_TEXTURE0);
                GlStateManager.bindTexture(0);
                GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1f);
                GlStateManager.enableTexture2D();
                GlStateManager.enableAlpha();
                GlStateManager.disableBlend();
                GlStateManager.color(1f, 1f, 1f, 1f);
                return;
            } catch (Throwable t) {
                if (blurPrepared) {
                    try {
                        Minecraft mc = Minecraft.getMinecraft();
                        if (mc != null && mc.getFramebuffer() != null) {
                            mc.getFramebuffer().bindFramebuffer(false);
                        }
                    } catch (Throwable ignored) {
                    }
                }
                OptifineUtil.restoreProgram(savedBeforeBlur);
                GlStateManager.setActiveTexture(GL13.GL_TEXTURE0);
                GlStateManager.bindTexture(0);
                GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1f);
                GlStateManager.enableTexture2D();
                GlStateManager.enableAlpha();
                GlStateManager.disableBlend();
                GlStateManager.color(1f, 1f, 1f, 1f);
            }
        }

        int overlayAlpha = Math.max(0, Math.min(255, (int) (90f * clamp01(openProgress))));
        if (overlayAlpha > 0) {
            Gui.drawRect(0, 0, screenW, screenH, (overlayAlpha << 24) | 0x090C12);
            GlStateManager.enableTexture2D();
            GlStateManager.enableAlpha();
            GlStateManager.disableBlend();
            GlStateManager.color(1f, 1f, 1f, 1f);
        }
    }

    private static int savedProgram;

    private static void beginShapeState(boolean textured) {
        savedProgram = OptifineUtil.saveProgram();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.disableAlpha();
        GlStateManager.disableCull();
        if (textured) {
            GlStateManager.enableTexture2D();
        } else {
            GlStateManager.disableTexture2D();
        }
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static void endShapeState(boolean unbindProgram) {
        if (unbindProgram) {
            OptifineUtil.restoreProgram(savedProgram);
            savedProgram = 0;
        }
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static void emitUnitQuad(float x, float y, float w, float h) {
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
    }

    private static void emitPaddedQuad(float x, float y, float w, float h, float pad) {
        float u0 = -pad / w;
        float v0 = -pad / h;
        float u1 = 1f + pad / w;
        float v1 = 1f + pad / h;
        float qx = x - pad;
        float qy = y - pad;
        float qw = w + pad * 2f;
        float qh = h + pad * 2f;
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(u0, v0);
        GL11.glVertex2f(qx, qy);
        GL11.glTexCoord2f(u0, v1);
        GL11.glVertex2f(qx, qy + qh);
        GL11.glTexCoord2f(u1, v1);
        GL11.glVertex2f(qx + qw, qy + qh);
        GL11.glTexCoord2f(u1, v0);
        GL11.glVertex2f(qx + qw, qy);
        GL11.glEnd();
    }

    private static void emitRoundedPerimeter(float x, float y, float w, float h, float r, int segments) {
        float[] cx = {x + w - r, x + r, x + r, x + w - r};
        float[] cy = {y + h - r, y + h - r, y + r, y + r};
        float[] start = {0f, 90f, 180f, 270f};
        for (int c = 0; c < 4; c++) {
            for (int i = 0; i <= segments; i++) {
                double rad = Math.toRadians(start[c] + (90f * i) / segments);
                GL11.glVertex2d(cx[c] + Math.cos(rad) * r, cy[c] + Math.sin(rad) * r);
            }
        }
    }

    private static void drawRoundedRectFallback(float x, float y, float w, float h, float r, int color) {
        beginShapeState(false);
        try {
            setGlColor(color);
            int segments = Math.max(4, Math.min(16, (int) Math.ceil(r * 2f)));
            GL11.glBegin(GL11.GL_POLYGON);
            emitRoundedPerimeter(x, y, w, h, r, segments);
            GL11.glEnd();
        } finally {
            endShapeState(false);
        }
    }

    private static void drawRoundedOutlineFallback(float x, float y, float w, float h, float r, float lineW, int color) {
        beginShapeState(false);
        try {
            setGlColor(color);
            GL11.glLineWidth(Math.max(1f, lineW));
            GL11.glEnable(GL11.GL_LINE_SMOOTH);
            GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);
            int segments = Math.max(4, Math.min(16, (int) Math.ceil(r * 2f)));
            GL11.glBegin(GL11.GL_LINE_LOOP);
            emitRoundedPerimeter(x, y, w, h, r, segments);
            GL11.glEnd();
            GL11.glDisable(GL11.GL_LINE_SMOOTH);
            GL11.glLineWidth(1f);
        } finally {
            endShapeState(false);
        }
    }

    private static void drawRadialGlowFallback(float cx, float cy, float radius, int rgb, float alpha) {
        beginShapeState(false);
        try {
            GL11.glShadeModel(GL11.GL_SMOOTH);
            float r = ((rgb >> 16) & 0xFF) / 255f;
            float g = ((rgb >> 8) & 0xFF) / 255f;
            float b = (rgb & 0xFF) / 255f;
            int segments = 24;
            GL11.glBegin(GL11.GL_TRIANGLE_FAN);
            GlStateManager.color(r, g, b, alpha);
            GL11.glVertex2f(cx, cy);
            GlStateManager.color(r, g, b, 0f);
            for (int i = 0; i <= segments; i++) {
                double rad = (Math.PI * 2.0 * i) / segments;
                GL11.glVertex2d(cx + Math.cos(rad) * radius, cy + Math.sin(rad) * radius);
            }
            GL11.glEnd();
            GL11.glShadeModel(GL11.GL_FLAT);
        } finally {
            endShapeState(false);
        }
    }

    private static void drawHsvSquareFallback(float x, float y, float w, float h, float hue) {
        int pure = java.awt.Color.HSBtoRGB(hue, 1f, 1f);
        float pr = ((pure >> 16) & 0xFF) / 255f;
        float pg = ((pure >> 8) & 0xFF) / 255f;
        float pb = (pure & 0xFF) / 255f;
        beginShapeState(false);
        try {
            GL11.glShadeModel(GL11.GL_SMOOTH);
            GL11.glBegin(GL11.GL_QUADS);
            GlStateManager.color(1f, 1f, 1f, 1f);
            GL11.glVertex2f(x, y);
            GlStateManager.color(1f, 1f, 1f, 1f);
            GL11.glVertex2f(x, y + h);
            GlStateManager.color(pr, pg, pb, 1f);
            GL11.glVertex2f(x + w, y + h);
            GlStateManager.color(pr, pg, pb, 1f);
            GL11.glVertex2f(x + w, y);
            GL11.glEnd();

            GL11.glBegin(GL11.GL_QUADS);
            GlStateManager.color(0f, 0f, 0f, 0f);
            GL11.glVertex2f(x, y);
            GlStateManager.color(0f, 0f, 0f, 1f);
            GL11.glVertex2f(x, y + h);
            GlStateManager.color(0f, 0f, 0f, 1f);
            GL11.glVertex2f(x + w, y + h);
            GlStateManager.color(0f, 0f, 0f, 0f);
            GL11.glVertex2f(x + w, y);
            GL11.glEnd();
            GL11.glShadeModel(GL11.GL_FLAT);
        } finally {
            endShapeState(false);
        }
    }

    private static void drawHueBarFallback(float x, float y, float w, float h) {
        int steps = 6;
        beginShapeState(false);
        try {
            GL11.glShadeModel(GL11.GL_SMOOTH);
            GL11.glBegin(GL11.GL_QUAD_STRIP);
            for (int i = 0; i <= steps; i++) {
                float t = i / (float) steps;
                int c = java.awt.Color.HSBtoRGB(t, 1f, 1f);
                setGlColor(0xFF000000 | (c & 0xFFFFFF));
                float px = x + w * t;
                GL11.glVertex2f(px, y);
                GL11.glVertex2f(px, y + h);
            }
            GL11.glEnd();
            GL11.glShadeModel(GL11.GL_FLAT);
        } finally {
            endShapeState(false);
        }
    }

    private static void drawRainbowCircleFallback(float cx, float cy, float radius) {
        int segments = 24;
        beginShapeState(false);
        try {
            GL11.glShadeModel(GL11.GL_SMOOTH);
            GL11.glBegin(GL11.GL_TRIANGLE_FAN);
            GlStateManager.color(1f, 1f, 1f, 1f);
            GL11.glVertex2f(cx, cy);
            for (int i = 0; i <= segments; i++) {
                float t = i / (float) segments;
                double rad = Math.PI * 2.0 * t;
                int c = java.awt.Color.HSBtoRGB(t, 0.92f, 1f);
                setGlColor(0xFF000000 | (c & 0xFFFFFF));
                GL11.glVertex2d(cx + Math.cos(rad) * radius, cy + Math.sin(rad) * radius);
            }
            GL11.glEnd();
            GL11.glShadeModel(GL11.GL_FLAT);
        } finally {
            endShapeState(false);
        }
    }

    private static void setUniformColor4(int loc, int argb) {
        GL20.glUniform4f(
                loc,
                ((argb >> 16) & 0xFF) / 255f,
                ((argb >> 8) & 0xFF) / 255f,
                (argb & 0xFF) / 255f,
                ((argb >>> 24) & 0xFF) / 255f
        );
    }

    private static void setUniformRgb3(int loc, int rgb) {
        GL20.glUniform3f(
                loc,
                ((rgb >> 16) & 0xFF) / 255f,
                ((rgb >> 8) & 0xFF) / 255f,
                (rgb & 0xFF) / 255f
        );
    }

    private static void setGlColor(int argb) {
        GlStateManager.color(
                ((argb >> 16) & 0xFF) / 255f,
                ((argb >> 8) & 0xFF) / 255f,
                (argb & 0xFF) / 255f,
                ((argb >>> 24) & 0xFF) / 255f
        );
    }

    private static float clampRadius(float r, float w, float h) {
        return Math.max(0f, Math.min(r, Math.min(w, h) * 0.5f));
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    /** Renders a PNG icon texture tinted with an ARGB color using smooth GL_LINEAR filtering. */
    public static void drawTintedTexture(net.minecraft.util.ResourceLocation location,
                                         float x, float y, float w, float h, int argb) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.getTextureManager() == null || location == null) {
            return;
        }
        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        GlStateManager.enableTexture2D();
        mc.getTextureManager().bindTexture(location);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        setGlColor(argb);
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
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    /** Draws a horizontal ARGB gradient quad (used for Rise's sidebar drop-shadow edge). */
    public static void drawHorizontalGradient(float x, float y, float w, float h, int leftArgb, int rightArgb) {
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GL11.glBegin(GL11.GL_QUADS);
        setGlColor(leftArgb);
        GL11.glVertex2f(x, y);
        GL11.glVertex2f(x, y + h);
        setGlColor(rightArgb);
        GL11.glVertex2f(x + w, y + h);
        GL11.glVertex2f(x + w, y);
        GL11.glEnd();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableTexture2D();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }
}
