package dev.ryanhcode.sable;

import dev.anvilcraft.lib.v2.config.BoundedDiscrete;
import dev.anvilcraft.lib.v2.config.CollapsibleObject;
import dev.anvilcraft.lib.v2.config.Comment;
import dev.anvilcraft.lib.v2.config.Config;
import dev.anvilcraft.lib.v2.config.ConfigScreenStyle;
import dev.anvilcraft.lib.v2.config.Slider;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder;
import dev.ryanhcode.sable.render.dynamic_shade.SableDynamicDirectionalShading;
import dev.ryanhcode.sable.render.sky_light_shadow.SableSkyLightShadows;
import dev.ryanhcode.sable.render.water_occlusion.WaterOcclusionRenderer;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLLoader;
import org.jetbrains.annotations.ApiStatus;

@Config(name = Sable.MOD_ID, type = ModConfig.Type.CLIENT, screenStyle = ConfigScreenStyle.SIDEBAR)
public final class SableClientConfig {

    public static SableClientConfig get() {
        return SableConfigs.CLIENT;
    }

    @CollapsibleObject
    @Comment("Sub-level client rendering settings")
    public RenderingSettings rendering = new RenderingSettings();

    @CollapsibleObject
    @Comment("Sub-level camera, interpolation, and client networking settings")
    public ClientNetworkingSettings client = new ClientNetworkingSettings();

    public static final class RenderingSettings {
        @Comment("Whether sub-levels should apply block shading dynamically")
        public boolean subLevelDynamicShading = true;

        @Comment("Whether sub-levels can occlude the water surface")
        public boolean subLevelWaterOcclusion = true;

        @Comment("Whether sub-levels should cast a shadow on the world")
        public boolean subLevelSkylightShadows = false;

        @Comment("Whether to draw loaded chunks on the client in the chunk debug renderer")
        public boolean debugDrawLoadedChunks = !FMLLoader.getCurrent().isProduction();

        @Comment("The renderer to use for sub-levels")
        public SubLevelRenderer.SelectedRenderer selectedRenderer = SubLevelRenderer.DEFAULT;
    }

    public static final class ClientNetworkingSettings {
        @Comment("The distance back in game-ticks that the snapshot interpolation should operate")
        @BoundedDiscrete(min = 0.0, max = 100.0)
        @Slider(step = 0.25)
        public double interpolationDelay = 1.5;

        @Comment("The zoom sensitivity for sub-level camera types")
        @BoundedDiscrete(min = 0.0, max = 100.0)
        @Slider(step = 0.05)
        public double zoomSensitivity = 0.2;

        @Comment("If Sable should attempt to establish a UDP connection with the server to receive sub-level movement data")
        public boolean attemptUdpNetworking = true;
    }

    @ApiStatus.Internal
    public static void onUpdate(final boolean notify) {
        final RenderingSettings r = get().rendering;
        boolean reloadChunks = false;

        if (SableDynamicDirectionalShading.isEnabled() != r.subLevelDynamicShading) {
            SableDynamicDirectionalShading.setIsEnabled(r.subLevelDynamicShading);
            reloadChunks = true;
        }

        if (SableSkyLightShadows.isEnabled() != r.subLevelSkylightShadows) {
            SableSkyLightShadows.setIsEnabled(r.subLevelSkylightShadows);
        }

        if (WaterOcclusionRenderer.isEnabled() != r.subLevelWaterOcclusion) {
            WaterOcclusionRenderer.setIsEnabled(r.subLevelWaterOcclusion);
        }

        final SubLevelRenderer.SelectedRenderer selected = r.selectedRenderer;
        final Minecraft mc = Minecraft.getInstance();
        if (mc != null) {
            mc.execute(() -> SubLevelRenderer.setImpl(selected));
        } else {
            SubLevelRenderer.setImpl(selected);
        }

        if (notify && reloadChunks && mc != null) {
            mc.execute(() -> {
                final ClientLevel level = mc.level;
                if (level != null) {
                    mc.levelRenderer.invalidateCompiledGeometry(level, mc.options, mc.gameRenderer.mainCamera(), mc.getBlockColors());
                    final SubLevelContainer plotContainer = ((SubLevelContainerHolder) level).sable$getPlotContainer();
                    for (final SubLevel sublevel : plotContainer.getAllSubLevels()) {
                        ((ClientSubLevel) sublevel).getRenderData().rebuild();
                    }
                }
            });
        }
    }
}
