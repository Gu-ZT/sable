package dev.ryanhcode.sable.neoforge;

import dev.anvilcraft.lib.v2.config.ConfigManager;
import dev.anvilcraft.lib.v2.integration.IntegrationManager;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.SableCommonEvents;
import dev.ryanhcode.sable.SableConfig;
import dev.ryanhcode.sable.SableConfigs;
import dev.ryanhcode.sable.SableServerConfig;
import dev.ryanhcode.sable.api.command.SubLevelArgumentType;
import dev.ryanhcode.sable.api.physics.force.ForceGroups;
import dev.ryanhcode.sable.command.SableCommand;
import dev.ryanhcode.sable.command.Vec3ArgumentAbsolute;
import dev.ryanhcode.sable.command.argument.SubLevelSelectorModifiers;
import dev.ryanhcode.sable.index.SableAttributes;
import dev.ryanhcode.sable.network.tcp.SableTCPPackets;
import dev.ryanhcode.sable.physics.config.FloatingBlockMaterialDataHandler;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertiesDefinitionLoader;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyTypes;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import dev.ryanhcode.sable.sublevel.system.ticket.PhysicsChunkTicketManager;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.CrashReportCallables;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Sable.MOD_ID)
public final class SableNeoForge {
    public static final IntegrationManager INTEGRATIONS = new IntegrationManager(Sable.MOD_ID);

    public SableNeoForge(final ModContainer modContainer, final IEventBus modBus) {
        Sable.init();

        ForceGroups.register(modBus);
        PhysicsBlockPropertyTypes.register(modBus);
        modBus.addListener(SableTCPPackets::registerPayloads);

        final IEventBus neoBus = NeoForge.EVENT_BUS;
        neoBus.addListener(this::registerCommand);
        neoBus.addListener(this::registerReloadListeners);
        modBus.addListener(this::serverSetup);
        neoBus.addListener(this::syncDataPack);

        SubLevelSelectorModifiers.registerModifiers();

        final DeferredRegister<Attribute> attributes = DeferredRegister.create(Registries.ATTRIBUTE, Sable.MOD_ID);
        SableAttributes.PUNCH_STRENGTH = attributes.register(SableAttributes.PUNCH_STRENGTH_NAME, () -> SableAttributes.PUNCH_STRENGTH_ATTRIBUTE);
        SableAttributes.PUNCH_COOLDOWN = attributes.register(SableAttributes.PUNCH_COOLDOWN_NAME, () -> SableAttributes.PUNCH_COOLDOWN_ATTRIBUTE);
        attributes.register(modBus);

        final DeferredRegister<TicketType> ticketTypes = DeferredRegister.create(Registries.TICKET_TYPE, Sable.MOD_ID);
        ticketTypes.register("sable_sub_level_loaded", () -> PhysicsChunkTicketManager.SUB_LEVEL_LOADED_TICKET_TYPE);
        ticketTypes.register(modBus);

        final DeferredRegister<SerializableArgument.Type<?>> argumentTypes = DeferredRegister.create(Registries.COMMAND_ARGUMENT_TYPE, Sable.MOD_ID);
        argumentTypes.register("sub_level", () -> SubLevelArgumentType.TYPE);
        argumentTypes.register("vec3_absolute", () -> Vec3ArgumentAbsolute.TYPE);
        argumentTypes.register(modBus);

        SableConfigs.COMMON = ConfigManager.register(Sable.MOD_ID, SableConfig::new);
        SableConfigs.SERVER = ConfigManager.register(Sable.MOD_ID, SableServerConfig::new);
        modBus.addListener(EventPriority.LOW, (ModConfigEvent.Reloading event) -> SableServerConfig.onReload());

        INTEGRATIONS.compileContent();
        INTEGRATIONS.loadAllIntegrations();

        CrashReportCallables.registerHeader(Sable::getCrashHeader);
    }

    public void registerReloadListeners(final AddServerReloadListenersEvent event) {
        event.addListener(Sable.sablePath("physics_block_properties"), PhysicsBlockPropertiesDefinitionLoader.INSTANCE);
        event.addListener(Sable.sablePath("dimension_physics"), DimensionPhysicsData.ReloadListener.INSTANCE);
        event.addListener(Sable.sablePath("floating_materials"), FloatingBlockMaterialDataHandler.ReloadListener.INSTANCE);
    }

    private void serverSetup(final FMLCommonSetupEvent event) {
        SableAttributes.register();
    }

    private void registerCommand(final RegisterCommandsEvent event) {
        SableCommand.register(event.getDispatcher(), event.getBuildContext());
    }

    private void syncDataPack(final OnDatapackSyncEvent event) {
        SableCommonEvents.syncDataPacket(payload -> event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, payload)));
    }
}
