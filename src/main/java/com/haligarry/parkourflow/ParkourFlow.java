package com.haligarry.parkourflow;

import com.haligarry.parkourflow.network.ParkourNetwork;
import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(ParkourFlow.MODID)
public class ParkourFlow {
    public static final String MODID = "parkourflow";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ParkourFlow() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ParkourConfig.CLIENT_SPEC);
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::commonSetup);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ParkourNetwork::register);
    }
}
