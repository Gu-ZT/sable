package dev.ryanhcode.sable.mixin.entity.entity_leashing;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Leashable.class)
public interface LeashableMixin {

    @WrapOperation(method = "computeElasticInteraction", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;position()Lnet/minecraft/world/phys/Vec3;"))
    private static Vec3 sable$projectLeashPosition(final Entity instance, final Operation<Vec3> original) {
        return Sable.HELPER.projectOutOfSubLevel(instance.level(), original.call(instance));
    }

    @WrapOperation(method = "checkElasticInteractions", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;addDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"))
    private void sable$transformElasticImpulse(final Entity instance, final Vec3 deltaMovement, final Operation<Void> original) {
        Vec3 impulse = deltaMovement;
        final SubLevel leashedSubLevel = Sable.HELPER.getContaining(instance);

        if (leashedSubLevel != null) {
            impulse = leashedSubLevel.logicalPose().transformNormalInverse(impulse);
        }

        original.call(instance, impulse);
    }
}
