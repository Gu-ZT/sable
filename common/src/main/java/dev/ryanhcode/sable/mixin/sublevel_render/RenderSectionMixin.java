package dev.ryanhcode.sable.mixin.sublevel_render;

import dev.ryanhcode.sable.mixinterface.sublevel_render.vanilla.RenderSectionExtension;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;

/**
 * In MC 26.4.1, dirty tracking and distance sorting moved out of {@link SectionRenderDispatcher.RenderSection}.
 * Sub-level dirty tracking is now managed directly by {@code VanillaChunkedSubLevelRenderData}.
 */
@Mixin(SectionRenderDispatcher.RenderSection.class)
public class RenderSectionMixin implements RenderSectionExtension {

    @Override
    public void sable$addDirtyListener(final DirtyListener listener) {
    }

    @Override
    public void sable$setListening(final boolean listening) {
    }
}
