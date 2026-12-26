package dev.ryanhcode.sable.mixin.particle;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.mixinterface.particle.ParticleExtension;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleGroup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * In MC 26.4.1, particle ticking moved from ParticleEngine to ParticleGroup#tickParticle,
 * and particle distance culling moved from LevelRenderer#addParticleInternal to ClientLevel#doAddParticle
 * (handled in {@link ClientLevelMixin}).
 */
@Mixin(ParticleGroup.class)
public class LevelRendererMixin {

    @WrapOperation(method = "tickParticle", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/Particle;tick()V"))
    private void sable$onParticleTick(final Particle instance, final Operation<Void> original) {
        final ParticleExtension extension = ((ParticleExtension) instance);

        extension.sable$initialKickOut();
        original.call(instance);
        extension.sable$moveWithInheritedVelocity();
    }

}
