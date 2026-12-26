package myau.ui.impl.mainmenu;

import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

/**
 * GLSL 1.20 port of AstolfoVisuals' cosmic black-hole main menu backdrop shader,
 * tinted subtly toward the active client accent color.
 */
public final class AstolfoMenuShader {
    private static final String VERT_SRC =
            "#version 120\n" +
            "varying vec2 v_uv;\n" +
            "void main() {\n" +
            "    v_uv = gl_MultiTexCoord0.st;\n" +
            "    gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex;\n" +
            "}\n";

    private static final String FRAG_SRC =
            "#version 120\n" +
            "varying vec2 v_uv;\n" +
            "uniform vec2 u_res;\n" +
            "uniform float u_time;\n" +
            "uniform vec2 u_mouse;\n" +
            "uniform vec3 u_accent;\n" +
            "const int ITERS = 68;\n" +
            "const float PI = 3.14159265359;\n" +
            "float hash(vec3 p) {\n" +
            "    p = fract(p * vec3(0.1031, 0.1030, 0.0973));\n" +
            "    p += dot(p, p.zyx + 31.32);\n" +
            "    return fract((p.x + p.y) * p.z);\n" +
            "}\n" +
            "float noise(vec3 x) {\n" +
            "    vec3 p = floor(x);\n" +
            "    vec3 f = fract(x);\n" +
            "    f = f * f * (3.0 - 2.0 * f);\n" +
            "    return mix(mix(mix(hash(p), hash(p + vec3(1.0,0.0,0.0)), f.x),\n" +
            "                   mix(hash(p + vec3(0.0,1.0,0.0)), hash(p + vec3(1.0,1.0,0.0)), f.x), f.y),\n" +
            "               mix(mix(hash(p + vec3(0.0,0.0,1.0)), hash(p + vec3(1.0,0.0,1.0)), f.x),\n" +
            "                   mix(hash(p + vec3(0.0,1.0,1.0)), hash(p + vec3(1.0,1.0,1.0)), f.x), f.y), f.z) * 2.0 - 1.0;\n" +
            "}\n" +
            "float sat(float x) { return clamp(x, 0.0, 1.0); }\n" +
            "float pcurve(float x, float a, float b) {\n" +
            "    x = sat(x);\n" +
            "    float k = pow(a + b, a + b) / (pow(a, a) * pow(b, b));\n" +
            "    return k * pow(x, a) * pow(1.0 - x, b);\n" +
            "}\n" +
            "float sdTorus(vec3 p, vec2 t) {\n" +
            "    vec2 q = vec2(length(p.xz) - t.x, p.y);\n" +
            "    return length(q) - t.y;\n" +
            "}\n" +
            "vec3 rot(vec3 p, float x, float y, float z) {\n" +
            "    mat3 mx = mat3(1.0,0.0,0.0, 0.0,cos(x),sin(x), 0.0,-sin(x),cos(x));\n" +
            "    mat3 my = mat3(cos(y),0.0,-sin(y), 0.0,1.0,0.0, sin(y),0.0,cos(y));\n" +
            "    mat3 mz = mat3(cos(z),sin(z),0.0, -sin(z),cos(z),0.0, 0.0,0.0,1.0);\n" +
            "    return my * (mz * (mx * p));\n" +
            "}\n" +
            "void main() {\n" +
            "    vec2 uv = v_uv;\n" +
            "    float aspect = u_res.x / max(u_res.y, 1.0);\n" +
            "    vec3 eyevec = normalize(vec3((uv * 2.0 - 1.0) * vec2(aspect, 1.0), 4.6));\n" +
            "    vec3 eyepos = vec3(u_mouse.x * 1.4 - 0.7, 0.0, -9.5);\n" +
            "    vec3 ang = vec3(u_mouse.y * 0.06 + 0.06, 1.0 + u_mouse.x * 0.7, -0.42);\n" +
            "    eyevec = rot(eyevec, ang.x, ang.y, ang.z);\n" +
            "    eyepos = rot(eyepos, ang.x, ang.y, ang.z);\n" +
            "    vec3 col = vec3(0.0);\n" +
            "    float alpha = 0.0;\n" +
            "    float far = 15.0;\n" +
            "    float stepLen = far / float(ITERS);\n" +
            "    vec3 pos = eyepos;\n" +
            "    vec3 tint = mix(vec3(1.0), u_accent, 0.55);\n" +
            "    for (int i = 0; i < ITERS; i++) {\n" +
            "        float d = length(pos);\n" +
            "        if (d < 0.22) break;\n" +
            "        float warp = 1.0 / (d * d + 0.0001);\n" +
            "        eyevec = normalize(eyevec + (-pos / d) * warp * 4.8 * stepLen / far);\n" +
            "        pos += eyevec * stepLen;\n" +
            "        float radial = 1.0 - sat((d - 0.55) / 5.3 * 0.5);\n" +
            "        float cov = pcurve(radial, 4.0, 0.9) * sat(1.0 - abs(pos.y) / max(0.001, 0.12 * radial));\n" +
            "        float glow = 1.0 / (pow(max(0.0, 1.0 - radial), 2.0) * 240.0 + 0.004);\n" +
            "        float bf = 1.0 / (pos.y * pos.y * 42.0 + pow(abs(d - 0.55) + 0.4, 4.0) * 0.04 + 0.0004);\n" +
            "        vec3 dust = tint * glow * 0.12;\n" +
            "        vec3 b = tint * min(8.0, pow(bf, 1.25));\n" +
            "        dust = mix(dust, b * 1.4, sat(1.0 - cov));\n" +
            "        cov = sat(cov * 0.7 + min(1.0, bf * bf * 0.05));\n" +
            "        if (cov > 0.015) {\n" +
            "            vec3 rc = vec3(d * 1.5, atan(-pos.x, -pos.z) * 1.5 + u_time * 0.07, pos.y * 1.5);\n" +
            "            float n = (noise(rc * 3.0) * 0.5 + 0.5) * (noise(rc * 7.5 + 12.0) * 0.5 + 0.5);\n" +
            "            cov = sat(cov * n * 18.0 / float(ITERS));\n" +
            "            col = (1.0 - alpha) * max(vec3(0.0), dust) * cov + col;\n" +
            "            alpha = (1.0 - alpha) * cov + alpha;\n" +
            "        }\n" +
            "        float td = length(sdTorus(pos + vec3(0.0, -0.05, 0.0), vec2(1.0, 0.01)));\n" +
            "        if (d >= 0.5) col += tint * (1.0 / (td * td + 0.006)) * (0.045 / float(ITERS)) * (1.0 - alpha);\n" +
            "    }\n" +
            "    col = col / (1.0 + col);\n" +
            "    col = pow(max(col, vec3(0.0)), vec3(0.85)) * 0.72 + vec3(0.025, 0.025, 0.036);\n" +
            "    gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);\n" +
            "}\n";

