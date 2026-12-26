package dev.ryanhcode.sable.network.tcp;

import dev.anvilcraft.lib.v2.network.register.NetworkRegistrar;
import dev.ryanhcode.sable.Sable;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

public final class SableTCPPackets {

    @FunctionalInterface
    public interface PacketSink {
        void send(CustomPacketPayload payload);

        default void sendPacket(final CustomPacketPayload payload) {
            this.send(payload);
        }

        default void sendPacket(final CustomPacketPayload... payloads) {
            for (final CustomPacketPayload payload : payloads) {
                this.send(payload);
            }
        }
    }

    public static void registerPayloads(final RegisterPayloadHandlersEvent event) {
        NetworkRegistrar.register(event.registrar("1"), Sable.MOD_ID);
    }

    public static PacketSink player(final ServerPlayer player) {
        return payload -> PacketDistributor.sendToPlayer(player, payload);
    }

    public static PacketSink server() {
        return ClientPacketDistributor::sendToServer;
    }

    public static PacketSink of(final Consumer<CustomPacketPayload> consumer) {
        return consumer::accept;
    }
}
