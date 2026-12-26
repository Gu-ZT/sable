package dev.ryanhcode.sable.neoforge.mixin.entity.entity_swimming;

import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.math.LevelReusedVectors;
import dev.ryanhcode.sable.api.math.OrientedBoundingBox3d;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.LevelExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.entity_collision.SubLevelEntityCollision;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

@Mixin(value = EntityFluidInteraction.class, priority = 500)
public abstract class EntityMixin {

    @Shadow
    protected abstract EntityFluidInteraction.Tracker getOrCreateTrackerFor(Holder<Fluid> fluidType);

    /**
     * Take into account fluids on sub-levels for fluid height, pushing, and eye-in-fluid checks.
     */
    @Inject(
            method = "update(Lnet/minecraft/world/entity/Entity;Ljava/util/function/Predicate;)Z",
            at = @At("RETURN"),
            cancellable = true
    )
    private void sable$updateSubLevelFluids(final Entity entity, final Predicate<Fluid> fluidPushPredicate, final CallbackInfoReturnable<Boolean> cir) {
        final AABB aabb = entity.getFluidInteractionBox();
        if (aabb == null) {
            return;
        }

        final Level level = entity.level();
        final ActiveSableCompanion helper = Sable.HELPER;
        final BoundingBox3d globalBounds = new BoundingBox3d(aabb);
        final BoundingBox3d localBounds = new BoundingBox3d();
        final Iterable<SubLevel> intersecting = helper.getAllIntersecting(level, globalBounds);

        final BlockPos.MutableBlockPos mutableBlockPos = new BlockPos.MutableBlockPos();
        final Vector3d playerCenter = new Vector3d();
        final Vector3d playerSize = new Vector3d();
        final Quaterniond playerOrientation = new Quaterniond();
        final Vec3 globalEyePos = entity.getEyePosition();

        boolean foundAnyFluid = cir.getReturnValueZ();

        for (final SubLevel subLevel : intersecting) {
            final Pose3dc pose = subLevel.lastPose();
            globalBounds.transformInverse(pose, localBounds);

            final LevelReusedVectors jomlSink = ((LevelExtension) level).sable$getJOMLSink();
            final Quaterniond localPlayerBox = pose.orientation().conjugate(playerOrientation);

            final double yaw = SubLevelEntityCollision.getHitBoxYaw(pose);
            localPlayerBox.rotateY(yaw);

            final OrientedBoundingBox3d playerBox = new OrientedBoundingBox3d(
                    pose.transformPositionInverse(globalBounds.center(playerCenter)),
                    globalBounds.size(playerSize),
                    localPlayerBox,
                    jomlSink
            );
            final OrientedBoundingBox3d fluidBox = new OrientedBoundingBox3d(
                    new Vector3d(),
                    new Vector3d(1.0),
                    JOMLConversion.QUAT_IDENTITY,
                    jomlSink
            );

            final Vec3 localEyePos = pose.transformPositionInverse(globalEyePos);
            final int eyeBlockX = Mth.floor(localEyePos.x);
            final int eyeBlockZ = Mth.floor(localEyePos.z);

            final int minX = Mth.floor(localBounds.minX);
            final int maxX = Mth.ceil(localBounds.maxX);
            final int minY = Mth.floor(localBounds.minY);
            final int maxY = Mth.ceil(localBounds.maxY);
            final int minZ = Mth.floor(localBounds.minZ);
            final int maxZ = Mth.ceil(localBounds.maxZ);

            double minYVertex = Double.MAX_VALUE;
            boolean hasComputedMinYVertex = false;

            for (int x = minX; x < maxX; x++) {
                for (int y = minY; y < maxY; y++) {
                    for (int z = minZ; z < maxZ; z++) {
                        mutableBlockPos.set(x, y, z);
                        final FluidState fluidState = level.getFluidState(mutableBlockPos);
                        if (fluidState.isEmpty()) {
                            continue;
                        }

                        final double fluidBottom = y;
                        final double fluidLevelY = fluidBottom + fluidState.getHeight(level, mutableBlockPos);

                        if (!hasComputedMinYVertex) {
                            final Vector3d[] vertices = playerBox.vertices(jomlSink.a);
                            for (final Vector3d vertex : vertices) {
                                minYVertex = Math.min(minYVertex, vertex.y);
                            }
                            hasComputedMinYVertex = true;
                        }

                        if (fluidLevelY >= minYVertex) {
                            fluidBox.getPosition().set(x + 0.5, y + 0.5, z + 0.5);
                            if (!(OrientedBoundingBox3d.sat(playerBox, fluidBox).lengthSquared() > 0.0)) {
                                continue;
                            }

                            final Holder<Fluid> fluidType = fluidState.typeHolder();
                            final EntityFluidInteraction.Tracker tracker = this.getOrCreateTrackerFor(fluidType);
                            tracker.pos = mutableBlockPos.immutable();
                            tracker.height = Math.max(fluidLevelY - minYVertex, tracker.height);
                            foundAnyFluid = true;

                            if (x == eyeBlockX && z == eyeBlockZ && localEyePos.y >= fluidBottom) {
                                final double fluidTopForCamera = fluidBottom + fluidState.getHeightForCamera(level, mutableBlockPos);
                                if (localEyePos.y <= fluidTopForCamera) {
                                    tracker.eyesInside = true;
                                }
                            }

                            if (Sable.HELPER.getTrackingSubLevel(entity) == null && helper.getContaining(entity) != subLevel) {
                                ((EntityMovementExtension) entity).sable$setTrackingSubLevel(subLevel);
                            }

                            if (fluidPushPredicate.test(fluidType.value())) {
                                final EntityFluidInteraction.CurrentAccumulator current = tracker.getOrCreateCurrentAccumulator();
                                Vec3 flowVec = fluidState.getFlow(level, mutableBlockPos);
                                current.height = Math.max(tracker.height, current.height);
                                if (current.height < 0.4) {
                                    flowVec = flowVec.scale(current.height);
                                }
                                flowVec = pose.transformNormal(flowVec);
                                current.accumulate(flowVec);
                            }
                        }
                    }
                }
            }
        }

        if (foundAnyFluid != cir.getReturnValueZ()) {
            cir.setReturnValue(foundAnyFluid);
        }
    }
}
