package com.haligarry.parkourflow.client;

import com.haligarry.parkourflow.ParkourFlow;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ParkourFlow.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    public static final KeyMapping TOGGLE = new KeyMapping(
            "key.parkourflow.toggle",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_P,
            "key.categories.parkourflow");

    private ClientSetup() {}

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            try {
                // Player Animator es opcional: si no esta, el movimiento funciona pero sin animaciones.
                Class.forName("dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess");
                AnimationBridge.registerLayer();
                ClientParkourState.animLibLoaded = true;
                ParkourFlow.LOGGER.info("Parkour Flow: Player Animator detected, animations enabled");
            } catch (ClassNotFoundException e) {
                ParkourFlow.LOGGER.warn("Parkour Flow: Player Animator is NOT installed, animations disabled");
            } catch (Throwable t) {
                ParkourFlow.LOGGER.error("Parkour Flow: could not register the animation layer", t);
            }
        });
    }
}
