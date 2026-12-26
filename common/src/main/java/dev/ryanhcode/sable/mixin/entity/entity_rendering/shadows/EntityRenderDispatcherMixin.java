package dev.ryanhcode.sable.mixin.entity.entity_rendering.shadows;

import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Render shadows on sub-levels.
 * In MC 26.4.1, entity shadows moved to {@code EntityRenderState.ShadowPiece} extracted in
 * {@code EntityRenderer#extractShadow}. Sub-level shadow piece extraction is deferred to Phase 2C.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
}
