package com.haligarry.parkourflow.client;

import com.haligarry.parkourflow.network.ParkourNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

/** Envio de paquetes al servidor solo si este tiene el mod instalado (si no, el parkour es solo local). */
public final class ClientNetwork {
    private ClientNetwork() {}

    public static void send(Object message) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection != null && ParkourNetwork.CHANNEL.isRemotePresent(connection.getConnection())) {
            ParkourNetwork.CHANNEL.sendToServer(message);
        }
    }
}
