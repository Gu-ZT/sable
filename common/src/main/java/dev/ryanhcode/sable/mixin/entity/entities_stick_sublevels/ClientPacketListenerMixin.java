package dev.ryanhcode.sable.mixin.entity.entities_stick_sublevels;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.mixinterface.entity.entities_stick_sublevels.EntityStickExtension;
import dev.ryanhcode.sable.mixinterface.entity.entities_stick_sublevels.packet_mixin.PacketActuallyInSubLevelExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PositionPath;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {

    @Shadow
    private ClientLevel level;

    @WrapOperation(method = "handleEntityPositionSync", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;moveOrInterpolateTo(Lnet/minecraft/world/entity/PositionPath;FF)V"))
    private void sable$handleEntityPositionSync(final Entity instance,
                                                final PositionPath positionPath,
                                                final float yRot,
                                                final float xRot,
                                                final Operation<Void> original,
                                                @Local(argsOnly = true) final ClientboundEntityPositionSyncPacket packet) {
        this.sable$lerp(instance, positionPath, yRot, xRot, true, (Object) packet instanceof final PacketActuallyInSubLevelExtension extension && extension.sable$isActuallyInSubLevel());
    }

    @WrapOperation(method = "handleEntityPositionSync", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;snapTo(Lnet/minecraft/world/phys/Vec3;FF)V"))
    private void sable$handleEntityPositionSyncSnap(final Entity instance,
                                                    final Vec3 pos,
                                                    final float yRot,
                                                    final float xRot,
                                                    final Operation<Void> original,
                                                    @Local(argsOnly = true) final ClientboundEntityPositionSyncPacket packet) {
        final boolean actuallyInSubLevel = (Object) packet instanceof final PacketActuallyInSubLevelExtension extension && extension.sable$isActuallyInSubLevel();
        final SubLevel subLevel = Sable.HELPER.getContaining(this.level, pos);
        final SubLevel existingSubLevel = Sable.HELPER.getContaining(this.level, instance.position());
        if (subLevel != null || existingSubLevel != null) {
            this.sable$lerp(instance, PositionPath.of(pos), yRot, xRot, true, actuallyInSubLevel);
            return;
        }
        ((EntityStickExtension) instance).sable$setPlotPosition(null);
        original.call(instance, pos, yRot, xRot);
    }

    @WrapOperation(method = "handleMoveEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;moveOrInterpolateTo(Lnet/minecraft/world/entity/PositionPath;FF)V"))
    private void sable$handleMoveEntityPosRot(final Entity instance,
                                              final PositionPath positionPath,
                                              final float yRot,
                                              final float xRot,
                                              final Operation<Void> original,
                                              @Local(argsOnly = true) final ClientboundMoveEntityPacket packet) {
        this.sable$lerp(instance, positionPath, yRot, xRot, true, (Object) packet instanceof final PacketActuallyInSubLevelExtension extension && extension.sable$isActuallyInSubLevel());
    }

    @WrapOperation(method = "handleMoveEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;moveOrInterpolateTo(Lnet/minecraft/world/entity/PositionPath;)V"))
    private void sable$handleMoveEntityPos(final Entity instance,
                                           final PositionPath positionPath,
                                           final Operation<Void> original,
                                           @Local(argsOnly = true) final ClientboundMoveEntityPacket packet) {
        this.sable$lerp(instance, positionPath, 0.0F, 0.0F, false, (Object) packet instanceof final PacketActuallyInSubLevelExtension extension && extension.sable$isActuallyInSubLevel());
    }

    @Unique
    private void sable$lerp(final Entity entity,
                            final PositionPath positionPath,
                            final float pYRot,
                            final float pXRot,
                            final boolean hasRotation,
                            final boolean actuallyInSubLevel) {
        final EntityStickExtension extension = (EntityStickExtension) entity;
        Vec3 pos = positionPath.endPosition();

        final SubLevelContainer container = SubLevelContainer.getContainer(this.level);
        final SubLevel subLevel = Sable.HELPER.getContaining(this.level, pos);
        final Vec3 plotPosition = extension.sable$getPlotPosition();

        if (!actuallyInSubLevel && subLevel == null && container.inBounds(BlockPos.containing(pos))) {
            return;
        }

        if (subLevel != null && !actuallyInSubLevel) {
            if (!(entity instanceof LivingEntity)) {
                pos = subLevel.logicalPose().transformPosition(pos);
                entity.moveOrInterpolateTo(PositionPath.of(pos), pYRot, pXRot, hasRotation);
                return;
            }

            if (plotPosition == null) {
                // just jumped on a sub-level
                extension.sable$setPlotPosition(subLevel.logicalPose().transformPositionInverse(entity.position()));
            } else {
                final SubLevel existingSubLevel = Sable.HELPER.getContaining(this.level, plotPosition);
                if (existingSubLevel != null && subLevel != existingSubLevel) {
                    final Vec3 globalPlotPos = existingSubLevel.logicalPose().transformPosition(plotPosition);
                    extension.sable$setPlotPosition(subLevel.logicalPose().transformPositionInverse(globalPlotPos));
                }
            }

            // The X/Y/Z are unused in the instance lerp call. This makes sure the entity rotation is lerped
            entity.moveOrInterpolateTo(positionPath, pYRot, pXRot, hasRotation);

            // This does a custom position lerp
            extension.sable$plotLerpTo(pos, 3);
        } else {
            final SubLevel existingSubLevel = Sable.HELPER.getContaining(this.level, entity.position());

            if (subLevel != null && actuallyInSubLevel && existingSubLevel != subLevel) {
                entity.setPos(subLevel.logicalPose().transformPositionInverse(entity.position()));
            } else if (existingSubLevel != null && subLevel == null) {
                entity.setPos(existingSubLevel.logicalPose().transformPosition(entity.position()));
            }

            entity.moveOrInterpolateTo(positionPath, pYRot, pXRot, hasRotation);
            extension.sable$setPlotPosition(null);
        }
    }
}