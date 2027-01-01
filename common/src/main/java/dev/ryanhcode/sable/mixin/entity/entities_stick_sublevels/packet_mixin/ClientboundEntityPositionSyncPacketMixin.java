package dev.ryanhcode.sable.mixin.entity.entities_stick_sublevels.packet_mixin;

import dev.ryanhcode.sable.mixinterface.entity.entities_stick_sublevels.packet_mixin.PacketActuallyInSubLevelExtension;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Networks the {@code sable$actuallyInSubLevel} flag on {@link ClientboundEntityPositionSyncPacket}
 * so clients distinguish sub-level-local entity positions from world-space positions.
 */
@Mixin(ClientboundEntityPositionSyncPacket.class)
public class ClientboundEntityPositionSyncPacketMixin implements PacketActuallyInSubLevelExtension {

    @Shadow
    @Final
    @Mutable
    public static StreamCodec<FriendlyByteBuf, ClientboundEntityPositionSyncPacket> STREAM_CODEC;

    @Unique
    private boolean sable$actuallyInSubLevel;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void sable$wrapStreamCodec(final CallbackInfo ci) {
        final StreamCodec<FriendlyByteBuf, ClientboundEntityPositionSyncPacket> delegate = STREAM_CODEC;
        STREAM_CODEC = new StreamCodec<>() {
            @Override
            public ClientboundEntityPositionSyncPacket decode(final FriendlyByteBuf buf) {
                final ClientboundEntityPositionSyncPacket packet = delegate.decode(buf);
                ((PacketActuallyInSubLevelExtension) (Object) packet).sable$setActuallyInSubLevel(buf.readBoolean());
                return packet;
            }

            @Override
            public void encode(final FriendlyByteBuf buf, final ClientboundEntityPositionSyncPacket packet) {
                delegate.encode(buf, packet);
                buf.writeBoolean(((PacketActuallyInSubLevelExtension) (Object) packet).sable$isActuallyInSubLevel());
            }
        };
    }

    @Override
    public void sable$setActuallyInSubLevel(final boolean actuallyInSubLevel) {
        this.sable$actuallyInSubLevel = actuallyInSubLevel;
    }

    @Override
    public boolean sable$isActuallyInSubLevel() {
        return this.sable$actuallyInSubLevel;
    }
}
