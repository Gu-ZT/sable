package dev.ryanhcode.sable.mixin.dynamic_directional_shading;

import net.minecraft.client.renderer.block.ModelBlockRenderer;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Obsolete in MC 26.4.1: {@code ModelBlockRenderer.Cache} was removed.
 * Optional dynamic directional shading is disabled for Milestone 1.
 */
@Mixin(ModelBlockRenderer.class)
public class ModelBlockRendererCacheMixin {
}
