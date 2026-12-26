package dev.ryanhcode.sable.mixin.sublevel_render;

import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Obsolete in MC 26.4.1: {@code globalBlockEntities} was removed from {@link SectionRenderDispatcher.RenderSection}
 * (tracked on {@code ClientLevel} instead).
 */
@Mixin(SectionRenderDispatcher.RenderSection.class)
public interface RenderSectionAccessor {
}
