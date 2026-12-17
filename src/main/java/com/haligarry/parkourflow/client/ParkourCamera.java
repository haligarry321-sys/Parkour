package com.haligarry.parkourflow.client;

import com.haligarry.parkourflow.ParkourConfig;
import com.haligarry.parkourflow.ParkourFlow;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Efectos de camara en primera persona: giro al rodar, inclinacion al deslizarse, balanceo al colgarse... */
@Mod.EventBusSubscriber(modid = ParkourFlow.MODID, value = Dist.CLIENT)
public final class ParkourCamera {
    private ParkourCamera() {}

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!ParkourConfig.ENABLED.get() || !ParkourConfig.CAMERA_EFFECTS.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson()) return;

        float t = ParkourController.stateTicks + (float) event.getPartialTick();
        switch (ParkourController.state) {
            case ROLL -> {
                float progress = Mth.clamp(t / 14.0F, 0.0F, 1.0F);
                float eased = progress * progress * (3.0F - 2.0F * progress);
                event.setPitch(event.getPitch() + 360.0F * eased);
                event.setRoll(event.getRoll() + Mth.sin(progress * Mth.PI) * 4.0F);
            }
            case SLIDE -> event.setRoll(event.getRoll() + 4.0F * Mth.clamp(t / 4.0F, 0.0F, 1.0F));
            case HANG_SHIMMY -> event.setRoll(event.getRoll() + Mth.sin(t * 0.5F) * 1.6F);
            case HANG_IDLE -> event.setRoll(event.getRoll() + Mth.sin(t * 0.12F) * 0.6F);
            case WALL_CLIMB -> event.setRoll(event.getRoll() + Mth.sin(t * 0.8F) * 1.2F);
            case PULL_UP -> event.setPitch(event.getPitch()
                    + Mth.sin(Mth.clamp(t / 16.0F, 0.0F, 1.0F) * Mth.PI) * 12.0F);
            case VAULT -> event.setPitch(event.getPitch()
                    + Mth.sin(Mth.clamp(t / 12.0F, 0.0F, 1.0F) * Mth.PI) * 6.0F);
            default -> { }
        }
    }
}
