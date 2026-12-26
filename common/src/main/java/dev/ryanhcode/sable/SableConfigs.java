package dev.ryanhcode.sable;

import org.jetbrains.annotations.ApiStatus;

/**
 * Holds registered AnvilLib config instances outside the {@code @Config} POJO classes so
 * {@link dev.anvilcraft.lib.v2.config.ConfigManager} does not attempt to serialize static fields.
 */
@ApiStatus.Internal
public final class SableConfigs {

    public static SableConfig COMMON = new SableConfig();
    public static SableServerConfig SERVER = new SableServerConfig();
    public static SableClientConfig CLIENT = new SableClientConfig();

    private SableConfigs() {
    }
}
