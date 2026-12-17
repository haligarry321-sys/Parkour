package com.haligarry.parkourflow.network;

import com.haligarry.parkourflow.common.ServerEvents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: el jugador se agacho en el aire, si aterriza ahora rueda y recibe menos dano. */
public record RollArmPacket() {

    public static void encode(RollArmPacket msg, FriendlyByteBuf buf) {
    }

    public static RollArmPacket decode(FriendlyByteBuf buf) {
        return new RollArmPacket();
    }

    public static void handle(RollArmPacket msg, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();
            if (sender != null) {
                ServerEvents.armRoll(sender);
            }
        });
        ctx.setPacketHandled(true);
    }
}
