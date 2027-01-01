package dev.ryanhcode.sable.mixinterface.entity.entity_rendering;

import dev.ryanhcode.sable.mixinhelpers.entity.entity_rendering.shadows.SubLevelEntityShadowRenderer;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.List;

public interface SubLevelEntityRenderStateExtension {

    @Nullable
    List<SubLevelEntityShadowRenderer.ShadowQuad> sable$getSubLevelShadowQuads();

    void sable$setSubLevelShadowQuads(@Nullable List<SubLevelEntityShadowRenderer.ShadowQuad> quads);

    @Nullable
    Quaternionf sable$getSubLevelOrientation();

    void sable$setSubLevelOrientation(@Nullable Quaternionf orientation);
}
