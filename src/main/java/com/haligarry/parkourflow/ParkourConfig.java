package com.haligarry.parkourflow;

import net.minecraftforge.common.ForgeConfigSpec;

/** Opciones del cliente (archivo config/parkourflow-client.toml). */
public final class ParkourConfig {
    public static final ForgeConfigSpec CLIENT_SPEC;

    public static final ForgeConfigSpec.BooleanValue ENABLED;
    public static final ForgeConfigSpec.BooleanValue LEDGE_GRAB;
    public static final ForgeConfigSpec.BooleanValue WALL_CLIMB;
    public static final ForgeConfigSpec.BooleanValue VAULT;
    public static final ForgeConfigSpec.BooleanValue SLIDE;
    public static final ForgeConfigSpec.BooleanValue ROLL;
    public static final ForgeConfigSpec.IntValue CLIMB_TICKS;
    public static final ForgeConfigSpec.BooleanValue FIRST_PERSON_BODY;
    public static final ForgeConfigSpec.BooleanValue CAMERA_EFFECTS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("general");
        ENABLED = b.comment("Activa o desactiva todo el parkour (tambien con la tecla P).")
                .define("enabled", true);
        b.pop();

        b.push("movement");
        LEDGE_GRAB = b.comment("Colgarse de los bordes en el aire manteniendo la tecla de salto.")
                .define("ledgeGrab", true);
        WALL_CLIMB = b.comment("Trepar paredes de 2 o mas bloques saltando contra ellas.")
                .define("wallClimb", true);
        VAULT = b.comment("Saltar obstaculos de 1 bloque corriendo (vault).")
                .define("vault", true);
        SLIDE = b.comment("Deslizarse al agacharse mientras corres.")
                .define("slide", true);
        ROLL = b.comment("Rodar al caer: agachate justo antes de tocar el suelo y reduces el dano de caida.")
                .define("roll", true);
        CLIMB_TICKS = b.comment("Duracion maxima (en ticks, 20 = 1 segundo) de la trepada de pared.")
                .defineInRange("climbTicks", 24, 6, 120);
        b.pop();

        b.push("visuals");
        FIRST_PERSON_BODY = b.comment("Muestra tu cuerpo (torso y piernas) en primera persona.")
                .define("firstPersonBody", true);
        CAMERA_EFFECTS = b.comment("Efectos de camara (giro al rodar, inclinacion al deslizarte, balanceo al colgarte...).")
                .define("cameraEffects", true);
        b.pop();

        CLIENT_SPEC = b.build();
    }

    private ParkourConfig() {}
}
