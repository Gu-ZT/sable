package dev.ryanhcode.sable.mixin.entity.entity_rotations_and_riding;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.ryanhcode.sable.mixinterface.entity.entity_rendering.SubLevelEntityRenderStateExtension;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Counter-rotates entity nameplates so they stay billboarded to the camera when the entity is tilted on a sub-level.
 */
@Mixin(EntityRenderer.class)
public class EntityRendererMixin {

    @WrapOperation(
            method = "submitNameDisplay(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitNameTag(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/phys/Vec3;ILnet/minecraft/network/chat/Component;ZILnet/minecraft/client/renderer/state/level/CameraRenderState;)V"
            )
    )
    private void sable$counterRotateNameTag(final SubmitNodeCollector collector,
                                            final PoseStack poseStack,
                                            final @Nullable Vec3 nameTagAttachment,
                                            final int offset,
                                            final Component name,
                                            final boolean seeThrough,
                                            final int lightCoords,
                                            final CameraRenderState camera,
                                            final Operation<Void> original,
                                            @Local(argsOnly = true) final EntityRenderState state) {
        final Quaternionf orientation = ((SubLevelEntityRenderStateExtension) state).sable$getSubLevelOrientation();
        if (orientation == null || nameTagAttachment == null) {
            original.call(collector, poseStack, nameTagAttachment, offset, name, seeThrough, lightCoords, camera);
            return;
        }

        poseStack.pushPose();
        poseStack.translate(nameTagAttachment.x, nameTagAttachment.y + 0.5, nameTagAttachment.z);
        poseStack.rotate(new Quaternionf(orientation).conjugate());
        poseStack.translate(-nameTagAttachment.x, -(nameTagAttachment.y + 0.5), -nameTagAttachment.z);
        original.call(collector, poseStack, nameTagAttachment, offset, name, seeThrough, lightCoords, camera);
        poseStack.popPose();
    }
}
