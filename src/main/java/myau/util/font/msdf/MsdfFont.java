package myau.util.font.msdf;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL20;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Lightweight GLSL 1.20 Multi-channel Signed Distance Field (MTSDF) font renderer
 * for AstolfoVisuals' bundled font atlases, compatible with MC 1.8.9 and OptiFine.
 */
public final class MsdfFont {
    private static final String VERT_SRC =
            "#version 120\n" +
            "void main() {\n" +
            "    gl_TexCoord[0] = gl_MultiTexCoord0;\n" +
            "    gl_FrontColor = gl_Color;\n" +
            "    gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex;\n" +
            "}\n";

    private static final String FRAG_SRC =
            "#version 120\n" +
            "uniform sampler2D u_tex;\n" +
            "uniform vec2 u_texSize;\n" +
            "uniform float u_range;\n" +
            "uniform float u_thickness;\n" +
            "float median(vec3 c) {\n" +
            "    return max(min(c.r, c.g), min(max(c.r, c.g), c.b));\n" +
            "}\n" +
            "void main() {\n" +
            "    vec3 msd = texture2D(u_tex, gl_TexCoord[0].st).rgb;\n" +
            "    float sd = median(msd) - 0.5 + u_thickness;\n" +
            "    vec2 unitRange = vec2(u_range) / u_texSize;\n" +
            "    vec2 screenTexSize = vec2(1.0) / max(fwidth(gl_TexCoord[0].st), vec2(0.00001));\n" +
            "    float screenPxRange = max(0.5 * dot(unitRange, screenTexSize), 1.0);\n" +
            "    float alpha = clamp(sd * screenPxRange + 0.5, 0.0, 1.0);\n" +
            "    if (alpha < 0.01) discard;\n" +
            "    gl_FragColor = vec4(gl_Color.rgb, gl_Color.a * alpha);\n" +
            "}\n";

    private static int programId = -1;
    private static int uTex = -1, uTexSize = -1, uRange = -1, uThickness = -1;
    private static boolean shaderTried;

    private static final Map<String, MsdfFont> CACHE = new HashMap<>();

    private final int textureId;
    private final float atlasW;
    private final float atlasH;
    private final float distanceRange;
    private final float lineHeight;
    private final float ascender;
    private final Map<Integer, Glyph> glyphs;
    private final float defaultAdvance;

    private static final class Glyph {
        final float advance;
        final boolean hasQuad;
        final float pLeft, pBottom, pRight, pTop;
        final float u0, v0, u1, v1;

        Glyph(float advance, boolean hasQuad, float pLeft, float pBottom, float pRight, float pTop,
              float u0, float v0, float u1, float v1) {
            this.advance = advance;
            this.hasQuad = hasQuad;
            this.pLeft = pLeft;
            this.pBottom = pBottom;
            this.pRight = pRight;
            this.pTop = pTop;
            this.u0 = u0;
            this.v0 = v0;
            this.u1 = u1;
            this.v1 = v1;
        }
    }

    private MsdfFont(int textureId, float atlasW, float atlasH, float distanceRange,
                     float lineHeight, float ascender, Map<Integer, Glyph> glyphs) {
        this.textureId = textureId;
        this.atlasW = atlasW;
        this.atlasH = atlasH;
        this.distanceRange = distanceRange;
        this.lineHeight = lineHeight;
        this.ascender = ascender;
        this.glyphs = glyphs;
        Glyph space = glyphs.get(32);
        this.defaultAdvance = space != null ? space.advance : 0.28f;
    }

    public static MsdfFont get(String name) {
        if (name == null) {
            return null;
        }
        if (CACHE.containsKey(name)) {
            return CACHE.get(name);
        }
        MsdfFont loaded = load(name);
        CACHE.put(name, loaded);
        return loaded;
    }

