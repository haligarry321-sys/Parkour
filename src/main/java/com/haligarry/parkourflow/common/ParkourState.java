package com.haligarry.parkourflow.common;

/** Estados de parkour. El nombre de la animacion coincide con el JSON en assets/parkourflow/player_animation. */
public enum ParkourState {
    NONE(""),
    RUN("run"),
    AIR("air"),
    HANG_IDLE("hang_idle"),
    HANG_SHIMMY("hang_shimmy"),
    PULL_UP("pull_up"),
    WALL_CLIMB("wall_climb"),
    WALL_JUMP("wall_jump"),
    VAULT("vault"),
    SLIDE("slide"),
    ROLL("roll");

    private static final ParkourState[] VALUES = values();

    private final String animation;

    ParkourState(String animation) {
        this.animation = animation;
    }

    public String animation() {
        return animation;
    }

    public byte id() {
        return (byte) ordinal();
    }

    public static ParkourState byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : NONE;
    }

    public boolean isHanging() {
        return this == HANG_IDLE || this == HANG_SHIMMY;
    }

    /** Estados en los que el mod controla por completo el movimiento del jugador. */
    public boolean controlsMovement() {
        return isHanging() || this == PULL_UP || this == WALL_CLIMB || this == SLIDE;
    }

    /** Estados que el cliente puede mandar al servidor (RUN y AIR son solo visuales). */
    public boolean isNetworked() {
        return this != RUN && this != AIR;
    }

    /** Estados en los que la distancia de caida del servidor se debe reiniciar. */
    public boolean resetsFall() {
        return isHanging() || this == PULL_UP || this == WALL_CLIMB;
    }
}
