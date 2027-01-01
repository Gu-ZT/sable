package dev.ryanhcode.sable.mixin.entity.entity_rotations_and_riding;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.mixinhelpers.camera.camera_rotation.EntitySubLevelRotationHelper;
import dev.ryanhcode.sable.mixinterface.entity.entity_rendering.SubLevelEntityRenderStateExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Rotates entity rendering to match the sub-level's rotation
 */
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {

    @Unique
    private Map<EntityRenderState, Quaternionf> sable$orientations;

    @Unique
    private Map<EntityRenderState, double[]> sable$offsets;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void sable$initMaps(final CallbackInfo ci) {
        this.sable$orientations = Collections.synchronizedMap(new WeakHashMap<>());
        this.sable$offsets = Collections.synchronizedMap(new WeakHashMap<>());
    }

    @Unique
    private Map<EntityRenderState, Quaternionf> sable$getOrientations() {
        if (this.sable$orientations == null) {
            this.sable$orientations = Collections.synchronizedMap(new WeakHashMap<>());
        }
        return this.sable$orientations;
    }

    @Unique
    private Map<EntityRenderState, double[]> sable$getOffsets() {
        if (this.sable$offsets == null) {
            this.sable$offsets = Collections.synchronizedMap(new WeakHashMap<>());
        }
        return this.sable$offsets;
    }

    @Inject(method = "extractEntity", at = @At("RETURN"))
    private <E extends Entity> void sable$extractRotation(final E entity, final float partialTicks, final CallbackInfoReturnable<EntityRenderState> cir) {
        final EntityRenderState state = cir.getReturnValue();
        if (state == null) {
            return;
        }
        final SubLevelEntityRenderStateExtension stateExt = (SubLevelEntityRenderStateExtension) state;
        if (!EntitySubLevelUtil.shouldKick(entity)) {
            stateExt.sable$setSubLevelOrientation(null);
            return;
        }

        final Quaterniond orientation = EntitySubLevelRotationHelper.getEntityOrientation(entity, x -> ((ClientSubLevel) x).renderPose(), partialTicks, EntitySubLevelRotationHelper.Type.ENTITY);
        if (orientation == null) {
            this.sable$getOrientations().remove(state);
            this.sable$getOffsets().remove(state);
            stateExt.sable$setSubLevelOrientation(null);
            return;
        }

        final Vec3 eyeOffset = entity.getEyePosition().subtract(entity.position());
        final Vec3 offset = Sable.HELPER.getEyePositionInterpolated(entity, partialTicks).subtract(entity.getEyePosition(partialTicks));

        final Quaternionf quat = new Quaternionf(orientation);
        this.sable$getOrientations().put(state, quat);
        this.sable$getOffsets().put(state, new double[]{offset.x, offset.y, offset.z, eyeOffset.x, eyeOffset.y, eyeOffset.z});
        stateExt.sable$setSubLevelOrientation(quat);
    }

    @WrapOperation(method = "submit", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"))
    private <S extends EntityRenderState> void sable$rotateEntity(final EntityRenderer<?, ? super S> renderer,
                                                                  final S renderState,
                                                                  final PoseStack poseStack,
                                                                  final SubmitNodeCollector submitNodeCollector,
                                                                  final CameraRenderState camera,
                                                                  final Operation<Void> original) {
        final Quaternionf orientation = this.sable$getOrientations().get(renderState);
        final double[] offsets = this.sable$getOffsets().get(renderState);

        if (orientation == null || offsets == null) {
            original.call(renderer, renderState, poseStack, submitNodeCollector, camera);
            return;
        }

        poseStack.pushPose();
        poseStack.translate(offsets[0], offsets[1], offsets[2]);
        poseStack.translate(offsets[3], offsets[4], offsets[5]);
        poseStack.rotate(orientation);
        poseStack.translate(-offsets[3], -offsets[4], -offsets[5]);
        original.call(renderer, renderState, poseStack, submitNodeCollector, camera);
        poseStack.popPose();
    }
}
