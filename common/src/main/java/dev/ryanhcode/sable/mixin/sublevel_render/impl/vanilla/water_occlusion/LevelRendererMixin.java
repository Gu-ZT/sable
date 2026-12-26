package dev.ryanhcode.sable.mixin.sublevel_render.impl.vanilla.water_occlusion;

import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Deferred to Phase 3: Water occlusion depth pass will be re-implemented on Blaze3D 26.4.1 RenderPass.
 */
@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
}
