package dev.ryanhcode.sable.mixin.entity.entity_rotations_and_riding;

import net.minecraft.client.renderer.entity.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;

/**
 * TODO(26.4.1): EntityRenderer.renderNameTag was replaced by submitNameDisplay(EntityRenderState, PoseStack, SubmitNodeCollector, CameraRenderState, int).
 * Counter-rotating name tags against entity sublevel orientation should be migrated onto CameraRenderState / EntityRenderState.
 */
@Mixin(EntityRenderer.class)
public class EntityRendererMixin {
}
