package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.schematics;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.simibubi.create.content.schematics.client.SchematicRenderer;
import dev.ryanhcode.sable.neoforge.mixinterface.compatibility.create.schematics.SchematicLevelExtension;
import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.createmod.catnip.render.ShadedBlockSbbBuilder;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockModelLighter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(SchematicRenderer.class)
public class SchematicRendererMixin {

    @Final
    @Shadow
    private static BlockModelLighter LIGHTER;

    @Final
    @Shadow
    private BlockPos anchor;

    @Inject(method = "drawLayer", at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/render/ShadedBlockSbbBuilder;end()Lnet/createmod/catnip/render/SuperByteBuffer;", shift = At.Shift.BEFORE), require = 0)
    private void sable$drawLayer(final ChunkSectionLayer layer,
                                 final CallbackInfoReturnable<SuperByteBuffer> cir,
                                 @Local final RandomSource random,
                                 @Local final SchematicLevel mainRenderWorld,
                                 @Local final PoseStack poseStack,
                                 @Local final BlockPos.MutableBlockPos mutableBlockPos,
                                 @Local final List<BlockStateModelPart> parts,
                                 @Local final QuadInstance quadInstance,
                                 @Local final ShadedBlockSbbBuilder sbbBuilder) {
        final var modelSet = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        for (final SchematicLevelExtension.SchematicSubLevel subLevel : ((SchematicLevelExtension) mainRenderWorld).sable$getSubLevels()) {
            final SchematicLevel renderWorld = subLevel.level();
            final BoundingBox bounds = renderWorld.getBounds();
            renderWorld.renderMode = true;

            poseStack.pushPose();
            poseStack.translate(subLevel.position().x, subLevel.position().y, subLevel.position().z);
            poseStack.rotate(new Quaternionf(subLevel.orientation()));

            for (final BlockPos localPos : BlockPos.betweenClosed(bounds.minX(), bounds.minY(), bounds.minZ(), bounds.maxX(), bounds.maxY(), bounds.maxZ())) {
                final BlockPos pos = mutableBlockPos.setWithOffset(localPos, this.anchor);
                final BlockState state = renderWorld.getBlockState(pos);

                if (state.getRenderShape() == RenderShape.MODEL) {
                    final BlockStateModel model = modelSet.get(state);
                    final long seed = state.getSeed(pos);
                    random.setSeed(seed);
                    parts.clear();
                    model.collectParts(random, parts);

                    poseStack.pushPose();
                    poseStack.translate(localPos.getX(), localPos.getY(), localPos.getZ());
                    final PoseStack.Pose pose = poseStack.last();

                    for (final BlockStateModelPart part : parts) {
                        for (final Direction dir : Direction.values()) {
                            for (final BakedQuad quad : part.getQuads(dir)) {
                                if (quad.materialInfo().layer() != layer) continue;
                                LIGHTER.prepareQuadFlat(BlockAndTintGetter.EMPTY, state, pos, 0, quad, quadInstance);
                                sbbBuilder.putBakedQuad(pose, quad, quadInstance);
                            }
                        }
                        for (final BakedQuad quad : part.getQuads(null)) {
                            if (quad.materialInfo().layer() != layer) continue;
                            LIGHTER.prepareQuadFlat(BlockAndTintGetter.EMPTY, state, pos, 0, quad, quadInstance);
                            sbbBuilder.putBakedQuad(pose, quad, quadInstance);
                        }
                    }

                    poseStack.popPose();
                }
            }
            poseStack.popPose();
            renderWorld.renderMode = false;
        }
    }
}
