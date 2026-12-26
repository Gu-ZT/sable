package dev.ryanhcode.sable.sublevel.render.vanilla;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.IndexType;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectSet;
import it.unimi.dsi.fastutil.objects.ReferenceArrayList;
import net.minecraft.client.Camera;
import net.minecraft.client.PrioritizeChunkUpdates;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.DynamicGpuData;
import net.minecraft.client.renderer.DynamicGpuDataStorageMapped;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.chunk.CompiledSectionMesh;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.client.renderer.chunk.SectionMesh;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;
import org.joml.*;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;

/**
 * A renderer and view area for a {@link dev.ryanhcode.sable.sublevel.SubLevel} using MC 26.4.1's
 * Blaze3D / Renderpearl {@link SectionRenderDispatcher} and {@link ChunkSectionsToRender.DrawSeparate}.
 */
public class VanillaChunkedSubLevelRenderData implements SubLevelRenderData {

    private static final Matrix4f TRANSFORM = new Matrix4f();
    private static final Matrix4f MODEL_MATRIX = new Matrix4f();

    private final Vector3d origin = new Vector3d();
    /**
     * The origin (minimum) of the render section grid
     */
    private final Vector3i chunkOrigin = new Vector3i();
    /**
     * The sub-level this renderer is for
     */
    private final ClientSubLevel subLevel;
    /**
     * The size of the render section grid
     */
    private final Vector3i size = new Vector3i();
    /**
     * All render sections this renderer stores
     */
    private final ObjectList<SectionRenderDispatcher.RenderSection> allRenderSections = new ObjectArrayList<>();
    /**
     * All dirty render sections awaiting compilation
     */
    private final ObjectSet<SectionRenderDispatcher.RenderSection> dirtyRenderSections = new ObjectLinkedOpenHashSet<>();
    /**
     * Subset of dirty sections triggered by player action (for sync priority)
     */
    private final ObjectSet<SectionRenderDispatcher.RenderSection> dirtyFromPlayerSections = new ObjectOpenHashSet<>();
    /**
     * The grid of render sections
     */
    private SectionRenderDispatcher.RenderSection[] renderSections = null;
    /**
     * The section render dispatcher to build sections through
     */
    private final SectionRenderDispatcher sectionRenderDispatcher;

    public VanillaChunkedSubLevelRenderData(final ClientSubLevel subLevel, final SectionRenderDispatcher sectionRenderDispatcher) {
        this.subLevel = subLevel;
        this.sectionRenderDispatcher = sectionRenderDispatcher;
        this.resize();
    }

    private static SectionRenderDispatcher.RenderSection getSection(final SectionRenderDispatcher.RenderSection[] sections, final Vector3i size, final Vector3i origin, final int x, final int y, final int z) {
        final int relX = (x - origin.x());
        final int relY = (y - origin.y());
        final int relZ = (z - origin.z());

        if (relX < 0 || relY < 0 || relZ < 0) {
            return null;
        }

        if (relX >= size.x() || relY >= size.y() || relZ >= size.z()) {
            return null;
        }

        return sections[relX + relY * size.x() + relZ * size.x() * size.y()];
    }

    private int getIndex(final int x, final int y, final int z) {
        return (x - this.chunkOrigin.x()) + (y - this.chunkOrigin.y()) * this.size.x() + (z - this.chunkOrigin.z()) * this.size.x() * this.size.y();
    }

    private boolean inBounds(final int x, final int y, final int z) {
        final int localX = x - this.chunkOrigin.x();
        final int localY = y - this.chunkOrigin.y();
        final int localZ = z - this.chunkOrigin.z();
        return localX >= 0 && localY >= 0 && localZ >= 0 &&
                localX < this.size.x() && localY < this.size.y() && localZ < this.size.z();
    }

