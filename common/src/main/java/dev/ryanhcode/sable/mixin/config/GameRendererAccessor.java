package dev.ryanhcode.sable.mixin.config;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Obsolete in MC 26.4.1: {@code ShaderInstance} and {@code GameRenderer#shaders} were replaced by Blaze3D {@code RenderPipeline}.
 */
@Mixin(GameRenderer.class)
public interface GameRendererAccessor {
}
