package com.haligarry.parkourflow.client;

import com.haligarry.parkourflow.ParkourConfig;
import com.haligarry.parkourflow.ParkourFlow;
import com.haligarry.parkourflow.common.ParkourState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Tecla de activar/desactivar y reparto de animaciones a todos los jugadores visibles. */
@Mod.EventBusSubscriber(modid = ParkourFlow.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();

        while (ClientSetup.TOGGLE.consumeClick()) {
            boolean now = !ParkourConfig.ENABLED.get();
            ParkourConfig.ENABLED.set(now);
            if (mc.player != null) {
                mc.player.displayClientMessage(Component.translatable(
                        now ? "message.parkourflow.enabled" : "message.parkourflow.disabled"), true);
            }
        }

        if (!ClientParkourState.animLibLoaded) return;
        if (mc.level == null || mc.player == null) {
            AnimationBridge.clear();
            return;
        }

        boolean enabled = ParkourConfig.ENABLED.get();
        for (AbstractClientPlayer player : mc.level.players()) {
            ParkourState state = ParkourState.NONE;
            if (enabled) {
                state = player == mc.player ? ParkourController.state : ClientParkourState.getRemote(player.getId());
                if (state == ParkourState.NONE) {
                    state = visualState(player);
                }
            }
            AnimationBridge.apply(player, state);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientParkourState.clear();
        if (ClientParkourState.animLibLoaded) {
            AnimationBridge.clear();
        }
    }

    /** Animaciones puramente visuales (correr y caer), calculadas igual para todos los jugadores. */
    private static ParkourState visualState(AbstractClientPlayer player) {
        if (player.isPassenger() || player.isSleeping() || player.isSwimming() || player.isInWater()
                || player.isFallFlying() || player.isSpectator()) {
            return ParkourState.NONE;
        }
        Vec3 v = player.getDeltaMovement();
        double horizontal = Math.sqrt(v.x * v.x + v.z * v.z);
        if (player.onGround()) {
            return player.isSprinting() && horizontal > 0.1 && !player.isCrouching()
                    ? ParkourState.RUN : ParkourState.NONE;
        }
        if (player.fallDistance > 2.5F || v.y < -0.75) {
            return ParkourState.AIR;
        }
        return ParkourState.NONE;
    }
}
