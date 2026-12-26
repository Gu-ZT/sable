package dev.ryanhcode.sable.neoforge;

import dev.anvilcraft.lib.v2.config.ConfigManager;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.SableClient;
import dev.ryanhcode.sable.SableClientConfig;
import dev.ryanhcode.sable.SableConfigs;
import dev.ryanhcode.sable.physics.config.FloatingBlockMaterialDataHandler;
import dev.ryanhcode.sable.sublevel.render.dispatcher.SubLevelRenderDispatcher;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Sable.MOD_ID, dist = Dist.CLIENT)
public final class SableNeoForgeClient {

    public SableNeoForgeClient(final ModContainer modContainer, final IEventBus modBus) {
        final IEventBus neoBus = NeoForge.EVENT_BUS;

        SableClient.init();

        SableConfigs.CLIENT = ConfigManager.register(Sable.MOD_ID, SableClientConfig::new);
        modBus.addListener(EventPriority.LOW, (ModConfigEvent.Loading event) -> SableClientConfig.onUpdate(false));
        modBus.addListener(EventPriority.LOW, (ModConfigEvent.Reloading event) -> SableClientConfig.onUpdate(true));
        neoBus.<ClientPlayerNetworkEvent.LoggingOut>addListener(event -> {
            if (event.getPlayer() != null) { // LoggingOut may fire when logging in
                FloatingBlockMaterialDataHandler.clearMaterials();
            }
        });
        modBus.<AddClientReloadListenersEvent>addListener(event -> event.addListener(Sable.sablePath("sublevel_render_dispatcher"), SubLevelRenderDispatcher.get()));

        SableNeoForge.INTEGRATIONS.loadAllClientIntegrations();
    }
}
