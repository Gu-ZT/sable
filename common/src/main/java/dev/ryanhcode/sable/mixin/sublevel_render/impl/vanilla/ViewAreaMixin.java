package dev.ryanhcode.sable.mixin.sublevel_render.impl.vanilla;

import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import dev.ryanhcode.sable.sublevel.render.dispatcher.SubLevelRenderDispatcher;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Redirects section dirty notifications to sub-level renderers and extracts sub-level block entity render states.
 */
@Mixin(LevelExtractor.class)
public class ViewAreaMixin {

    @Shadow
    private @Nullable ClientLevel level;

    @Shadow
    @Final
    private LevelRenderer levelRenderer;

    @Inject(method = "setSectionDirty(IIIZ)V", at = @At("HEAD"), cancellable = true)
    private void sable$setDirty(final int x, final int y, final int z, final boolean playerChanged, final CallbackInfo ci) {
        if (this.level == null) {
            return;
        }
        final SubLevelContainer plotContainer = ((SubLevelContainerHolder) this.level).sable$getPlotContainer();
        if (plotContainer == null) {
            return;
        }
        final LevelPlot plot = plotContainer.getPlot(x, z);

        if (plot != null) {
            (((ClientSubLevel) plot.getSubLevel()).getRenderData()).setDirty(x, y, z, playerChanged);
            ci.cancel();
        }
    }

    @Inject(method = "extractVisibleBlockEntities", at = @At("TAIL"))
    private void sable$extractSubLevelBlockEntities(final Camera camera, final float deltaPartialTick, final LevelRenderState levelRenderState, final CallbackInfo ci) {
        if (this.level == null) {
            return;
        }
        final ClientSubLevelContainer container = SubLevelContainer.getContainer(this.level);
        if (container == null) {
            return;
        }
        final Vec3 camPos = camera.position();
        SubLevelRenderDispatcher.get().extractBlockEntities(
                container.getAllSubLevels(),
                this.levelRenderer.blockEntityRenderDispatcher(),
                this.level.destructionProgress(),
                camPos.x,
                camPos.y,
                camPos.z,
                deltaPartialTick,
                levelRenderState
        );
    }
}
