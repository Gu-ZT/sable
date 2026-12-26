package dev.ryanhcode.sable.mixin.entity.entity_rendering;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

@Mixin(EntityRenderDispatcher.class)
public class LevelRendererMixin {

    @Unique
    private static final Map<EntityRenderState, Quaternionf> SABLE$ENTITY_ORIENTATIONS = Collections.synchronizedMap(new WeakHashMap<>());

    @ModifyReturnValue(method = "extractEntity", at = @At("RETURN"))
    private EntityRenderState sable$transformEntityRenderState(final EntityRenderState state, final Entity entity, final float partialTick) {
        final ClientSubLevel subLevel = (ClientSubLevel) Sable.HELPER.getContaining(entity);

        if (subLevel == null) {
            SABLE$ENTITY_ORIENTATIONS.remove(state);

            // Tracking sub-levels
            final SubLevel trackingSubLevel = Sable.HELPER.getTrackingSubLevel(entity);

            if (trackingSubLevel instanceof final ClientSubLevel clientSubLevel && !entity.isPassenger()) {
                final Vector3d oldTrackingPosLocal = trackingSubLevel.lastPose().transformPositionInverse(new Vector3d(entity.xOld, entity.yOld, entity.zOld));
                final Vector3d newTrackingPosLocal = trackingSubLevel.logicalPose().transformPositionInverse(JOMLConversion.toJOML(entity.position()));

                final Vector3d interpolatedTrackingPosLocal = new Vector3d(
                        Mth.lerp(partialTick, oldTrackingPosLocal.x, newTrackingPosLocal.x),
                        Mth.lerp(partialTick, oldTrackingPosLocal.y, newTrackingPosLocal.y),
                        Mth.lerp(partialTick, oldTrackingPosLocal.z, newTrackingPosLocal.z)
                );

                final Pose3dc renderPose = clientSubLevel.renderPose(partialTick);
                renderPose.transformPosition(interpolatedTrackingPosLocal);

                state.x = interpolatedTrackingPosLocal.x;
                state.y = interpolatedTrackingPosLocal.y;
                state.z = interpolatedTrackingPosLocal.z;
            }

            return state;
        }

        final Pose3dc renderPose = subLevel.renderPose(partialTick);
        final Vector3d transformedPosition = renderPose.transformPosition(new Vector3d(state.x, state.y, state.z));

        SABLE$ENTITY_ORIENTATIONS.put(state, new Quaternionf(renderPose.orientation()));

        state.x = transformedPosition.x;
        state.y = transformedPosition.y;
        state.z = transformedPosition.z;
        return state;
    }

    @Inject(method = "submit", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
    private <S extends EntityRenderState> void sable$rotateSubLevelEntity(
            final S renderState,
            final CameraRenderState camera,
            final double x,
            final double y,
            final double z,
            final PoseStack poseStack,
            final SubmitNodeCollector submitNodeCollector,
            final CallbackInfo ci) {
        final Quaternionf orientation = SABLE$ENTITY_ORIENTATIONS.get(renderState);
        if (orientation != null) {
            poseStack.rotateAround(orientation, (float) x, (float) y, (float) z);
        }
    }
}
