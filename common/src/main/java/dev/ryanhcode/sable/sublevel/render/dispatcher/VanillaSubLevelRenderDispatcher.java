package dev.ryanhcode.sable.sublevel.render.dispatcher;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.index.SableTags;
import dev.ryanhcode.sable.mixinterface.BlockEntityRenderDispatcherExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import dev.ryanhcode.sable.sublevel.render.vanilla.VanillaChunkedSubLevelRenderData;
import dev.ryanhcode.sable.sublevel.render.vanilla.VanillaSingleSubLevelRenderData;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.PrioritizeChunkUpdates;
import net.minecraft.client.renderer.DynamicGpuData;
import net.minecraft.client.renderer.DynamicGpuDataStorageMapped;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3d;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.SortedSet;
import java.util.function.Consumer;

public class VanillaSubLevelRenderDispatcher implements SubLevelRenderDispatcher {

    private final List<ChunkSectionsToRender> preparedChunkRenders = new ArrayList<>();
    private @Nullable DynamicGpuDataStorageMapped<DynamicGpuData.TerrainTransform> subLevelTerrainUniforms;
    private @Nullable DynamicGpuDataStorageMapped<DynamicGpuData.ChunkSectionInfo> subLevelChunkSectionUniforms;

    public VanillaSubLevelRenderDispatcher() {
    }

    private DynamicGpuDataStorageMapped<DynamicGpuData.TerrainTransform> getOrCreateTerrainUniforms() {
        if (this.subLevelTerrainUniforms == null) {
            this.subLevelTerrainUniforms = new DynamicGpuDataStorageMapped<>(
                    "Sable SubLevel Terrain UBO",
                    DynamicGpuData.TERRAIN_TRANSFORM_UBO_SIZE,
                    GpuBuffer.USAGE_UNIFORM,
                    16
            );
        }
        return this.subLevelTerrainUniforms;
    }

    private DynamicGpuDataStorageMapped<DynamicGpuData.ChunkSectionInfo> getOrCreateChunkSectionUniforms() {
        if (this.subLevelChunkSectionUniforms == null) {
            this.subLevelChunkSectionUniforms = new DynamicGpuDataStorageMapped<>(
                    "Sable SubLevel Chunk Sections UBO",
                    DynamicGpuData.CHUNK_SECTION_UBO_SIZE,
                    GpuBuffer.USAGE_UNIFORM,
                    64
            );
        }
        return this.subLevelChunkSectionUniforms;
    }

    /**
     * Checks if this sub-level is a single block, and therefore can use simpler batched rendering
     */
    public static boolean isSingleBlock(final ClientSubLevel subLevel) {
        final BoundingBox3ic bounds = subLevel.getPlot().getBoundingBox();
        final boolean isSingle = bounds != null && bounds.minX() == bounds.maxX() && bounds.minY() == bounds.maxY() && bounds.minZ() == bounds.maxZ();
        if (!isSingle) {
            return false;
        }

        final BlockState blockState = subLevel.getLevel().getBlockState(new BlockPos(bounds.minX(), bounds.minY(), bounds.minZ()));
        return !blockState.is(SableTags.ALWAYS_CHUNK_RENDERING);
    }

    @Override
    public void onResourceManagerReload(@NotNull final ResourceManager resourceManager) {
    }

    @Override
    public SubLevelRenderData resize(final ClientSubLevel subLevel, final SubLevelRenderData renderData) {
        if (renderData instanceof VanillaSingleSubLevelRenderData ^ isSingleBlock(subLevel)) {
            renderData.close();

            final SubLevelRenderData data = this.createRenderData(subLevel);
            if (data instanceof VanillaChunkedSubLevelRenderData) {
                data.compileSections(PrioritizeChunkUpdates.NEARBY, new RenderRegionCache(), Minecraft.getInstance().gameRenderer.mainCamera());
            }

            return data;
        }

        if (renderData instanceof final VanillaChunkedSubLevelRenderData chunkedRenderData) {
            chunkedRenderData.resize();
            chunkedRenderData.compileSections(PrioritizeChunkUpdates.NEARBY, new RenderRegionCache(), Minecraft.getInstance().gameRenderer.mainCamera());
        }
        return renderData;
    }

