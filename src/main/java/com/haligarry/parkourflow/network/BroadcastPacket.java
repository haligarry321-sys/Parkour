package com.haligarry.parkourflow.network;

import com.haligarry.parkourflow.client.ClientParkourState;
import com.haligarry.parkourflow.common.ParkourState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> clientes cercanos: el estado de parkour de otro jugador (para que vean su animacion). */
public record BroadcastPacket(int entityId, byte state) {

    public static void encode(BroadcastPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeByte(msg.state);
    }

    public static BroadcastPacket decode(FriendlyByteBuf buf) {
        return new BroadcastPacket(buf.readVarInt(), buf.readByte());
    }

    public static void handle(BroadcastPacket msg, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientParkourState.setRemote(msg.entityId, ParkourState.byId(msg.state))));
        ctx.setPacketHandled(true);
    }
}
