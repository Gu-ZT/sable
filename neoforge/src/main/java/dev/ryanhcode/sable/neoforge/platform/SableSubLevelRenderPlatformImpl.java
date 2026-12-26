package dev.ryanhcode.sable.neoforge.platform;

import dev.ryanhcode.sable.platform.SableSubLevelRenderPlatform;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public class SableSubLevelRenderPlatformImpl implements SableSubLevelRenderPlatform {

    @Override
    public void tryAddFlywheelVisual(final BlockEntity blockEntity) {
        // Phase 3: Re-enable Flywheel compat when Flywheel/Create 26.4.1 is integrated
    }
}
