package dev.ryanhcode.sable.mixin.sublevel_render.block_entity_render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {

    @WrapOperation(
            method = "submitBlockEntities",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher;submit(Lnet/minecraft/client/renderer/blockentity/state/BlockEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"
            )
    )
    public <S extends BlockEntityRenderState> void sable$submitSubLevelBlockEntity(
            final BlockEntityRenderDispatcher instance,
            final S renderState,
            final PoseStack poseStack,
            final SubmitNodeCollector submitNodeCollector,
            final CameraRenderState camera,
            final Operation<Void> original) {
        final ClientSubLevel subLevel = Sable.HELPER.getContainingClient(renderState.blockPos);
        if (subLevel == null) {
            original.call(instance, renderState, poseStack, submitNodeCollector, camera);
            return;
        }

        final Vec3 cameraPosition = camera.pos;
        final BlockPos blockPos = renderState.blockPos;
        final SubLevelRenderData subLevelRenderData = subLevel.getRenderData();
        final Vector3dc rotPoint = subLevel.renderPose().rotationPoint();
        final Matrix4f transformation = subLevelRenderData.getTransformation(cameraPosition.x, cameraPosition.y, cameraPosition.z);

        // Undo the flat world-space translation applied by submitBlockEntities and apply sublevel transform
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.mulPose(transformation);
        poseStack.translate(blockPos.getX() - rotPoint.x(), blockPos.getY() - rotPoint.y(), blockPos.getZ() - rotPoint.z());

        original.call(instance, renderState, poseStack, submitNodeCollector, camera);
    }
}