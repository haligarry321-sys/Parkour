#!/usr/bin/env python3
"""
Genera las animaciones del jugador (formato JSON de Emotecraft / Player Animator).

Uso:  python3 tools/gen_animations.py

Convenciones (radianes, igual que el modelo del jugador de Minecraft):
  - pitch NEGATIVO en brazos/piernas = el extremo libre va hacia ADELANTE (arriba para los brazos).
  - pitch POSITIVO en el torso = se inclina hacia adelante.
  - bend = flexion (codo / rodilla).
  - roll = abrir/cerrar lateralmente.
Si una pose se ve rara en el juego, ajusta los numeros aqui y vuelve a generar.
"""
import json
import math
import os

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..",
                   "src", "main", "resources", "assets", "parkourflow", "player_animation")
TAU = math.tau
PI = math.pi


def lerp(a, b, t):
    return a + (b - a) * t


def pw(points, u):
    """Interpolacion suave por tramos entre puntos de control [(u, valor), ...]."""
    if u <= points[0][0]:
        return points[0][1]
    for (u0, v0), (u1, v1) in zip(points, points[1:]):
        if u <= u1:
            k = (u - u0) / (u1 - u0)
            k = k * k * (3 - 2 * k)
            return lerp(v0, v1, k)
    return points[-1][1]


def part(**kw):
    return {k: round(v, 4) for k, v in kw.items() if v is not None}


# ----------------------------------------------------------------------------------------
# Animaciones en bucle: f(t) con t en ticks, periodo n
# ----------------------------------------------------------------------------------------

def hang_idle(t, n=40):
    s = math.sin(TAU * t / n)
    return {
        "rightArm": part(pitch=-2.85 + 0.04 * s, roll=0.10),
        "leftArm": part(pitch=-2.85 - 0.04 * s, roll=-0.10),
        "torso": part(pitch=0.06, roll=0.03 * s),
        "rightLeg": part(pitch=0.20 + 0.08 * s, bend=0.25),
        "leftLeg": part(pitch=0.05 - 0.08 * s, bend=0.35),
    }


def hang_shimmy(t, n=20):
    p = TAU * t / n
    return {
        "rightArm": part(pitch=-2.85 + 0.12 * math.sin(p), roll=0.10 + 0.10 * math.cos(p)),
        "leftArm": part(pitch=-2.85 - 0.12 * math.sin(p), roll=-0.10 - 0.10 * math.cos(p)),
        "torso": part(pitch=0.05, roll=0.10 * math.sin(p)),
        "rightLeg": part(pitch=0.20 + 0.25 * math.sin(p), bend=0.40),
        "leftLeg": part(pitch=0.20 - 0.25 * math.sin(p), bend=0.40),
    }


def wall_climb(t, n=24):
    p = TAU * t / n
    return {
        "rightArm": part(pitch=-2.6 + 0.55 * math.sin(p), bend=0.5 + 0.5 * max(0.0, -math.sin(p))),
        "leftArm": part(pitch=-2.6 - 0.55 * math.sin(p), bend=0.5 + 0.5 * max(0.0, math.sin(p))),
        "torso": part(pitch=0.05, roll=0.05 * math.sin(p)),
        "rightLeg": part(pitch=-0.35 - 0.45 * math.sin(p), bend=0.8 + 0.5 * max(0.0, math.sin(p))),
        "leftLeg": part(pitch=-0.35 + 0.45 * math.sin(p), bend=0.8 + 0.5 * max(0.0, -math.sin(p))),
    }


def slide(t, n=12):
    w = 0.03 * math.sin(TAU * t / n)
    return {
        "torso": part(pitch=-0.75 + w),
        "rightArm": part(pitch=0.5 + w, roll=0.35),
        "leftArm": part(pitch=0.2 - w, roll=-0.45),
        "rightLeg": part(pitch=-1.35, bend=0.1),
        "leftLeg": part(pitch=-1.2, bend=0.5),
    }


def run(t, n=16):
    p = TAU * t / n
    s = math.sin(p)
    return {
        "torso": part(pitch=0.22 + 0.03 * math.cos(2 * p), yaw=0.12 * s),
        "rightArm": part(pitch=-0.25 + 0.85 * s, bend=1.2),
        "leftArm": part(pitch=-0.25 - 0.85 * s, bend=1.2),
        "rightLeg": part(pitch=0.10 - 0.95 * s, bend=0.25 + 0.85 * max(0.0, -s)),
        "leftLeg": part(pitch=0.10 + 0.95 * s, bend=0.25 + 0.85 * max(0.0, s)),
    }


def air(t, n=20):
    p = TAU * t / n
    return {
        "torso": part(pitch=0.10),
        "rightArm": part(pitch=-1.2 + 0.3 * math.sin(p), roll=0.9 + 0.2 * math.cos(p)),
        "leftArm": part(pitch=-1.2 - 0.3 * math.sin(p), roll=-0.9 - 0.2 * math.cos(p)),
        "rightLeg": part(pitch=-0.6 + 0.3 * math.sin(p), bend=0.9),
        "leftLeg": part(pitch=0.3 - 0.3 * math.sin(p), bend=0.5),
    }


# ----------------------------------------------------------------------------------------
# Animaciones de una sola vez: f(t) con t en ticks, duracion n
# ----------------------------------------------------------------------------------------

