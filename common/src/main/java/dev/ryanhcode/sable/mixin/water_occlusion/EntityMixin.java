package dev.ryanhcode.sable.mixin.water_occlusion;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.sublevel.water_occlusion.WaterOcclusionContainer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes entities not think they're in water when in occluded regions
 */
@Mixin(Entity.class)
public abstract class EntityMixin {

    @Shadow
    private Level level;

    @Shadow
    public abstract Vec3 position();

    @Shadow
    public abstract AABB getBoundingBox();

    @Shadow public abstract double getX();

    @Shadow public abstract double getEyeY();

    @Shadow public abstract double getZ();

    @Inject(method = "getFluidInteractionBox", at = @At("HEAD"), cancellable = true)
    public void sable$updateFluidHeightAndDoFluidPushing(final CallbackInfoReturnable<AABB> cir) {
        if (this.sable$isOccluded()) {
            cir.setReturnValue(null);
        }
    }

    @Unique
    private boolean sable$isOccluded() {
        final WaterOcclusionContainer<?> container = WaterOcclusionContainer.getContainer(this.level);

        if (container == null)
            return false;

        return container.isOccluded(this.getBoundingBox().getCenter()) ||
                container.isOccluded(this.position());
    }

    @Unique
    private boolean sable$isEyeOccluded() {
        final WaterOcclusionContainer<?> container = WaterOcclusionContainer.getContainer(this.level);
        return container != null && container.isOccluded(new Vec3(this.getX(), this.getEyeY(), this.getZ()));
    }

    @WrapOperation(method = "updateSwimming", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;setSwimming(Z)V"))
    public void sable$inWaterCheck(final Entity instance, final boolean swimming, final Operation<Void> original) {
        if (swimming && this.sable$isOccluded()) {
            original.call(instance, false);
            return;
        }

        original.call(instance, swimming);
    }

    @Inject(method = "isUnderWater", at = @At("HEAD"), cancellable = true)
    public void sable$occludeUnderWater(final CallbackInfoReturnable<Boolean> cir) {
        if (this.sable$isEyeOccluded()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "isEyeInFluid", at = @At("HEAD"), cancellable = true)
    public void sable$occludeFluidOnEyes(final TagKey<Fluid> tagKey, final CallbackInfoReturnable<Boolean> cir) {
        if (this.sable$isEyeOccluded()) {
            cir.setReturnValue(false);
        }
    }
}
