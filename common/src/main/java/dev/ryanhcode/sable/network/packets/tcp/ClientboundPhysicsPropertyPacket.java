package dev.ryanhcode.sable.network.packets.tcp;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.network.tcp.SableTCPPacket;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertiesDefinition;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertiesDefinitionLoader;
import dev.anvilcraft.lib.v2.network.packet.IClientboundPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ClientboundPhysicsPropertyPacket(PhysicsBlockPropertiesDefinition definition) implements SableTCPPacket, IClientboundPacket {
    public static final Type<ClientboundPhysicsPropertyPacket> TYPE = new CustomPacketPayload.Type<>(Sable.sablePath("physics_property"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundPhysicsPropertyPacket> CODEC = StreamCodec.composite(
            PhysicsBlockPropertiesDefinition.STREAM_CODEC, ClientboundPhysicsPropertyPacket::definition,
            ClientboundPhysicsPropertyPacket::new
    );

    @Override
    public void handleOnClient(final Player player) {
        PhysicsBlockPropertiesDefinitionLoader.applyToBlocks(this.definition);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
