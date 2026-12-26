package dev.ryanhcode.sable.mixin.entity.entities_stick_sublevels;

import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;

/**
 * TODO(26.4.1): EntityRenderDispatcher.renderHitbox was removed in MC 26.x (moved to Gizmos / EntityHitboxDebugRenderer).
 * Re-implement debug hitbox overlays on the 26.4.1 debug renderer or remove this mixin from sable.mixins.json.
 */
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
}
