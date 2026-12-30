package com.zzhalex.justdirethings.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.shader.Framebuffer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL30;

/** Draw into the scene color texture with a depth buffer shared only by the scanned ores. */
@SideOnly(Side.CLIENT)
final class OreDepthTarget {
    private int framebuffer;
    private int depth;
    private int width;
    private int height;
    private int destination;

    boolean begin(Framebuffer scene) {
        if (!OpenGlHelper.framebufferSupported || scene.framebufferObject <= 0 || scene.framebufferTexture <= 0
                || scene.framebufferTextureWidth <= 0 || scene.framebufferTextureHeight <= 0
                || GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING) != scene.framebufferObject) {
            return false;
        }

        destination = scene.framebufferObject;
        if (framebuffer == 0 || width != scene.framebufferTextureWidth || height != scene.framebufferTextureHeight) {
            release();
            width = scene.framebufferTextureWidth;
            height = scene.framebufferTextureHeight;
            framebuffer = OpenGlHelper.glGenFramebuffers();
            depth = OpenGlHelper.glGenRenderbuffers();
            if (framebuffer == 0 || depth == 0) {
                release();
                return false;
            }
            int previous = GL11.glGetInteger(GL30.GL_RENDERBUFFER_BINDING);
            try {
                OpenGlHelper.glBindRenderbuffer(OpenGlHelper.GL_RENDERBUFFER, depth);
                OpenGlHelper.glRenderbufferStorage(OpenGlHelper.GL_RENDERBUFFER, GL14.GL_DEPTH_COMPONENT24, width, height);
            } finally {
                OpenGlHelper.glBindRenderbuffer(OpenGlHelper.GL_RENDERBUFFER, previous);
            }
        }

        OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, framebuffer);
        OpenGlHelper.glFramebufferTexture2D(OpenGlHelper.GL_FRAMEBUFFER, OpenGlHelper.GL_COLOR_ATTACHMENT0,
                GL11.GL_TEXTURE_2D, scene.framebufferTexture, 0);
        OpenGlHelper.glFramebufferRenderbuffer(OpenGlHelper.GL_FRAMEBUFFER, OpenGlHelper.GL_DEPTH_ATTACHMENT,
                OpenGlHelper.GL_RENDERBUFFER, depth);
        if (OpenGlHelper.glCheckFramebufferStatus(OpenGlHelper.GL_FRAMEBUFFER) != OpenGlHelper.GL_FRAMEBUFFER_COMPLETE) {
            end();
            release();
            return false;
        }
        return true;
    }

    void end() {
        OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, destination);
    }

    void release() {
        if (framebuffer != 0) {
            OpenGlHelper.glDeleteFramebuffers(framebuffer);
            framebuffer = 0;
        }
        if (depth != 0) {
            OpenGlHelper.glDeleteRenderbuffers(depth);
            depth = 0;
        }
    }
}
