package com.haligarry.parkourflow.client;

import com.haligarry.parkourflow.ParkourConfig;
import com.haligarry.parkourflow.ParkourFlow;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Dibuja el cuerpo del jugador (torso y piernas) en primera persona.
 *
 * Minecraft no renderiza al jugador de la camara, asi que lo dibujamos nosotros a mano despues de las entidades,
 * ligeramente hacia atras para que la camara no quede dentro del torso. La cabeza y los brazos se ocultan en esta
 * pasada: los brazos los dibuja Player Animator (en la pasada de la mano) con la animacion actual.
 */
@Mod.EventBusSubscriber(modid = ParkourFlow.MODID, value = Dist.CLIENT)
public final class FirstPersonBody {
    /** Cuanto se retrasa el cuerpo respecto a la camara (en bloques). */
    private static final double BACK_OFFSET = 0.3;

    private static boolean rendering;

    private FirstPersonBody() {}

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        if (!ParkourConfig.ENABLED.get() || !ParkourConfig.FIRST_PERSON_BODY.get()) return;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        Camera camera = event.getCamera();
        if (player == null || camera.isDetached() || camera.getEntity() != player) return;
        if (player.isSpectator() || player.isSleeping() || player.isInvisible()) return;

        float partial = event.getPartialTick();
        Vec3 cam = camera.getPosition();
        float yaw = Mth.lerp(partial, player.yRotO, player.getYRot());
        double yawRad = Math.toRadians(yaw);

        double x = Mth.lerp((double) partial, player.xOld, player.getX()) - cam.x + Math.sin(yawRad) * BACK_OFFSET;
        double y = Mth.lerp((double) partial, player.yOld, player.getY()) - cam.y;
        double z = Mth.lerp((double) partial, player.zOld, player.getZ()) - cam.z - Math.cos(yawRad) * BACK_OFFSET;

        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        rendering = true;
        try {
            dispatcher.render(player, x, y, z, yaw, partial, event.getPoseStack(), buffers,
                    dispatcher.getPackedLightCoords(player, partial));
            buffers.endBatch();
        } finally {
            rendering = false;
        }
    }

    /** Oculta cabeza y brazos justo antes de dibujar (despues de que el renderer reinicie la visibilidad). */
    @SubscribeEvent
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        if (!rendering) return;
        if (event.getRenderer().getModel() instanceof PlayerModel<?> model) {
            model.head.visible = false;
            model.hat.visible = false;
            model.leftArm.visible = false;
            model.rightArm.visible = false;
            model.leftSleeve.visible = false;
            model.rightSleeve.visible = false;
        }
    }
}