    private static MsdfFont load(String name) {
        String base = "/assets/myau/msdf/" + name;
        try (InputStream jsonIn = MsdfFont.class.getResourceAsStream(base + ".json");
             InputStream pngIn = MsdfFont.class.getResourceAsStream(base + ".png")) {
            if (jsonIn == null || pngIn == null) {
                return null;
            }
            JsonObject root = new JsonParser().parse(new InputStreamReader(jsonIn, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject atlas = root.getAsJsonObject("atlas");
            float atlasW = atlas.get("width").getAsFloat();
            float atlasH = atlas.get("height").getAsFloat();
            float range = atlas.get("distanceRange").getAsFloat();
            boolean yBottom = !atlas.has("yOrigin") || "bottom".equalsIgnoreCase(atlas.get("yOrigin").getAsString());

            JsonObject metrics = root.getAsJsonObject("metrics");
            float lineHeight = metrics.has("lineHeight") ? metrics.get("lineHeight").getAsFloat() : 1.15f;
            float ascender = metrics.has("ascender") ? metrics.get("ascender").getAsFloat() : 0.85f;

            Map<Integer, Glyph> glyphs = new HashMap<>();
            JsonArray arr = root.getAsJsonArray("glyphs");
            float fallbackAsc = 0f;
            for (JsonElement el : arr) {
                JsonObject g = el.getAsJsonObject();
                int code = g.get("unicode").getAsInt();
                float adv = g.has("advance") ? g.get("advance").getAsFloat() : 0.28f;
                if (g.has("planeBounds") && g.has("atlasBounds")) {
                    JsonObject pb = g.getAsJsonObject("planeBounds");
                    JsonObject ab = g.getAsJsonObject("atlasBounds");
                    float pl = pb.get("left").getAsFloat();
                    float pbBot = pb.get("bottom").getAsFloat();
                    float pr = pb.get("right").getAsFloat();
                    float pt = pb.get("top").getAsFloat();
                    if (code == 'H' || code == 'A') {
                        fallbackAsc = Math.max(fallbackAsc, pt);
                    }
                    float u0 = ab.get("left").getAsFloat() / atlasW;
                    float u1 = ab.get("right").getAsFloat() / atlasW;
                    float v0, v1;
                    if (yBottom) {
                        v0 = 1.0f - ab.get("top").getAsFloat() / atlasH;
                        v1 = 1.0f - ab.get("bottom").getAsFloat() / atlasH;
                    } else {
                        v0 = ab.get("top").getAsFloat() / atlasH;
                        v1 = ab.get("bottom").getAsFloat() / atlasH;
                    }
                    glyphs.put(code, new Glyph(adv, true, pl, pbBot, pr, pt, u0, v0, u1, v1));
                } else {
                    glyphs.put(code, new Glyph(adv, false, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f));
                }
            }
            if (ascender <= 0.1f) {
                ascender = fallbackAsc > 0.2f ? fallbackAsc + 0.08f : 0.85f;
            }

            BufferedImage img = ImageIO.read(pngIn);
            if (img == null) {
                return null;
            }
            int texId = uploadTexture(img);
            return new MsdfFont(texId, atlasW, atlasH, range, lineHeight, ascender, glyphs);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static int uploadTexture(BufferedImage img) {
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
        int texId = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texId);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        return texId;
    }

    private static boolean ensureShader() {
        if (shaderTried) {
            return programId > 0;
        }
        shaderTried = true;
        try {
            int vs = compile(GL20.GL_VERTEX_SHADER, VERT_SRC);
            int fs = compile(GL20.GL_FRAGMENT_SHADER, FRAG_SRC);
            if (vs == 0 || fs == 0) {
                return false;
            }
            int prog = GL20.glCreateProgram();
            GL20.glAttachShader(prog, vs);
            GL20.glAttachShader(prog, fs);
            GL20.glLinkProgram(prog);
            if (GL20.glGetProgrami(prog, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
                GL20.glDeleteProgram(prog);
                return false;
            }
            GL20.glDeleteShader(vs);
            GL20.glDeleteShader(fs);
            programId = prog;
            uTex = GL20.glGetUniformLocation(prog, "u_tex");
            uTexSize = GL20.glGetUniformLocation(prog, "u_texSize");
            uRange = GL20.glGetUniformLocation(prog, "u_range");
            uThickness = GL20.glGetUniformLocation(prog, "u_thickness");
            return true;
        } catch (Throwable ignored) {
            programId = 0;
            return false;
        }
    }

    private static int compile(int type, String src) {
        int id = GL20.glCreateShader(type);
        GL20.glShaderSource(id, src);
        GL20.glCompileShader(id);
        if (GL20.glGetShaderi(id, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            GL20.glDeleteShader(id);
            return 0;
        }
        return id;
    }

    public float getStringWidth(String text, float size) {
        if (text == null || text.isEmpty()) {
            return 0f;
        }
        float w = 0f;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\u00a7' && i + 1 < text.length()) {
                i++;
                continue;
            }
            Glyph g = glyphs.get((int) c);
            w += (g != null ? g.advance : defaultAdvance) * size;
        }
        return w;
    }

    public float getHeight(float size) {
        return size * Math.min(1.0f, this.lineHeight * 0.85f);
    }

    public void drawString(String text, float x, float y, float size, int argb) {
        if (text == null || text.isEmpty() || !ensureShader() || textureId <= 0) {
            return;
        }
        float a = ((argb >>> 24) & 0xFF) / 255f;
        float r = ((argb >> 16) & 0xFF) / 255f;
        float g = ((argb >> 8) & 0xFF) / 255f;
        float b = (argb & 0xFF) / 255f;
        if (a <= 0.005f) {
            return;
        }

        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.disableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.bindTexture(this.textureId);

        GL20.glUseProgram(programId);
        GL20.glUniform1i(uTex, 0);
        GL20.glUniform2f(uTexSize, this.atlasW, this.atlasH);
        GL20.glUniform1f(uRange, this.distanceRange);
        GL20.glUniform1f(uThickness, 0.02f);

        float baselineY = y + size * this.ascender * 0.90f;
        float penX = x;

        GL11.glColor4f(r, g, b, a);
        GL11.glBegin(GL11.GL_QUADS);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\u00a7' && i + 1 < text.length()) {
                i++;
                continue;
            }
            Glyph glyph = glyphs.get((int) c);
            if (glyph == null) {
                penX += defaultAdvance * size;
                continue;
            }
            if (glyph.hasQuad) {
                float x0 = penX + glyph.pLeft * size;
                float x1 = penX + glyph.pRight * size;
                float y0 = baselineY - glyph.pTop * size;
                float y1 = baselineY - glyph.pBottom * size;
                GL11.glTexCoord2f(glyph.u0, glyph.v0);
                GL11.glVertex2f(x0, y0);
                GL11.glTexCoord2f(glyph.u0, glyph.v1);
                GL11.glVertex2f(x0, y1);
                GL11.glTexCoord2f(glyph.u1, glyph.v1);
                GL11.glVertex2f(x1, y1);
                GL11.glTexCoord2f(glyph.u1, glyph.v0);
                GL11.glVertex2f(x1, y0);
            }
            penX += glyph.advance * size;
        }
        GL11.glEnd();

        GL20.glUseProgram(0);
        GlStateManager.bindTexture(0);
        GlStateManager.enableAlpha();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }
}
