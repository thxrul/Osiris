package myau.util.shader;

import net.minecraft.client.shader.Framebuffer;
import myau.util.RenderUtil;

public class BlurUtils {
    private static Framebuffer stencilFrameBufferBlur = new Framebuffer(1, 1, false);
    private static Framebuffer stencilFrameBufferBloom = new Framebuffer(1, 1, false);

    public static void prepareBlur() {
        if (myau.util.OptifineUtil.shouldBypassBlur()) return;
        stencilFrameBufferBlur = RenderUtil.createFrameBuffer(stencilFrameBufferBlur);
        stencilFrameBufferBlur.framebufferClear();
        stencilFrameBufferBlur.bindFramebuffer(false);
    }

    public static void prepareBloom() {
        if (myau.util.OptifineUtil.shouldBypassBlur()) return;
        stencilFrameBufferBloom = RenderUtil.createFrameBuffer(stencilFrameBufferBloom);
        stencilFrameBufferBloom.framebufferClear();
        stencilFrameBufferBloom.bindFramebuffer(false);
    }

    public static void blurEnd(int passes, float radius) {
        if (myau.util.OptifineUtil.shouldBypassBlur()) return;
        stencilFrameBufferBlur.unbindFramebuffer();
        KawaseBlur.renderBlur(stencilFrameBufferBlur.framebufferTexture, passes, radius);
    }

    public static void bloomEnd(int passes, float radius) {
        if (myau.util.OptifineUtil.shouldBypassBlur()) return;
        stencilFrameBufferBloom.unbindFramebuffer();
        KawaseBloom.renderBlur(stencilFrameBufferBloom.framebufferTexture, passes, radius);
    }

    public static void prepareRiseBloom() {
        if (myau.util.OptifineUtil.shouldBypassBlur()) return;
        RiseBloomShader.prepareBloom();
    }

    public static void riseBloomEnd(int radius, float compression) {
        if (myau.util.OptifineUtil.shouldBypassBlur()) return;
        RiseBloomShader.bloomEnd(radius, compression);
    }
}
