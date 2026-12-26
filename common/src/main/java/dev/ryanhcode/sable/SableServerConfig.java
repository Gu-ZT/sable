package dev.ryanhcode.sable;

import dev.anvilcraft.lib.v2.config.BoundedDiscrete;
import dev.anvilcraft.lib.v2.config.Comment;
import dev.anvilcraft.lib.v2.config.Config;
import dev.anvilcraft.lib.v2.config.ConfigScreenStyle;
import dev.anvilcraft.lib.v2.config.Slider;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.physics.config.PhysicsConfigData;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.ApiStatus;

@Config(name = Sable.MOD_ID, type = ModConfig.Type.SYNCED, screenStyle = ConfigScreenStyle.SIDEBAR)
public final class SableServerConfig {

    public static SableServerConfig INSTANCE = new SableServerConfig();

    @Comment("How many times the physics simulation is stepped in every game tick. Higher values increase accuracy at the cost of performance.")
    @BoundedDiscrete(min = 1, max = 10)
    @Slider(step = 1)
    public int subLevelSubstepsPerTick = 2;

    @Comment("Prunes and deletes empty sub-level storage files. Experimental.")
    public boolean subLevelStoragePruning = false;

    @ApiStatus.Internal
    public static void onReload() {
        final MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }

        server.execute(() -> {
            for (final ServerLevel level : server.getAllLevels()) {
                final ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
                if (container == null) {
                    continue;
                }
                final SubLevelPhysicsSystem physicsSystem = container.physicsSystem();
                final PhysicsConfigData config = physicsSystem.getConfig();
                config.updateFromConfig();
                physicsSystem.getPipeline().updateConfigFrom(config);
            }
        });
    }
}
