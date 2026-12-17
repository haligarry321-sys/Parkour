package com.haligarry.parkourflow.network;

import com.haligarry.parkourflow.ParkourFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ParkourNetwork {
    private static final String PROTOCOL = "1";

    /** Acepta servidores sin el mod: en ese caso el parkour funciona solo para ti. */
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ParkourFlow.MODID, "main"),
            () -> PROTOCOL,
            NetworkRegistry.acceptMissingOr(PROTOCOL),
            NetworkRegistry.acceptMissingOr(PROTOCOL));

    private ParkourNetwork() {}

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, StatePacket.class,
                StatePacket::encode, StatePacket::decode, StatePacket::handle);
        CHANNEL.registerMessage(id++, RollArmPacket.class,
                RollArmPacket::encode, RollArmPacket::decode, RollArmPacket::handle);
        CHANNEL.registerMessage(id++, BroadcastPacket.class,
                BroadcastPacket::encode, BroadcastPacket::decode, BroadcastPacket::handle);
    }
}
