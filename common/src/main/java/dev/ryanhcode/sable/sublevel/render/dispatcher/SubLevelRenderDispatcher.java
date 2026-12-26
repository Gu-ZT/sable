package dev.ryanhcode.sable.sublevel.render.dispatcher;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderer;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4fc;
import org.lwjgl.system.NativeResource;

import java.util.Collection;
import java.util.SortedSet;
import java.util.function.Consumer;

/**
 * Renders sub-levels into the world.
 */
@ApiStatus.Internal
public interface SubLevelRenderDispatcher extends NativeResource, ResourceManagerReloadListener {

    /**
     * @return The current sub-level renderer instance
     */
    static SubLevelRenderDispatcher get() {
        return SubLevelRenderer.getDispatcher();
    }

    /**
     * Resizes the specified render data.
     */
    SubLevelRenderData resize(final ClientSubLevel subLevel, final SubLevelRenderData renderData);

    /**
     * Creates a new render data instance for the specified sub-level.
     */
    SubLevelRenderData createRenderData(final ClientSubLevel subLevel);

    /**
     * Rebuilds the specified sub-levels when F3+A is pressed.
     */
    default void rebuild(final Iterable<ClientSubLevel> sublevels) {
        for (final ClientSubLevel sublevel : sublevels) {
            sublevel.getRenderData().rebuild();
        }
    }

    /**
     * Updates the current culling state for all sub-levels.
     */
    void updateCulling(final Iterable<ClientSubLevel> sublevels, final double cameraX, final double cameraY, final double cameraZ, final Frustum cullFrustum, boolean isSpectator);

    /**
     * Prepares native MC 26.4.1 chunk draw batches for all chunked sub-levels for the current frame.
     */
    void prepareChunkRenders(
            final Iterable<ClientSubLevel> sublevels,
            final Matrix4fc modelView,
            final double cameraX,
            final double cameraY,
            final double cameraZ,
            final boolean respectTranslucentOrder,
            final int textureAtlasWidth,
            final int textureAtlasHeight);

    /**
     * Renders prepared sub-level chunk draw batches for a {@link ChunkSectionLayerGroup}.
     */
    void renderLayerGroup(
            final ChunkSectionLayerGroup group,
            final RenderPass renderPass,
            final GpuSampler sampler,
            final GpuTextureView atlas,
            final ChunkSectionsToRender.@Nullable ImprovedFogTextures improvedFogTextures,
            final boolean wireframe,
            final boolean hasWaterMask);

    /**
     * Renders prepared sub-level chunk draw batches for explicit {@link ChunkSectionLayer}s (e.g. OIT passes).
     */
    void renderLayers(
            final ChunkSectionLayer[] layers,
            final GpuSampler sampler,
            final RenderPass renderPass,
            final GpuTextureView atlas,
            final GpuTextureView lightmap,
            final ChunkSectionsToRender.@Nullable ImprovedFogTextures improvedFogTextures,
            final boolean wireframe,
            final @Nullable OitStage oitStage,
            final boolean hasWaterMask);

    /**
     * Submits single-block sub-levels via MC 26.4.1's {@link SubmitNodeCollector#submitMovingBlock}.
     */
    void submitSingleBlocks(
            final Iterable<ClientSubLevel> sublevels,
            final PoseStack poseStack,
            final SubmitNodeCollector submitNodeCollector,
            final double cameraX,
            final double cameraY,
            final double cameraZ);

    /**
     * Extracts render states for all block entities on sub-levels during {@code LevelExtractor#extractVisibleBlockEntities}.
     */
    void extractBlockEntities(
            final Iterable<ClientSubLevel> sublevels,
            final BlockEntityRenderDispatcher blockEntityRenderDispatcher,
            final Long2ObjectMap<SortedSet<BlockDestructionProgress>> destructionProgress,
            final double cameraX,
            final double cameraY,
            final double cameraZ,
            final float partialTick,
            final LevelRenderState levelRenderState);

    void addDebugInfo(final Consumer<String> consumer);

    default void preRenderChunks(final Camera camera) {
    }

    @Deprecated
    interface BlockEntityRenderer {

        default void renderBlockEntities(final Collection<BlockEntity> blockEntities, final PoseStack poseStack, final float partialTick, final double cameraX, final double cameraY, final double cameraZ) {
            for (final BlockEntity blockEntity : blockEntities) {
                this.renderSingleBE(blockEntity, poseStack, partialTick, cameraX, cameraY, cameraZ);
            }
        }

        void renderSingleBE(final BlockEntity blockEntity, final PoseStack poseStack, final float partialTick, final double cameraX, final double cameraY, final double cameraZ);

        BlockEntityRenderDispatcher getBlockEntityRenderDispatcher();
    }
}
