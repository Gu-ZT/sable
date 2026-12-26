package dev.ryanhcode.sable.network.tcp;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Marker interface for Sable TCP custom payload packets.
 * Concrete packets implement AnvilLib's {@link dev.anvilcraft.lib.v2.network.packet.IClientboundPacket}
 * or {@link dev.anvilcraft.lib.v2.network.packet.IServerboundPacket} directly so {@code NetworkRegistrar} discovers them.
 */
public interface SableTCPPacket extends CustomPacketPayload {
}