    public void resize() {
        final SectionRenderDispatcher.RenderSection[] oldRenderSections = this.renderSections;
        final Collection<SectionRenderDispatcher.RenderSection> oldRenderSectionsList = new ObjectArrayList<>(this.allRenderSections);

        this.renderSections = null;
        this.allRenderSections.clear();
        this.dirtyRenderSections.clear();
        this.dirtyFromPlayerSections.clear();

        final BoundingBox3ic bounds = this.subLevel.getPlot().getBoundingBox();

        if (bounds != null && !bounds.equals(BoundingBox3i.EMPTY) && bounds.volume() > 0.0) {
            final Vector3i minChunkPos = new Vector3i(bounds.minX() >> 4, bounds.minY() >> 4, bounds.minZ() >> 4);
            final Vector3i maxChunkPos = new Vector3i(bounds.maxX() >> 4, bounds.maxY() >> 4, bounds.maxZ() >> 4);

            final Vector3i oldSize = new Vector3i(this.size);
            final Vector3i oldOrigin = new Vector3i(this.chunkOrigin);

            this.size.set(maxChunkPos.x() - minChunkPos.x() + 1, maxChunkPos.y() - minChunkPos.y() + 1, maxChunkPos.z() - minChunkPos.z() + 1);
            this.chunkOrigin.set(minChunkPos);
            this.origin.set(minChunkPos.x() << 4, minChunkPos.y() << 4, minChunkPos.z() << 4);

            this.renderSections = new SectionRenderDispatcher.RenderSection[this.size.x() * this.size.y() * this.size.z()];

            for (int x = minChunkPos.x(); x <= maxChunkPos.x(); x++) {
                for (int y = minChunkPos.y(); y <= maxChunkPos.y(); y++) {
                    for (int z = minChunkPos.z(); z <= maxChunkPos.z(); z++) {
                        final SectionRenderDispatcher.RenderSection oldSection = oldRenderSections != null ? getSection(oldRenderSections, oldSize, oldOrigin, x, y, z) : null;
                        final SectionRenderDispatcher.RenderSection newSection;

                        if (oldSection != null) {
                            newSection = oldSection;
                        } else {
                            newSection = this.sectionRenderDispatcher.new RenderSection(-1, SectionPos.asLong(x, y, z));
                            this.dirtyRenderSections.add(newSection);
                        }

                        if (newSection.sectionMesh.get() == CompiledSectionMesh.UNCOMPILED) {
                            this.dirtyRenderSections.add(newSection);
                        }
                        this.renderSections[this.getIndex(x, y, z)] = newSection;
                        this.allRenderSections.add(newSection);
                    }
                }
            }

            // free old chunks
            if (oldRenderSections != null) {
                for (final SectionRenderDispatcher.RenderSection oldSection : oldRenderSectionsList) {
                    final long oldNode = oldSection.getSectionNode();
                    final int ox = SectionPos.x(oldNode);
                    final int oy = SectionPos.y(oldNode);
                    final int oz = SectionPos.z(oldNode);
                    if (ox < minChunkPos.x() || ox > maxChunkPos.x() ||
                            oy < minChunkPos.y() || oy > maxChunkPos.y() ||
                            oz < minChunkPos.z() || oz > maxChunkPos.z()) {
                        oldSection.reset();
                    }
                }
            }
        }
    }

    @Override
    public void rebuild() {
        for (final SectionRenderDispatcher.RenderSection renderSection : this.allRenderSections) {
            this.dirtyRenderSections.add(renderSection);
            this.dirtyFromPlayerSections.add(renderSection);
        }
    }

    @Override
    public void compileSections(final PrioritizeChunkUpdates chunkUpdates, final RenderRegionCache renderRegionCache, final Camera camera) {
        if (this.dirtyRenderSections.isEmpty()) {
            return;
        }

        final ProfilerFiller profiler = Profiler.get();
        final Vector3d cameraPos = JOMLConversion.atCenterOf(camera.blockPosition()).sub(8, 8, 8);
        this.subLevel.logicalPose().transformPositionInverse(cameraPos);

        for (final SectionRenderDispatcher.RenderSection renderSection : this.dirtyRenderSections) {
            final boolean isPlayerDirty = this.dirtyFromPlayerSections.remove(renderSection);
            boolean buildSync = false;
            if (chunkUpdates == PrioritizeChunkUpdates.NEARBY) {
                final BlockPos origin = renderSection.getRenderOrigin();
                buildSync = cameraPos.distanceSquared(origin.getX(), origin.getY(), origin.getZ()) < 768.0 || isPlayerDirty;
            } else if (chunkUpdates == PrioritizeChunkUpdates.PLAYER_AFFECTED) {
                buildSync = isPlayerDirty;
            }

            final RenderSectionRegion region = renderRegionCache.createRegion(this.subLevel.getLevel(), renderSection.getSectionNode());
            if (buildSync) {
                profiler.push("sublevel_build_near_sync");
                renderSection.compileSync(region, List.of());
                profiler.pop();
            } else {
                profiler.push("sublevel_schedule_async_compile");
                renderSection.compileAsync(region, List.of());
                profiler.pop();
            }
        }
        this.dirtyRenderSections.clear();
        this.dirtyFromPlayerSections.clear();
    }

