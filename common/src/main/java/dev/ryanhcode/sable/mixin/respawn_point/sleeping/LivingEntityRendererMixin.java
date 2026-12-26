package dev.ryanhcode.sable.mixin.respawn_point.sleeping;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin<T extends LivingEntity, S extends LivingEntityRenderState> {

    @Unique
    private static final Map<LivingEntityRenderState, Quaternionf> SABLE$SLEEPING_ORIENTATIONS = Collections.synchronizedMap(new WeakHashMap<>());

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void sable$extractSleepingOrientation(final T entity, final S state, final float partialTicks, final CallbackInfo ci) {
        if (entity.getBedOrientation() != null) {
            final Optional<BlockPos> sleepingPos = entity.getSleepingPos();
            if (sleepingPos.isPresent()) {
                final SubLevel subLevel = Sable.HELPER.getContaining(entity.level(), sleepingPos.get());
                if (subLevel instanceof final ClientSubLevel clientSubLevel) {
                    SABLE$SLEEPING_ORIENTATIONS.put(state, new Quaternionf(clientSubLevel.renderPose(partialTicks).orientation()));
                    return;
                }
            }
        }
        SABLE$SLEEPING_ORIENTATIONS.remove(state);
    }

    @Inject(method = "setupRotations", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;bedOrientation:Lnet/minecraft/core/Direction;"))
    private void sable$setupRotations(final S state, final PoseStack poseStack, final float bodyRot, final float entityScale, final CallbackInfo ci) {
        final Quaternionf orientation = SABLE$SLEEPING_ORIENTATIONS.get(state);
        if (orientation != null) {
            poseStack.rotate(orientation);
        }
    }

}