def pull_up(t, n=16):
    u = t / n
    arm_pitch = [(0, -2.85), (0.3, -2.0), (0.55, -1.2), (0.8, -0.6), (1, -0.15)]
    arm_bend = [(0, 0.0), (0.3, 1.3), (0.55, 1.9), (0.8, 0.6), (1, 0.0)]
    return {
        "rightArm": part(pitch=pw(arm_pitch, u), bend=pw(arm_bend, u), roll=0.10),
        "leftArm": part(pitch=pw(arm_pitch, u), bend=pw(arm_bend, u), roll=-0.10),
        "torso": part(pitch=pw([(0, 0.0), (0.3, 0.1), (0.55, 0.55), (0.8, 0.25), (1, 0.0)], u)),
        "rightLeg": part(pitch=pw([(0, 0.2), (0.3, 0.0), (0.6, -1.2), (0.85, -0.3), (1, 0.0)], u),
                         bend=pw([(0, 0.25), (0.3, 0.4), (0.6, 1.4), (0.85, 0.4), (1, 0.0)], u)),
        "leftLeg": part(pitch=pw([(0, 0.1), (0.3, 0.3), (0.6, 0.6), (0.85, 0.2), (1, 0.0)], u),
                        bend=pw([(0, 0.35), (0.6, 0.5), (1, 0.0)], u)),
    }


def wall_jump(t, n=10):
    u = t / n
    return {
        "rightArm": part(pitch=pw([(0, -2.2), (0.5, -1.2), (1, -0.4)], u), roll=pw([(0, 0.3), (0.5, 0.9), (1, 0.6)], u)),
        "leftArm": part(pitch=pw([(0, -2.2), (0.5, -1.2), (1, -0.4)], u), roll=-pw([(0, 0.3), (0.5, 0.9), (1, 0.6)], u)),
        "torso": part(pitch=pw([(0, 0.0), (0.4, -0.15), (1, 0.0)], u)),
        "rightLeg": part(pitch=pw([(0, -0.6), (0.5, -0.9), (1, -0.2)], u), bend=pw([(0, 1.0), (0.5, 1.3), (1, 0.2)], u)),
        "leftLeg": part(pitch=pw([(0, -0.3), (0.5, -0.5), (1, 0.0)], u), bend=pw([(0, 0.8), (0.5, 1.0), (1, 0.2)], u)),
    }


def vault(t, n=12):
    u = t / n
    return {
        "torso": part(pitch=pw([(0, 0.15), (0.35, 0.55), (0.7, 0.15), (1, 0.0)], u)),
        "rightArm": part(pitch=pw([(0, -1.2), (0.4, -0.4), (0.7, 0.3), (1, -0.1)], u), bend=0.2),
        "leftArm": part(pitch=pw([(0, 0.2), (0.4, -0.3), (1, 0.0)], u)),
        "rightLeg": part(pitch=pw([(0, -0.5), (0.4, -1.2), (0.7, -0.3), (1, 0.0)], u),
                         bend=pw([(0, 0.5), (0.4, 1.2), (1, 0.0)], u)),
        "leftLeg": part(pitch=pw([(0, 0.3), (0.4, 0.9), (0.7, 0.2), (1, 0.0)], u)),
    }


def roll(t, n=14):
    u = t / n
    spin = u * u * (3 - 2 * u)
    tuck = pw([(0, 0.0), (0.15, 1.0), (0.85, 1.0), (1, 0.0)], u)
    return {
        # Una vuelta completa (2*pi) = misma pose que al inicio, por eso la animacion no tiene "reset".
        "torso": part(pitch=TAU * spin),
        "rightArm": part(pitch=-1.0 * tuck, bend=1.4 * tuck),
        "leftArm": part(pitch=-1.0 * tuck, bend=1.4 * tuck),
        "rightLeg": part(pitch=-1.3 * tuck, bend=1.7 * tuck),
        "leftLeg": part(pitch=-1.3 * tuck, bend=1.7 * tuck),
    }


# nombre -> (funcion, duracion/periodo en ticks, en bucle?, ticks de "reset" suave al terminar)
ANIMATIONS = {
    "hang_idle": (hang_idle, 40, True, 0),
    "hang_shimmy": (hang_shimmy, 20, True, 0),
    "wall_climb": (wall_climb, 24, True, 0),
    "slide": (slide, 12, True, 0),
    "run": (run, 16, True, 0),
    "air": (air, 20, True, 0),
    "pull_up": (pull_up, 16, False, 4),
    "wall_jump": (wall_jump, 10, False, 4),
    "vault": (vault, 12, False, 4),
    "roll": (roll, 14, False, 0),
}


def build(name, fn, n, loop, reset):
    moves = []
    for t in range(0, n + 1, 2):
        frame = {"tick": t, "easing": "linear"}
        frame.update(fn(t))
        moves.append(frame)
    emote = {
        "beginTick": 0,
        "endTick": n,
        "stopTick": n + reset,
        "isLoop": loop,
        "returnTick": 0,
        "degrees": False,
        "moves": moves,
    }
    return {
        "name": name,
        "author": "Parkour Flow",
        "description": "Parkour Flow animation: " + name,
        "emote": emote,
    }


def main():
    os.makedirs(OUT, exist_ok=True)
    for name, (fn, n, loop, reset) in ANIMATIONS.items():
        data = build(name, fn, n, loop, reset)
        with open(os.path.join(OUT, name + ".json"), "w", encoding="utf-8") as f:
            json.dump(data, f, indent=1)
            f.write("\n")
        print("wrote", name + ".json", "(%d keyframes)" % len(data["emote"]["moves"]))


if __name__ == "__main__":
    main()
