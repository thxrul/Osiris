package myau.util;

import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import java.lang.reflect.Method;

/**
 * OptiFine detection and compatibility helper to prevent blur and shader pipeline
 * interference when OptiFine Fast Render, Shaders, or Antialiasing are active.
 */
public final class OptifineUtil {
    private static final String[] CONFIG_CLASS_NAMES = {
            "net.optifine.Config",
            "Config",
            "net.minecraft.src.Config"
    };

    private static Boolean optifineLoaded = null;
    private static Class<?> configClass = null;
    private static Method isFastRenderMethod = null;
    private static Method isShadersMethod = null;
    private static Method isAntialiasingMethod = null;

    private static void init() {
        if (optifineLoaded != null) return;
        for (String name : CONFIG_CLASS_NAMES) {
            try {
                configClass = Class.forName(name);
                optifineLoaded = true;
                break;
            } catch (ClassNotFoundException ignored) {
            }
        }
        if (configClass == null) {
            optifineLoaded = false;
            return;
        }

        try {
            isFastRenderMethod = configClass.getMethod("isFastRender");
        } catch (Throwable ignored) {}

        try {
            isShadersMethod = configClass.getMethod("isShaders");
        } catch (Throwable ignored) {}

        try {
            isAntialiasingMethod = configClass.getMethod("isAntialiasing");
        } catch (Throwable ignored) {}
    }

    public static boolean isOptifinePresent() {
        init();
        return Boolean.TRUE.equals(optifineLoaded);
    }

    public static boolean isFastRender() {
        init();
        if (!isOptifinePresent() || isFastRenderMethod == null) return false;
        try {
            Object result = isFastRenderMethod.invoke(null);
            return result instanceof Boolean && (Boolean) result;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isShaders() {
        init();
        if (!isOptifinePresent() || isShadersMethod == null) return false;
        try {
            Object result = isShadersMethod.invoke(null);
            return result instanceof Boolean && (Boolean) result;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isAntialiasing() {
        init();
        if (!isOptifinePresent() || isAntialiasingMethod == null) return false;
        try {
            Object result = isAntialiasingMethod.invoke(null);
            return result instanceof Boolean && (Boolean) result;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Checks whether Minecraft's framebuffer pipeline is usable (OptiFine disables
     * OpenGlHelper.isFramebufferEnabled() whenever Fast Render or Antialiasing is on).
     */
    public static boolean isFramebufferEnabledSafe() {
        try {
            return OpenGlHelper.isFramebufferEnabled();
        } catch (Throwable t) {
            // Headless unit tests without initialized GL/Minecraft
            return true;
        }
    }

    /**
     * Determines whether custom framebuffer blur/outline shaders should be safely bypassed
     * to avoid breaking or corrupting OptiFine rendering (matches OptiFine's own
     * RenderGlobal entity-outline guard: !isFastRender && !isShaders && !isAntialiasing).
     */
    public static boolean shouldBypassBlur() {
        return isFastRender() || isShaders() || isAntialiasing() || !isFramebufferEnabledSafe();
    }

    /**
     * Saves the active GLSL program only when OptiFine ShadersMod is active, avoiding
     * glGetInteger pipeline stalls during normal rendering.
     */
    public static int saveProgram() {
        if (!isShaders()) {
            return 0;
        }
        try {
            return GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        } catch (Throwable t) {
            return 0;
        }
    }

    /**
     * Restores the previously bound GLSL program (0 when ShadersMod is inactive).
     */
    public static void restoreProgram(int previousProgram) {
        GL20.glUseProgram(previousProgram);
    }

    private OptifineUtil() {}
}
