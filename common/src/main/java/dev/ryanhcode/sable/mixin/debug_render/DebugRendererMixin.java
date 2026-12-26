package dev.ryanhcode.sable.mixin.debug_render;

import net.minecraft.client.renderer.debug.DebugRenderer;
import org.spongepowered.asm.mixin.Mixin;

/**
 * In MC 26.4.1, {@code DebugRenderer#renderFilledBox} was removed in favor of {@code Gizmos.cuboid(...)}.
 */
@Mixin(DebugRenderer.class)
public class DebugRendererMixin {
}
