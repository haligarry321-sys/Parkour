package com.haligarry.parkourflow.network;

import com.haligarry.parkourflow.common.ParkourState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

/** Cliente -> servidor: el jugador cambio de estado de parkour. */
public record StatePacket(byte state) {

    public static void encode(StatePacket msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.state);
    }

    public static StatePacket decode(FriendlyByteBuf buf) {
        return new StatePacket(buf.readByte());
    }

    public static void handle(StatePacket msg, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();
            if (sender == null) {
                return;
            }
            ParkourState state = ParkourState.byId(msg.state);
            if (!state.isNetworked()) {
                state = ParkourState.NONE;
            }
            // El servidor acumula distancia de caida mientras el jugador esta colgado/trepando:
            // sin esto, al subir al borde recibiria dano de caida.
            if (state.resetsFall()) {
                sender.resetFallDistance();
            }
            ParkourNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> sender),
                    new BroadcastPacket(sender.getId(), state.id()));
        });
        ctx.setPacketHandled(true);
    }
}
