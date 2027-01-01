package dev.ryanhcode.sable.mixin.entity.entity_rendering.shadows;

import dev.ryanhcode.sable.mixinhelpers.entity.entity_rendering.shadows.SubLevelEntityShadowRenderer;
import dev.ryanhcode.sable.mixinterface.entity.entity_rendering.SubLevelEntityRenderStateExtension;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Extracts sub-level entity shadow quads during {@link EntityRenderer#finalizeRenderState}.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererShadowMixin<T extends Entity, S extends EntityRenderState> {

    @Shadow
    protected abstract float getShadowStrength(S state);

    @Inject(method = "finalizeRenderState", at = @At("TAIL"))
    private void sable$extractSubLevelShadows(final T entity, final S state, final CallbackInfo ci) {
        final SubLevelEntityRenderStateExtension extension = (SubLevelEntityRenderStateExtension) state;
        final Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.options.entityShadows().get() || state.isInvisible || state.shadowRadius <= 0.0F) {
            extension.sable$setSubLevelShadowQuads(null);
            return;
        }

        final float pow = (float) ((1.0 - state.distanceToCameraSq / 256.0) * this.getShadowStrength(state));
        if (pow <= 0.0F) {
            extension.sable$setSubLevelShadowQuads(null);
            return;
        }

        extension.sable$setSubLevelShadowQuads(
                SubLevelEntityShadowRenderer.extractEntityShadowOnSubLevels(entity, pow, state.partialTick, state.shadowRadius)
        );
    }
}
