package dev.ryanhcode.sable.neoforge.mixin.block_outline_render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniondc;
import org.joml.Quaternionf;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Transforms block hover outlines for sublevels.
 */
@Mixin(value = LevelRenderer.class, priority = 2000)
public abstract class LevelRendererMixin {

    private final @Unique Quaternionf sable$orientationStorage = new Quaternionf();

    @Shadow
    @Nullable
    private ClientLevel level;

    @WrapOperation(
            method = "submitBlockOutline",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(DDD)V")
    )
    private void sable$transformSubLevelBlockOutline(
            final PoseStack poseStack,
            final double x,
            final double y,
            final double z,
            final Operation<Void> original,
            @Local final BlockOutlineRenderState state,
            @Local(argsOnly = true) final LevelRenderState levelRenderState
    ) {
        if (this.level == null) {
            original.call(poseStack, x, y, z);
            return;
        }

        final BlockPos blockPos = state.pos();
        final ClientSubLevel subLevel = (ClientSubLevel) Sable.HELPER.getContaining(this.level, blockPos);
        if (subLevel == null) {
            original.call(poseStack, x, y, z);
            return;
        }

        final Pose3dc pose = subLevel.renderPose();
        final Vec3 cameraPos = levelRenderState.cameraRenderState.pos;
        final Vector3dc position = pose.position();
        final Vector3dc rotationPoint = pose.rotationPoint();
        final Quaterniondc orientation = pose.orientation();
        final Vector3dc scale = pose.scale();

        poseStack.translate(
                position.x() - cameraPos.x,
                position.y() - cameraPos.y,
                position.z() - cameraPos.z
        );
        poseStack.rotate(this.sable$orientationStorage.set(orientation));
        poseStack.scale((float) scale.x(), (float) scale.y(), (float) scale.z());
        poseStack.translate(
                blockPos.getX() - rotationPoint.x(),
                blockPos.getY() - rotationPoint.y(),
                blockPos.getZ() - rotationPoint.z()
        );
    }
}
