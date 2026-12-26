package dev.ryanhcode.sable.mixin.loaded_chunk_debug;

import dev.ryanhcode.sable.SableClientConfig;
import dev.ryanhcode.sable.mixinterface.loaded_chunk_debug.DebugChunkProviderAttachments;
import dev.ryanhcode.sable.mixinterface.loaded_chunk_debug.DebugLevelChunkExtension;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.ChunkBorderRenderer;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.ARGB;
import net.minecraft.util.debug.DebugValueAccess;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkBorderRenderer.class)
public class ChunkBorderRendererMixin {

    @Inject(at = @At("HEAD"), method = "emitGizmos", cancellable = true)
    public void sable$emitLoadedChunkGizmos(final double camX, final double camY, final double camZ, final DebugValueAccess debugValues, final Frustum frustum, final float partialTicks, final CallbackInfo ci) {
        if (SableClientConfig.INSTANCE.rendering.debugDrawLoadedChunks) {
            ci.cancel();
            final Minecraft minecraft = Minecraft.getInstance();
            final ClientLevel level = minecraft.level;
            if (level == null) {
                return;
            }
            final long time = System.currentTimeMillis();
            final double minY = level.getMinY();
            final double maxY = level.getMaxY() + 1;
            final DebugChunkProviderAttachments attachments = (DebugChunkProviderAttachments) level.getChunkSource();
            for (final LevelChunk chunk : attachments.sable$loadedChunks()) {
                final ChunkPos pos = chunk.getPos();
                final float diff = Math.clamp(time - ((DebugLevelChunkExtension) chunk).sable$getLastUpdate(), 0L, 1000L) / 1000.0F;
                final int color = ARGB.colorFromFloat(1.0F, 1.0F - diff, diff, 0.0F);
                final double x = pos.getMinBlockX();
                final double z = pos.getMinBlockZ();
                Gizmos.line(new Vec3(x, minY, z), new Vec3(x + 16, minY, z), color, 1.0F);
                Gizmos.line(new Vec3(x + 16, minY, z), new Vec3(x + 16, minY, z + 16), color, 1.0F);
                Gizmos.line(new Vec3(x + 16, minY, z + 16), new Vec3(x, minY, z + 16), color, 1.0F);
                Gizmos.line(new Vec3(x, minY, z + 16), new Vec3(x, minY, z), color, 1.0F);

                Gizmos.line(new Vec3(x, maxY, z), new Vec3(x + 16, maxY, z), color, 1.0F);
                Gizmos.line(new Vec3(x + 16, maxY, z), new Vec3(x + 16, maxY, z + 16), color, 1.0F);
                Gizmos.line(new Vec3(x + 16, maxY, z + 16), new Vec3(x, maxY, z + 16), color, 1.0F);
                Gizmos.line(new Vec3(x, maxY, z + 16), new Vec3(x, maxY, z), color, 1.0F);
            }
        }
    }
}
