package com.haligarry.parkourflow.common;

import com.haligarry.parkourflow.ParkourFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Logica del lado servidor: reduce el dano de caida cuando el jugador rueda. */
@Mod.EventBusSubscriber(modid = ParkourFlow.MODID)
public final class ServerEvents {
    /** Ticks de juego durante los que un "roll" armado sigue valido. */
    private static final int ROLL_WINDOW = 16;
    private static final float ROLL_DAMAGE_MULTIPLIER = 0.2F;

    private static final Map<UUID, Long> ARMED = new HashMap<>();

    private ServerEvents() {}

    public static void armRoll(ServerPlayer player) {
        ARMED.put(player.getUUID(), player.level().getGameTime() + ROLL_WINDOW);
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Long until = ARMED.remove(player.getUUID());
        if (until != null && player.level().getGameTime() <= until) {
            event.setDamageMultiplier(event.getDamageMultiplier() * ROLL_DAMAGE_MULTIPLIER);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ARMED.remove(event.getEntity().getUUID());
    }
}