    private static int programId = -1;
    private static int uRes = -1, uTime = -1, uMouse = -1, uAccent = -1;
    private static boolean tried;
    private static final long START_MS = System.currentTimeMillis();

    private AstolfoMenuShader() {
    }

    private static boolean ensureProgram() {
        if (tried) {
            return programId > 0;
        }
        tried = true;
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
            uRes = GL20.glGetUniformLocation(prog, "u_res");
            uTime = GL20.glGetUniformLocation(prog, "u_time");
            uMouse = GL20.glGetUniformLocation(prog, "u_mouse");
            uAccent = GL20.glGetUniformLocation(prog, "u_accent");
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

    public static boolean render(int width, int height, int mouseX, int mouseY, int accentRgb) {
        if (!ensureProgram() || width <= 0 || height <= 0) {
            return false;
        }
        float t = (System.currentTimeMillis() - START_MS) / 1000f;
        float mx = Math.max(0f, Math.min(1f, mouseX / (float) width));
        float my = Math.max(0f, Math.min(1f, mouseY / (float) height));
        float r = ((accentRgb >> 16) & 0xFF) / 255f;
        float g = ((accentRgb >> 8) & 0xFF) / 255f;
        float b = (accentRgb & 0xFF) / 255f;

        GlStateManager.disableTexture2D();
        GlStateManager.disableAlpha();
        GlStateManager.disableBlend();
        GL20.glUseProgram(programId);
        GL20.glUniform2f(uRes, width, height);
        GL20.glUniform1f(uTime, t);
        GL20.glUniform2f(uMouse, mx, my);
        GL20.glUniform3f(uAccent, r, g, b);

        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0f, 0f);
        GL11.glVertex2f(0f, 0f);
        GL11.glTexCoord2f(0f, 1f);
        GL11.glVertex2f(0f, height);
        GL11.glTexCoord2f(1f, 1f);
        GL11.glVertex2f(width, height);
        GL11.glTexCoord2f(1f, 0f);
        GL11.glVertex2f(width, 0f);
        GL11.glEnd();

        GL20.glUseProgram(0);
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        return true;
    }
}
