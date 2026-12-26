package dev.ryanhcode.sable.mixin.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.TerrainParticle;
import org.spongepowered.asm.mixin.Mixin;

/**
 * In MC 26.4.1, {@link TerrainParticle} no longer overrides {@code getLightCoords};
 * sub-level lighting for terrain particles is handled by {@link ParticleMixin}.
 */
@Mixin(TerrainParticle.class)
public abstract class TerrainParticleMixin extends Particle {

    protected TerrainParticleMixin(final ClientLevel clientLevel, final double d, final double e, final double f) {
        super(clientLevel, d, e, f);
    }

}
