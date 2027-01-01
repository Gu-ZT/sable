package dev.ryanhcode.sable.mixin.debug_render;

import dev.ryanhcode.sable.SableClient;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.network.client.ClientSableInterpolationState;
import dev.ryanhcode.sable.network.client.SubLevelSnapshotInterpolator;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugRenderer.class)
public class LevelRendererMixin {

    @Inject(method = "emitGizmos", at = @At("TAIL"))
    private void sable$emitSubLevelDebugGizmos(final Frustum frustum, final double camX, final double camY, final double camZ, final float partialTicks, final CallbackInfo ci) {
        SableClient.GIZMO_HANDLER.emitGizmos(partialTicks);

        final Minecraft minecraft = Minecraft.getInstance();
        final ClientLevel level = minecraft.level;
        if (level == null || !minecraft.debugEntries.isCurrentlyEnabled(DebugScreenEntries.ENTITY_HITBOXES) || minecraft.showOnlyReducedInfo()) {
            return;
        }

        final SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            return;
        }

        final int boundsColor = ARGB.colorFromFloat(0.7f, 0.5f, 0.5f, 0.5f);
        final int centerColor = ARGB.colorFromFloat(1.0f, 0.7f, 0.7f, 0.5f);
        final int plotColor = ARGB.colorFromFloat(1.0f, 0.9f, 0.5f, 0.5f);
        final int interpColor = ARGB.colorFromFloat(0.5f, 0.0f, 1.0f, 1.0f);

        for (final SubLevel subLevel : container.getAllSubLevels()) {
            final BoundingBox3dc bounds = subLevel.boundingBox();
            Gizmos.cuboid(
                    new AABB(bounds.minX(), bounds.minY(), bounds.minZ(), bounds.maxX(), bounds.maxY(), bounds.maxZ()),
                    GizmoStyle.stroke(boundsColor)
            );

            final Pose3dc renderPose = ((ClientSubLevel) subLevel).renderPose();
            final BoundingBox3ic plotBounds = subLevel.getPlot().getBoundingBox();
            final Vector3dc localCenter = renderPose.rotationPoint();

            sable$emitOrientedBox(renderPose,
                    localCenter.x() - 2.0 / 16.0, localCenter.y() - 2.0 / 16.0, localCenter.z() - 2.0 / 16.0,
                    localCenter.x() + 2.0 / 16.0, localCenter.y() + 2.0 / 16.0, localCenter.z() + 2.0 / 16.0,
                    centerColor);

            sable$emitOrientedBox(renderPose,
                    plotBounds.minX(), plotBounds.minY(), plotBounds.minZ(),
                    plotBounds.maxX() + 1.0, plotBounds.maxY() + 1.0, plotBounds.maxZ() + 1.0,
                    plotColor);

            if (ClientSableInterpolationState.RENDER_INTERPOLATION_BOUNDS) {
                final Vector3d boundSize = bounds.size(new Vector3d());
                final SubLevelSnapshotInterpolator interpolator = ((ClientSubLevel) subLevel).getInterpolator();
                for (final SubLevelSnapshotInterpolator.Snapshot buffer : interpolator.buffer) {
                    final Pose3dc pose = buffer.pose();
                    Gizmos.cuboid(
                            new AABB(
                                    pose.position().x() - boundSize.x() / 2.0,
                                    pose.position().y() - boundSize.y() / 2.0,
                                    pose.position().z() - boundSize.z() / 2.0,
                                    pose.position().x() + boundSize.x() / 2.0,
                                    pose.position().y() + boundSize.y() / 2.0,
                                    pose.position().z() + boundSize.z() / 2.0
                            ),
                            GizmoStyle.stroke(interpColor)
                    );
                }
            }
        }
    }

    @Unique
    private static void sable$emitOrientedBox(final Pose3dc pose, final double minX, final double minY, final double minZ, final double maxX, final double maxY, final double maxZ, final int argb) {
        final Vec3 c000 = pose.transformPosition(new Vec3(minX, minY, minZ));
        final Vec3 c100 = pose.transformPosition(new Vec3(maxX, minY, minZ));
        final Vec3 c010 = pose.transformPosition(new Vec3(minX, maxY, minZ));
        final Vec3 c110 = pose.transformPosition(new Vec3(maxX, maxY, minZ));
        final Vec3 c001 = pose.transformPosition(new Vec3(minX, minY, maxZ));
        final Vec3 c101 = pose.transformPosition(new Vec3(maxX, minY, maxZ));
        final Vec3 c011 = pose.transformPosition(new Vec3(minX, maxY, maxZ));
        final Vec3 c111 = pose.transformPosition(new Vec3(maxX, maxY, maxZ));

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
}