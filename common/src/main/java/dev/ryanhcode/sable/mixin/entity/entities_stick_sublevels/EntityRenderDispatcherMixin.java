package dev.ryanhcode.sable.mixin.entity.entities_stick_sublevels;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.mixinterface.entity.entities_stick_sublevels.EntityStickExtension;
import dev.ryanhcode.sable.mixinterface.entity.entities_stick_sublevels.LivingEntityStickExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.entity_collision.SubLevelEntityCollision;
import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniondc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Emits F3+B sub-level collision and plot-position debug hitboxes via {@link Gizmos}.
 */
@Mixin(EntityHitboxDebugRenderer.class)
public class EntityRenderDispatcherMixin {

    @Inject(method = "showHitboxes", at = @At("TAIL"))
    private void sable$showSubLevelHitboxes(final Entity entity, final float partialTicks, final boolean isServerEntity, final CallbackInfo ci) {
        if (isServerEntity) {
            return;
        }

        final SubLevel tracking = Sable.HELPER.getTrackingSubLevel(entity);
        if (tracking instanceof final ClientSubLevel clientSubLevel) {
            Quaterniondc customOrientation = EntitySubLevelUtil.getCustomEntityOrientation(entity, partialTicks);
            if (customOrientation == null) {
                customOrientation = JOMLConversion.QUAT_IDENTITY;
            }

            final double yaw = SubLevelEntityCollision.getHitBoxYaw(clientSubLevel.renderPose());
            final Quaternionf rotation = new Quaternionf(customOrientation).rotateY((float) yaw);
            final Vec3 currentPosition = entity.getPosition(partialTicks);
            final double eyeHeight = entity.getEyeHeight();
            final AABB localBounds = entity.getBoundingBox().move(-entity.getX(), -entity.getY() - eyeHeight, -entity.getZ());
            final Vec3 pivot = currentPosition.add(0.0, eyeHeight, 0.0);
            sable$emitRotatedBox(pivot, rotation, localBounds, ARGB.colorFromFloat(0.4F, 1.0F, 1.0F, 0.0F));
        }

        final EntityStickExtension duck = (EntityStickExtension) entity;
        final Vec3 plotPosition = duck.sable$getPlotPosition();
        if (plotPosition != null) {
            final SubLevel containing = Sable.HELPER.getContaining(entity.level(), plotPosition);
            if (containing instanceof final ClientSubLevel subLevel) {
                final Vec3 projectedPos = subLevel.renderPose().transformPosition(plotPosition);
                final AABB plotBox = entity.getType().getSpawnAABB(projectedPos.x, projectedPos.y, projectedPos.z);
                Gizmos.cuboid(plotBox, GizmoStyle.stroke(ARGB.colorFromFloat(0.2F, 0.0F, 1.0F, 0.0F)));

                if (entity instanceof final LivingEntityStickExtension livingDuck) {
                    final Vec3 lerpTarget = livingDuck.sable$getLerpTarget();
                    if (lerpTarget != null) {
                        final Vec3 serverProjectedPos = subLevel.renderPose().transformPosition(lerpTarget);
                        final AABB targetBox = entity.getType().getSpawnAABB(serverProjectedPos.x, serverProjectedPos.y, serverProjectedPos.z);
                        Gizmos.cuboid(targetBox, GizmoStyle.stroke(ARGB.colorFromFloat(0.2F, 1.0F, 0.0F, 1.0F)));
                    }
                }
            }
        }
    }

    @Unique
    private static void sable$emitRotatedBox(final Vec3 pivot, final Quaternionf rotation, final AABB localBounds, final int argb) {
        final Vec3 c000 = sable$rotateCorner(pivot, rotation, localBounds.minX, localBounds.minY, localBounds.minZ);
        final Vec3 c100 = sable$rotateCorner(pivot, rotation, localBounds.maxX, localBounds.minY, localBounds.minZ);
        final Vec3 c010 = sable$rotateCorner(pivot, rotation, localBounds.minX, localBounds.maxY, localBounds.minZ);
        final Vec3 c110 = sable$rotateCorner(pivot, rotation, localBounds.maxX, localBounds.maxY, localBounds.minZ);
        final Vec3 c001 = sable$rotateCorner(pivot, rotation, localBounds.minX, localBounds.minY, localBounds.maxZ);
        final Vec3 c101 = sable$rotateCorner(pivot, rotation, localBounds.maxX, localBounds.minY, localBounds.maxZ);
        final Vec3 c011 = sable$rotateCorner(pivot, rotation, localBounds.minX, localBounds.maxY, localBounds.maxZ);
        final Vec3 c111 = sable$rotateCorner(pivot, rotation, localBounds.maxX, localBounds.maxY, localBounds.maxZ);

        Gizmos.line(c000, c100, argb, 1.0F);
        Gizmos.line(c100, c101, argb, 1.0F);
        Gizmos.line(c101, c001, argb, 1.0F);
        Gizmos.line(c001, c000, argb, 1.0F);

        Gizmos.line(c010, c110, argb, 1.0F);
        Gizmos.line(c110, c111, argb, 1.0F);
        Gizmos.line(c111, c011, argb, 1.0F);
        Gizmos.line(c011, c010, argb, 1.0F);

        Gizmos.line(c000, c010, argb, 1.0F);
        Gizmos.line(c100, c110, argb, 1.0F);
        Gizmos.line(c101, c111, argb, 1.0F);
        Gizmos.line(c001, c011, argb, 1.0F);
    }

    @Unique
    private static Vec3 sable$rotateCorner(final Vec3 pivot, final Quaternionf rotation, final double x, final double y, final double z) {
        final Vector3f v = new Vector3f((float) x, (float) y, (float) z).rotate(rotation);
        return new Vec3(pivot.x + v.x, pivot.y + v.y, pivot.z + v.z);
    }
}