    @Override
    public SubLevelRenderData createRenderData(final ClientSubLevel subLevel) {
        if (isSingleBlock(subLevel)) {
            return new VanillaSingleSubLevelRenderData(subLevel);
        }

        final SectionRenderDispatcher sectionRenderDispatcher = Minecraft.getInstance().levelRenderer.sectionRenderDispatcher();
        return new VanillaChunkedSubLevelRenderData(subLevel, sectionRenderDispatcher);
    }

    @Override
    public void updateCulling(final Iterable<ClientSubLevel> sublevels, final double cameraX, final double cameraY, final double cameraZ, final Frustum cullFrustum, final boolean isSpectator) {
        // TODO
    }

    @Override
    public void prepareChunkRenders(
            final Iterable<ClientSubLevel> sublevels,
            final Matrix4fc modelView,
            final double cameraX,
            final double cameraY,
            final double cameraZ,
            final boolean respectTranslucentOrder,
            final int textureAtlasWidth,
            final int textureAtlasHeight) {
        this.preparedChunkRenders.clear();
        if (this.subLevelTerrainUniforms != null) {
            this.subLevelTerrainUniforms.endFrame();
        }
        if (this.subLevelChunkSectionUniforms != null) {
            this.subLevelChunkSectionUniforms.endFrame();
        }

        final ProfilerFiller profiler = Profiler.get();
        profiler.push("sublevel_prepare_chunks");
        for (final ClientSubLevel sublevel : sublevels) {
            final SubLevelRenderData data = sublevel.getRenderData();
            if (!(data instanceof final VanillaChunkedSubLevelRenderData chunkedRenderData)) {
                continue;
            }

            final ChunkSectionsToRender batch = chunkedRenderData.prepareChunkRender(
                    modelView,
                    cameraX,
                    cameraY,
                    cameraZ,
                    respectTranslucentOrder,
                    textureAtlasWidth,
                    textureAtlasHeight,
                    this.getOrCreateTerrainUniforms(),
                    this.getOrCreateChunkSectionUniforms()
            );
            if (batch != null) {
                this.preparedChunkRenders.add(batch);
            }
        }
        profiler.pop();
    }

    @Override
    public void renderLayerGroup(
            final ChunkSectionLayerGroup group,
            final RenderPass renderPass,
            final GpuSampler sampler,
            final GpuTextureView atlas,
            final ChunkSectionsToRender.@Nullable ImprovedFogTextures improvedFogTextures,
            final boolean wireframe,
            final boolean hasWaterMask) {
        if (this.preparedChunkRenders.isEmpty()) {
            return;
        }

        final ProfilerFiller profiler = Profiler.get();
        profiler.push("sublevel_render_group");
        for (final ChunkSectionsToRender batch : this.preparedChunkRenders) {
            batch.renderGroup(group, renderPass, sampler, atlas, improvedFogTextures, wireframe, hasWaterMask);
        }
        profiler.pop();
    }

    @Override
    public void renderLayers(
            final ChunkSectionLayer[] layers,
            final GpuSampler sampler,
            final RenderPass renderPass,
            final GpuTextureView atlas,
            final GpuTextureView lightmap,
            final ChunkSectionsToRender.@Nullable ImprovedFogTextures improvedFogTextures,
            final boolean wireframe,
            final @Nullable OitStage oitStage,
            final boolean hasWaterMask) {
        if (this.preparedChunkRenders.isEmpty()) {
            return;
        }

        final ProfilerFiller profiler = Profiler.get();
        profiler.push("sublevel_render_layers");
        for (final ChunkSectionsToRender batch : this.preparedChunkRenders) {
            batch.renderLayers(layers, sampler, renderPass, atlas, lightmap, improvedFogTextures, wireframe, oitStage, hasWaterMask);
        }
        profiler.pop();
    }

    @Override
    public void submitSingleBlocks(
            final Iterable<ClientSubLevel> sublevels,
            final PoseStack poseStack,
            final SubmitNodeCollector submitNodeCollector,
            final double cameraX,
            final double cameraY,
            final double cameraZ) {
        final ProfilerFiller profiler = Profiler.get();
        profiler.push("sublevel_submit_single");
        for (final ClientSubLevel sublevel : sublevels) {
            final SubLevelRenderData data = sublevel.getRenderData();
            if (data instanceof final VanillaSingleSubLevelRenderData singleRenderData) {
                singleRenderData.submitSingleBlock(poseStack, submitNodeCollector, cameraX, cameraY, cameraZ);
            }
        }
        profiler.pop();
    }

