package dev.ryanhcode.sable.render.region;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3i;

import java.util.Collection;

@ApiStatus.Internal
public abstract class SimpleCulledRenderRegion {
    private Collection<BlockPos> unbuiltData;
    private boolean built = false;
    private @Nullable GpuBuffer buffer;
    private int indexCount;
    private Vec3 origin;

    public SimpleCulledRenderRegion(final Collection<BlockPos> blocks) {
        this.unbuiltData = blocks;
    }

    public void render(final Matrix4f modelView, final Matrix4f projectionMatrix) {
        // Phase 3: Render via Blaze3D RenderPass when WaterOcclusionRenderer is wired up for 26.4.1
    }

    public void build() {
        final BlockPos firstBlock = this.unbuiltData.stream().findFirst().orElseThrow();
        final Vector3i minBlock = new Vector3i(firstBlock.getX(), firstBlock.getY(), firstBlock.getZ());
        final Vector3i maxBlock = new Vector3i(firstBlock.getX(), firstBlock.getY(), firstBlock.getZ());
        final Vector3i currentBlock = new Vector3i();

        for (final BlockPos block : this.unbuiltData) {
            currentBlock.set(block.getX(), block.getY(), block.getZ());
            minBlock.min(currentBlock);
            maxBlock.max(currentBlock);
        }

        int gridSize = maxBlock.x() - minBlock.x() + 1;
        gridSize = Math.max(gridSize, maxBlock.y() - minBlock.y() + 1);
        gridSize = Math.max(gridSize, maxBlock.z() - minBlock.z() + 1);

        final BlockPos originBlock = new BlockPos(minBlock.x(), minBlock.y(), minBlock.z());
        this.origin = Vec3.atLowerCornerOf(originBlock);

        final SimpleCulledRenderRegionBuilder builder = this.createMeshBuilder(gridSize);

        for (final BlockPos blockPos : this.unbuiltData) {
            builder.add(blockPos.getX() - originBlock.getX(), blockPos.getY() - originBlock.getY(), blockPos.getZ() - originBlock.getZ());
        }

        builder.buildNoGreedy();

        try (ByteBufferBuilder byteBufferBuilder = new ByteBufferBuilder(4096)) {
            final BufferBuilder bufferBuilder = new BufferBuilder(byteBufferBuilder, PrimitiveTopology.QUADS, this.getVertexFormat());
            builder.render(new Matrix4f(), bufferBuilder);
            final MeshData meshData = bufferBuilder.build();
            if (meshData != null) {
                try (meshData) {
                    this.indexCount = meshData.drawState().indexCount();
                    this.buffer = RenderSystem.getDevice().createBuffer(() -> "Sable SimpleCulledRenderRegion", GpuBuffer.USAGE_VERTEX, meshData.vertexBuffer());
                }
            }
        }

        this.unbuiltData = null;
        this.built = true;
    }

    public Vec3 getOrigin() {
        return this.origin;
    }

    public int getIndexCount() {
        return this.indexCount;
    }

    public abstract SimpleCulledRenderRegionBuilder createMeshBuilder(int gridSize);

    public abstract VertexFormat getVertexFormat();

    public void free() {
        if (this.built && this.buffer != null) {
            this.buffer.close();
            this.buffer = null;
        }
    }
}
