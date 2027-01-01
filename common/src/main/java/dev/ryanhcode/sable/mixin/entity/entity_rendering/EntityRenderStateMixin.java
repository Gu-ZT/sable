package dev.ryanhcode.sable.mixin.entity.entity_rendering;

import dev.ryanhcode.sable.mixinhelpers.entity.entity_rendering.shadows.SubLevelEntityShadowRenderer;
import dev.ryanhcode.sable.mixinterface.entity.entity_rendering.SubLevelEntityRenderStateExtension;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;

@Mixin(EntityRenderState.class)
public class EntityRenderStateMixin implements SubLevelEntityRenderStateExtension {

    @Unique
    private @Nullable List<SubLevelEntityShadowRenderer.ShadowQuad> sable$subLevelShadowQuads;

    @Unique
    private @Nullable Quaternionf sable$subLevelOrientation;

    @Override
    public @Nullable List<SubLevelEntityShadowRenderer.ShadowQuad> sable$getSubLevelShadowQuads() {
        return this.sable$subLevelShadowQuads;
    }

    @Override
    public void sable$setSubLevelShadowQuads(final @Nullable List<SubLevelEntityShadowRenderer.ShadowQuad> quads) {
        this.sable$subLevelShadowQuads = quads;
    }

    @Override
    public @Nullable Quaternionf sable$getSubLevelOrientation() {
        return this.sable$subLevelOrientation;
    }

    @Override
    public void sable$setSubLevelOrientation(final @Nullable Quaternionf orientation) {
        this.sable$subLevelOrientation = orientation;
    }
}