    @Override
    public int getVisibleSectionCount() {
        return this.allRenderSections.size();
    }

    @Override
    public ClientSubLevel getSubLevel() {
        return this.subLevel;
    }

    @Override
    public boolean isSectionCompiled(final int x, final int y, final int z) {
        if (this.renderSections == null) {
            return false;
        }

        if (!this.inBounds(x, y, z)) {
            return true;
        }

        final int index = this.getIndex(x, y, z);
        return index >= 0 && index < this.renderSections.length && this.renderSections[index].sectionMesh.get() != CompiledSectionMesh.UNCOMPILED;
    }

    @Override
    public void setDirty(final int x, final int y, final int z, final boolean playerChanged) {
        if (this.renderSections == null) {
            return;
        }

        if (!this.inBounds(x, y, z)) {
            return;
        }

        final int index = this.getIndex(x, y, z);
        if (index >= 0 && index < this.renderSections.length) {
            final SectionRenderDispatcher.RenderSection section = this.renderSections[index];
            this.dirtyRenderSections.add(section);
            if (playerChanged) {
                this.dirtyFromPlayerSections.add(section);
            }
        }
    }

    /**
     * @return all render sections this renderer stores
     */
    public ObjectList<SectionRenderDispatcher.RenderSection> allRenderSections() {
        return this.allRenderSections;
    }

