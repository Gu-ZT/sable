package dev.ryanhcode.sable.mixin.plot.container;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder;
import dev.ryanhcode.sable.platform.SableEventPublishPlatform;
import dev.ryanhcode.sable.platform.SablePlatform;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.WritableLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds a {@link SubLevelContainer} to the client levels
 */
@Mixin(value = ClientLevel.class, priority = 500)
public abstract class ClientLevelMixin extends Level implements SubLevelContainerHolder {
    @Unique
    private SubLevelContainer sable$plotContainer;
    @Unique
    private boolean sable$plotContainerInitialized;

    protected ClientLevelMixin(final WritableLevelData writableLevelData, final ResourceKey<Level> resourceKey, final RegistryAccess registryAccess, final Holder<DimensionType> holder, final boolean bl, final int i) {
        super(writableLevelData, resourceKey, registryAccess, holder, bl, i);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void sable$initPlotContainer(final CallbackInfo ci) {
        if (!this.sable$plotContainerInitialized) {
            this.sable$plotContainerInitialized = true;
            this.sable$plotContainer = this.sable$createPlotContainer();
        }
    }


    @Unique
    private SubLevelContainer sable$createPlotContainer() {
        if (SablePlatform.INSTANCE.isWrappedLevel(this)) return null;
        final SubLevelContainer container;

        if (!this.isClientSide()) {
            container = new ServerSubLevelContainer(this, SubLevelContainer.DEFAULT_LOG_SIZE_LENGTH, SubLevelContainer.DEFAULT_LOG_PLOT_SIZE, SubLevelContainer.DEFAULT_ORIGIN, SubLevelContainer.DEFAULT_ORIGIN);
        } else {
            container = new ClientSubLevelContainer(this, SubLevelContainer.DEFAULT_LOG_SIZE_LENGTH, SubLevelContainer.DEFAULT_LOG_PLOT_SIZE, SubLevelContainer.DEFAULT_ORIGIN, SubLevelContainer.DEFAULT_ORIGIN);
        }

        Sable.defaultSubLevelContainerInitializer(this, container);
        SableEventPublishPlatform.INSTANCE.onSubLevelContainerReady(this, container);

        return container;
    }

    @Override
    public SubLevelContainer sable$getPlotContainer() {
        if (!this.sable$plotContainerInitialized && this.getChunkSource() != null) {
            this.sable$plotContainerInitialized = true;
            this.sable$plotContainer = this.sable$createPlotContainer();
        }
        return this.sable$plotContainer;
    }
}
