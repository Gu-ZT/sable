package dev.ryanhcode.sable;

import dev.anvilcraft.lib.v2.config.BoundedDiscrete;
import dev.anvilcraft.lib.v2.config.CollapsibleObject;
import dev.anvilcraft.lib.v2.config.Comment;
import dev.anvilcraft.lib.v2.config.Config;
import dev.anvilcraft.lib.v2.config.ConfigScreenStyle;
import dev.anvilcraft.lib.v2.config.Slider;
import net.neoforged.fml.config.ModConfig;

@Config(name = Sable.MOD_ID, type = ModConfig.Type.LOCAL, screenStyle = ConfigScreenStyle.SIDEBAR)
public final class SableConfig {

    public static SableConfig get() {
        return SableConfigs.COMMON;
    }

    @CollapsibleObject
    @Comment("Sub-level simulation, splitting, tracking, and lifecycle settings")
    public SubLevelSettings subLevel = new SubLevelSettings();

    @CollapsibleObject
    @Comment("Sub-level punching impulse and cooldown settings")
    public PunchSettings punching = new PunchSettings();

    @CollapsibleObject
    @Comment("Sable UDP networking settings")
    public NetworkingSettings networking = new NetworkingSettings();

    @CollapsibleObject
    @Comment("Sable serialization and saving logging settings")
    public LoggingSettings logging = new LoggingSettings();

    public static final class SubLevelSettings {
        @Comment("Whether sub-levels can split when parts are separated")
        public boolean subLevelSplitting = true;

        @Comment("Sub-level splitting heatmap steps that take place per tick")
        @BoundedDiscrete(min = 1, max = 10000)
        public int subLevelSplittingHeatmapSteps = 200;

        @Comment("The distance to network sub-levels to players at")
        @BoundedDiscrete(min = 1.0, max = 4096.0)
        public double subLevelTrackingRange = 320.0;

        @Comment("Keeps sub-levels with intersecting players from unloading at all")
        public boolean subLevelsWithPlayersCannotUnload = true;

        @Comment("The minimum y coordinate sub-levels can exist at")
        public double subLevelRemoveMin = -10_000.0;

        @Comment("The maximum y coordinate sub-levels can exist at")
        public double subLevelRemoveMax = 100_000.0;

        @Comment("The fraction of velocity that is retained when a sub-level is loaded in (0.0 = none, 1.0 = 100%)")
        @BoundedDiscrete(min = 0.0, max = 1.0)
        @Slider(step = 0.05)
        public double velocityRetainedOnLoad = 0.9;
    }

    public static final class PunchSettings {
        @Comment("The strength multiplier applied to sub-level punching impulses")
        @BoundedDiscrete(min = 0.0, max = 100.0)
        public double subLevelPunchStrengthMultiplier = 2.1;

        @Comment("The strength multiplier applied to the vertical component of downward sub-level punching impulses")
        @BoundedDiscrete(min = 0.0, max = 100.0)
        public double subLevelPunchDownwardStrengthMultiplier = 0.175;

        @Comment("The cooldown in ticks between sub-level punches")
        @BoundedDiscrete(min = 0, max = 200)
        public int subLevelPunchCooldownTicks = 3;
    }

    public static final class NetworkingSettings {
        @Comment("If the entire Sable UDP Networking pipeline should be disabled")
        public boolean disableUdpPipeline = false;

        @Comment("If Sable should attempt to authenticate with clients and send them sub-level movement data over UDP")
        public boolean attemptUdpNetworking = true;
    }

    public static final class LoggingSettings {
        @Comment("If Sable should log when saving sub-levels for a dimension")
        public boolean subLevelSavingLogMessage = true;

        @Comment("If Sable should use verbose logging for its serialization system and the holding chunk-map")
        public boolean verboseSerializationLogging = false;
    }
}
