package dev.ryanhcode.sable.mixin.entity.entity_rendering.shadows;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.ryanhcode.sable.mixinhelpers.entity.entity_rendering.shadows.SubLevelEntityShadowRenderer;
import dev.ryanhcode.sable.mixinterface.entity.entity_rendering.SubLevelEntityRenderStateExtension;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Submits pre-extracted sub-level entity shadow quads via {@link SubmitNodeCollector}
 * so shadows render cleanly across both OpenGL and Vulkan backends.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

    @Inject(method = "submit", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"))
    private <S extends EntityRenderState> void sable$submitSubLevelShadows(final S renderState,
                                                                           final CameraRenderState camera,
                                                                           final double x,
                                                                           final double y,
                                                                           final double z,
                                                                           final PoseStack poseStack,
                                                                           final SubmitNodeCollector submitNodeCollector,
                                                                           final CallbackInfo ci) {
        final List<SubLevelEntityShadowRenderer.ShadowQuad> quads = ((SubLevelEntityRenderStateExtension) renderState).sable$getSubLevelShadowQuads();
        if (quads != null && !quads.isEmpty()) {
            submitNodeCollector.submitCustomGeometry(poseStack, SubLevelEntityShadowRenderer.SHADOW_RENDER_TYPE, (pose, consumer) ->
                    SubLevelEntityShadowRenderer.submitShadowQuads(pose, consumer, quads));
        }
    }
}