    /**
     * Prepares a native MC 26.4.1 {@link ChunkSectionsToRender.DrawSeparate} batch for this sublevel's compiled sections.
     */
    public @Nullable ChunkSectionsToRender prepareChunkRender(
            final Matrix4fc modelViewMatrix,
            final double camX,
            final double camY,
            final double camZ,
            final boolean respectTranslucentOrder,
            final int textureAtlasWidth,
            final int textureAtlasHeight,
            final DynamicGpuDataStorageMapped<DynamicGpuData.TerrainTransform> terrainUniforms,
            final DynamicGpuDataStorageMapped<DynamicGpuData.ChunkSectionInfo> chunkSectionUniforms) {
        if (this.allRenderSections.isEmpty()) {
            return null;
        }

        final int cameraBlockX = Mth.floor(camX);
        final int cameraBlockY = Mth.floor(camY);
        final int cameraBlockZ = Mth.floor(camZ);
        final double cameraOffsetX = cameraBlockX - camX;
        final double cameraOffsetY = cameraBlockY - camY;
        final double cameraOffsetZ = cameraBlockZ - camZ;

        final int originBlockX = (int) this.origin.x();
        final int originBlockY = (int) this.origin.y();
        final int originBlockZ = (int) this.origin.z();

        final EnumMap<ChunkSectionLayer, List<SubLevelDrawGroup>> drawGroups = new EnumMap<>(ChunkSectionLayer.class);
        for (final ChunkSectionLayer layer : ChunkSectionLayer.values()) {
            drawGroups.put(layer, new ReferenceArrayList<>());
        }

        final List<DynamicGpuData.ChunkSectionInfo> sectionInfos = new ArrayList<>();
        int largestIndexCount = 0;
        final Int2ObjectOpenHashMap<SubLevelDrawGroup> drawGroupCache = new Int2ObjectOpenHashMap<>();
        final int formatSizeBytes = BindGroupLayouts.TERRAIN_VERTEX_TEXEL_FORMAT.blockSize();
        final long now = Util.getMillis();
        int lastTransparentGroupHash = 0;

        this.sectionRenderDispatcher.lock();
        try {
            for (final SectionRenderDispatcher.RenderSection section : this.allRenderSections) {
                final SectionMesh sectionMesh = section.getSectionMesh();
                if (!sectionMesh.hasRenderableLayers()) {
                    continue;
                }
                final BlockPos renderOffset = section.getRenderOrigin();

                for (final ChunkSectionLayer layer : ChunkSectionLayer.values()) {
                    final SectionMesh.SectionDraw draw = sectionMesh.getSectionDraw(layer);
                    final SectionRenderDispatcher.RenderSectionBufferSlice slice = this.sectionRenderDispatcher.getRenderSectionSlice(sectionMesh, layer);
                    if (slice == null || draw == null || (draw.hasCustomIndexBuffer() && slice.indexBuffer() == null)) {
                        continue;
                    }

                    int combinedHash = 173;
                    final GpuBuffer vertexBuffer = slice.vertexBuffer();
                    combinedHash = 31 * combinedHash + vertexBuffer.hashCode();
                    int firstIndex = 0;
                    final GpuBuffer indexBuffer;
                    final IndexType indexType;
                    if (!draw.hasCustomIndexBuffer()) {
                        if (draw.indexCount() > largestIndexCount) {
                            largestIndexCount = draw.indexCount();
                        }
                        indexBuffer = null;
                        indexType = null;
                    } else {
                        indexBuffer = slice.indexBuffer();
                        indexType = draw.indexType();
                        combinedHash = 31 * combinedHash + indexBuffer.hashCode();
                        combinedHash = 31 * combinedHash + indexType.hashCode();
                        firstIndex = (int) (slice.indexBufferOffset() / indexType.bytes);
                    }

                    final long faceCount = Long.divideUnsigned(draw.indexCount(), 6L);
                    final long bakedFaceStartOffset = slice.vertexBufferOffset() + faceCount * layer.vertexBufferFaceSize();
                    final int vertexStartIndex = (int) Long.divideUnsigned(slice.vertexBufferOffset(), formatSizeBytes);
                    final int bakedFaceStartIndex = (int) Long.divideUnsigned(bakedFaceStartOffset, formatSizeBytes);
                    final int sectionInfoDataIndex = sectionInfos.size();

                    // Terrain shader computes: pos = vertexPos + (ChunkPosition - CameraBlockPos) + CameraOffset
                    // Setting ChunkPosition = (renderOffset - originBlock) + cameraBlock gives small local coords:
                    // pos = vertexPos + (renderOffset - originBlock) + CameraOffset
                    sectionInfos.add(new DynamicGpuData.ChunkSectionInfo(
                            renderOffset.getX() - originBlockX + cameraBlockX,
                            renderOffset.getY() - originBlockY + cameraBlockY,
                            renderOffset.getZ() - originBlockZ + cameraBlockZ,
                            section.getVisibility(now, 0L),
                            vertexStartIndex,
                            bakedFaceStartIndex
                    ));

                    SubLevelDrawGroup drawGroup;
                    if (layer.translucent() && respectTranslucentOrder) {
                        if (combinedHash == lastTransparentGroupHash && !drawGroups.get(layer).isEmpty()) {
                            drawGroup = drawGroups.get(layer).getLast();
                        } else {
                            drawGroup = new SubLevelDrawGroup(vertexBuffer.slice(), indexBuffer != null ? indexBuffer.slice() : null, indexType);
                            drawGroups.get(layer).add(drawGroup);
                        }
                        lastTransparentGroupHash = combinedHash;
                    } else {
                        final int cacheKey = combinedHash * 31 + layer.ordinal();
                        drawGroup = drawGroupCache.get(cacheKey);
                        if (drawGroup == null) {
                            drawGroup = new SubLevelDrawGroup(vertexBuffer.slice(), indexBuffer != null ? indexBuffer.slice() : null, indexType);
                            drawGroupCache.put(cacheKey, drawGroup);
                            drawGroups.get(layer).add(drawGroup);
                        }
                    }

                    drawGroup.draws.add(new DynamicGpuData.IndexedDraw(draw.indexCount(), 1, firstIndex, 0, sectionInfoDataIndex));
                }
            }
        } finally {
            this.sectionRenderDispatcher.unlock();
        }

        if (sectionInfos.isEmpty()) {
            return null;
        }

        final EnumMap<ChunkSectionLayer, List<ChunkSectionsToRender.DrawSeparateDrawGroup>> destDrawGroups =
                new EnumMap<>(Util.makeEnumMap(ChunkSectionLayer.class, layer -> new ReferenceArrayList<>()));

        for (final ChunkSectionLayer layer : ChunkSectionLayer.values()) {
            List<SubLevelDrawGroup> sortedDrawGroups = drawGroups.get(layer);
            if (layer.translucent() && respectTranslucentOrder) {
                sortedDrawGroups = sortedDrawGroups.reversed();
            }

            for (final SubLevelDrawGroup drawGroup : sortedDrawGroups) {
                List<DynamicGpuData.IndexedDraw> sortedDraws = drawGroup.draws;
                if (layer.translucent() && respectTranslucentOrder) {
                    sortedDraws = sortedDraws.reversed();
                }

                final List<RenderPass.Draw<GpuBufferSlice[]>> destDraws = new ArrayList<>(sortedDraws.size());
                for (final DynamicGpuData.IndexedDraw draw : sortedDraws) {
                    final int sectionInfoDataIndex = draw.baseInstance();
                    destDraws.add(new RenderPass.Draw<>(
                            draw.firstIndex(),
                            draw.indexCount(),
                            draw.baseVertex(),
                            (sectionUbos, uploader) -> uploader.setUniform("ChunkSection", sectionUbos[sectionInfoDataIndex])
                    ));
                }

                destDrawGroups.get(layer).add(new ChunkSectionsToRender.DrawSeparateDrawGroup(
                        drawGroup.vertexBuffer,
                        drawGroup.indexBuffer,
                        drawGroup.indexType,
                        destDraws
                ));
            }
        }

        // Compute sub-level modelView matrix matching terrain.vsh's pos = vertexPos + (renderOffset - originBlock) + cameraOffset
        final Pose3dc renderPose = this.subLevel.renderPose();
        final Vector3dc renderPos = renderPose.position();
        final Quaterniondc renderRot = renderPose.orientation();
        final Vector3dc renderScale = renderPose.scale();
        final Vector3dc rotPoint = renderPose.rotationPoint();

        TRANSFORM.identity()
                .translate((float) (renderPos.x() - camX), (float) (renderPos.y() - camY), (float) (renderPos.z() - camZ))
                .rotate(new Quaternionf(renderRot))
                .scale((float) renderScale.x(), (float) renderScale.y(), (float) renderScale.z())
                .translate(
                        (float) (originBlockX - rotPoint.x() - cameraOffsetX),
                        (float) (originBlockY - rotPoint.y() - cameraOffsetY),
                        (float) (originBlockZ - rotPoint.z() - cameraOffsetZ)
                );

        modelViewMatrix.mul(TRANSFORM, MODEL_MATRIX);

        final GpuBufferSlice terrainTransformUbo = terrainUniforms.writeData(new DynamicGpuData.TerrainTransform(new Matrix4f(MODEL_MATRIX), textureAtlasWidth, textureAtlasHeight));
        final GpuBufferSlice[] chunkSectionInfos = chunkSectionUniforms.writeData(sectionInfos.toArray(new DynamicGpuData.ChunkSectionInfo[0]));
        final RenderSystem.AutoStorageIndexBuffer autoIndices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        if (largestIndexCount != 0) {
            autoIndices.requestIndexCount(largestIndexCount);
        }

        return new ChunkSectionsToRender.DrawSeparate(terrainTransformUbo, destDrawGroups, largestIndexCount, chunkSectionInfos);
    }

    @Override
    public void close() {
        for (final SectionRenderDispatcher.RenderSection section : this.allRenderSections) {
            section.reset();
        }
        this.allRenderSections.clear();
        this.dirtyRenderSections.clear();
        this.dirtyFromPlayerSections.clear();
        this.renderSections = null;
    }

    public SectionRenderDispatcher.RenderSection getRenderSection(final SectionPos sectionPos) {
        if (this.renderSections == null) {
            return null;
        }

        final int index = this.getIndex(sectionPos.getX(), sectionPos.getY(), sectionPos.getZ());

        if (index < 0 || index >= this.renderSections.length) {
            return null;
        }

        return this.renderSections[index];
    }

    private static final class SubLevelDrawGroup {
        final GpuBufferSlice vertexBuffer;
        final @Nullable GpuBufferSlice indexBuffer;
        final @Nullable IndexType indexType;
        final List<DynamicGpuData.IndexedDraw> draws = new ArrayList<>();

        SubLevelDrawGroup(final GpuBufferSlice vertexBuffer, final @Nullable GpuBufferSlice indexBuffer, final @Nullable IndexType indexType) {
            this.vertexBuffer = vertexBuffer;
            this.indexBuffer = indexBuffer;
            this.indexType = indexType;
        }
    }
}
