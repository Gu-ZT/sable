package dev.ryanhcode.sable.neoforge.platform;

import dev.ryanhcode.sable.mixin.AbstractSableMixinPlugin;
import dev.ryanhcode.sable.neoforge.compatibility.flywheel.FlywheelCompatNeoForge;
import dev.ryanhcode.sable.platform.SableSubLevelRenderPlatform;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public class SableSubLevelRenderPlatformImpl implements SableSubLevelRenderPlatform {

    private static final boolean FLYWHEEL_LOADED = AbstractSableMixinPlugin.isModLoaded("flywheel");

    @Override
    public void tryAddFlywheelVisual(final BlockEntity blockEntity) {
        if (FLYWHEEL_LOADED) {
            FlywheelCompatNeoForge.tryAddVisual(blockEntity);
        }
    }
}