    @Override
    public void extractBlockEntities(
            final Iterable<ClientSubLevel> sublevels,
            final BlockEntityRenderDispatcher blockEntityRenderDispatcher,
            final Long2ObjectMap<SortedSet<BlockDestructionProgress>> destructionProgress,
            final double cameraX,
            final double cameraY,
            final double cameraZ,
            final float partialTick,
            final LevelRenderState levelRenderState) {
        final Vector3f cameraPosition = new Vector3f();
        final Vector3d chunkOffset = new Vector3d();
        final Matrix4f transformation = new Matrix4f();
        final Matrix4f transformationInverse = new Matrix4f();
        final BlockEntityRenderDispatcherExtension dispatcherExt = (BlockEntityRenderDispatcherExtension) blockEntityRenderDispatcher;
        final PoseStack poseStack = new PoseStack();

        for (final ClientSubLevel sublevel : sublevels) {
            final SubLevelRenderData data = sublevel.getRenderData();

            sublevel.renderPose().rotationPoint().negate(chunkOffset.zero());
            data.getTransformation(cameraX, cameraY, cameraZ, transformation);

            transformation.invert(transformationInverse).transformPosition(cameraPosition.zero());
            dispatcherExt.sable$setCameraPosition(new Vec3(cameraPosition.x - chunkOffset.x(), cameraPosition.y - chunkOffset.y(), cameraPosition.z - chunkOffset.z()));

            if (data instanceof final VanillaChunkedSubLevelRenderData chunkedRenderData) {
                for (final SectionRenderDispatcher.RenderSection renderSection : chunkedRenderData.allRenderSections()) {
                    final List<BlockEntity> blockEntities = renderSection.getSectionMesh().getRenderableBlockEntities();
                    for (final BlockEntity blockEntity : blockEntities) {
                        extractSingleBE(blockEntity, blockEntityRenderDispatcher, destructionProgress, poseStack, transformation, -chunkOffset.x(), -chunkOffset.y(), -chunkOffset.z(), partialTick, levelRenderState);
                    }
                }
            } else if (data instanceof final VanillaSingleSubLevelRenderData singleRenderData) {
                final BlockEntity renderBlockEntity = singleRenderData.getRenderBlockEntity();
                if (renderBlockEntity != null) {
                    extractSingleBE(renderBlockEntity, blockEntityRenderDispatcher, destructionProgress, poseStack, transformation, -chunkOffset.x(), -chunkOffset.y(), -chunkOffset.z(), partialTick, levelRenderState);
                }
            }
        }

        dispatcherExt.sable$setCameraPosition(null);
    }

    private static void extractSingleBE(
            final BlockEntity blockEntity,
            final BlockEntityRenderDispatcher dispatcher,
            final Long2ObjectMap<SortedSet<BlockDestructionProgress>> destructionProgress,
            final PoseStack poseStack,
            final Matrix4f subLevelTransform,
            final double rotPointX,
            final double rotPointY,
            final double rotPointZ,
            final float partialTick,
            final LevelRenderState levelRenderState) {
        final BlockPos blockPos = blockEntity.getBlockPos();
        final SortedSet<BlockDestructionProgress> progresses = destructionProgress.get(blockPos.asLong());
        final ModelFeatureRenderer.CrumblingOverlay breakProgress;
        if (progresses != null && !progresses.isEmpty()) {
            poseStack.pushPose();
            poseStack.mulPose(subLevelTransform);
            poseStack.translate(blockPos.getX() - rotPointX, blockPos.getY() - rotPointY, blockPos.getZ() - rotPointZ);
            breakProgress = new ModelFeatureRenderer.CrumblingOverlay(progresses.last().getProgress(), poseStack.last());
            poseStack.popPose();
        } else {
            breakProgress = null;
        }

        final BlockEntityRenderState state = dispatcher.tryExtractRenderState(blockEntity, partialTick, breakProgress, false, null);
        if (state != null) {
            levelRenderState.blockEntityRenderStates.add(state);
        }
    }

    @Override
    public void addDebugInfo(final Consumer<String> consumer) {
    }

    @Override
    public void free() {
        this.preparedChunkRenders.clear();
        if (this.subLevelTerrainUniforms != null) {
            this.subLevelTerrainUniforms.close();
            this.subLevelTerrainUniforms = null;
        }
        if (this.subLevelChunkSectionUniforms != null) {
            this.subLevelChunkSectionUniforms.close();
            this.subLevelChunkSectionUniforms = null;
        }
    }
}
