package dev.ryanhcode.sable.sublevel.render.vanilla;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.platform.SableSubLevelRenderPlatform;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.PrioritizeChunkUpdates;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.joml.*;

import java.util.Objects;

/**
 * A renderer and view area for a single-block {@link dev.ryanhcode.sable.sublevel.SubLevel}.
 */
public class VanillaSingleSubLevelRenderData implements SubLevelRenderData {

    private static final Vector3d CENTER_OF_ROT = new Vector3d();

    /**
     * The sub-level this renderer is for
     */
    private final ClientSubLevel subLevel;

    /**
     * The cached block state for single block rendering
     */
    private BlockState singleBlockState = null;

    /**
     * The cached block position for single block rendering
     */
    private BlockPos singleBlockPos = null;

    /**
     * The cached block entity for single block rendering
     */
    private BlockEntity singleBlockEntity = null;
    private boolean singleBlockEntityGlobal = false;

    /**
     * Creates a new renderer for the given sub-level
     *
     * @param subLevel the sub-level to render
     */
    public VanillaSingleSubLevelRenderData(final ClientSubLevel subLevel) {
        this.subLevel = subLevel;
        this.rebuild();
    }

    private <E extends BlockEntity> void handleBlockEntity(@Nullable final E blockEntity) {
        if (Objects.equals(this.singleBlockEntity, blockEntity)) {
            return;
        }

        if (blockEntity == null) {
            this.removeBlockEntity();
            return;
        }

        final BlockEntityRenderer<E, ?> blockEntityRenderer = Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(blockEntity);
        if (blockEntityRenderer == null) {
            this.removeBlockEntity();
            return;
        }

        this.singleBlockEntity = blockEntity;
        this.singleBlockEntityGlobal = blockEntityRenderer.shouldRenderOffScreen();
    }

    private void removeBlockEntity() {
        if (this.singleBlockEntity != null && this.singleBlockEntityGlobal) {
            this.subLevel.getLevel().getGloballyRenderedBlockEntities().remove(this.singleBlockEntity);
        }
        this.singleBlockEntity = null;
        this.singleBlockEntityGlobal = false;
    }

    public void submitSingleBlock(final PoseStack poseStack, final SubmitNodeCollector submitNodeCollector, final double camX, final double camY, final double camZ) {
        if (this.singleBlockState == null || this.singleBlockState.isAir()) {
            this.rebuild();
        }

        if (this.singleBlockState == null || this.singleBlockState.getRenderShape() != RenderShape.MODEL) {
            return;
        }

        final ClientLevel level = this.subLevel.getLevel();
        final Pose3dc renderPose = this.subLevel.renderPose();
        final Vector3dc renderPos = renderPose.position();
        final Quaterniondc renderRot = renderPose.orientation();
        final Vector3dc renderScale = renderPose.scale();

        final MovingBlockRenderState renderState = new MovingBlockRenderState();
        renderState.randomSeedPos = this.singleBlockPos;
        renderState.blockPos = this.singleBlockPos;
        renderState.blockState = this.singleBlockState;
        renderState.biome = level.getBiome(BlockPos.containing(renderPos.x(), renderPos.y(), renderPos.z()));
        renderState.cardinalLighting = level.cardinalLighting();
        renderState.lightEngine = level.getLightEngine();
        renderState.modelData = level.getModelData(this.singleBlockPos);

        final Vector3d renderCOR = renderRot.transform(CENTER_OF_ROT.set(renderPose.rotationPoint()).sub(this.singleBlockPos.getX(), this.singleBlockPos.getY(), this.singleBlockPos.getZ()));
        renderCOR.negate().add(renderPos.x(), renderPos.y(), renderPos.z());

        poseStack.pushPose();
        poseStack.translate(renderCOR.x() - camX, renderCOR.y() - camY, renderCOR.z() - camZ);
        poseStack.rotate(new Quaternionf(renderRot));
        poseStack.scale((float) renderScale.x(), (float) renderScale.y(), (float) renderScale.z());
        submitNodeCollector.submitMovingBlock(poseStack, renderState, 0);
        poseStack.popPose();
    }

    public @Nullable BlockEntity getRenderBlockEntity() {
        if (this.singleBlockState == null || this.singleBlockState.isAir()) {
            this.rebuild();
        }
        return this.singleBlockEntity;
    }

    @Override
    public void rebuild() {
        final BoundingBox3ic bounds = this.subLevel.getPlot().getBoundingBox();
        final BlockPos pos = new BlockPos(bounds.minX(), bounds.minY(), bounds.minZ());

        final BlockState blockState = this.subLevel.getLevel().getBlockState(pos);

        this.singleBlockState = blockState;
        this.singleBlockPos = pos;

        this.handleBlockEntity(blockState.hasBlockEntity() ? this.subLevel.getLevel().getBlockEntity(pos) : null);

        if (this.singleBlockEntity != null) {
            SableSubLevelRenderPlatform.INSTANCE.tryAddFlywheelVisual(this.singleBlockEntity);
        }
    }

    @Override
    public void compileSections(final PrioritizeChunkUpdates chunkUpdates, final RenderRegionCache renderRegionCache, final Camera camera) {
    }

    @Override
    public int getVisibleSectionCount() {
        return 1;
    }

    @Override
    public ClientSubLevel getSubLevel() {
        return this.subLevel;
    }

    @Override
    public void setDirty(final int x, final int y, final int z, final boolean playerChanged) {
        this.rebuild();
    }

    @Override
    public boolean isSectionCompiled(final int x, final int y, final int z) {
        return true;
    }

    @Override
    public void close() {
        this.removeBlockEntity();
    }
}
