package com.haligarry.parkourflow.client;

import com.haligarry.parkourflow.common.ParkourState;

import java.util.HashMap;
import java.util.Map;

/** Estado de parkour de los OTROS jugadores (recibido del servidor). No usa la libreria de animaciones. */
public final class ClientParkourState {
    /** true si Player Animator esta instalado y se pudo registrar la capa de animacion. */
    public static boolean animLibLoaded = false;

    private static final Map<Integer, ParkourState> REMOTE = new HashMap<>();

    private ClientParkourState() {}

    public static void setRemote(int entityId, ParkourState state) {
        if (state == ParkourState.NONE) {
            REMOTE.remove(entityId);
        } else {
            REMOTE.put(entityId, state);
        }
    }

    public static ParkourState getRemote(int entityId) {
        return REMOTE.getOrDefault(entityId, ParkourState.NONE);
    }

    public static void clear() {
        REMOTE.clear();
    }
}
