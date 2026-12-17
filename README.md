# Parkour Flow

Mod de **parkour realista** para **Minecraft 1.20.1 (Forge)**: colgarte de bordes, trepar paredes, saltar obstaculos, deslizarte y rodar, con animaciones de brazos y cuerpo visibles en primera persona (estilo GTA IV / San Andreas y otros juegos de parkour).

> Estado: **version 1.0 (primera version)**. Las animaciones estan hechas "a ciegas" (sin verlas en el juego), asi que es normal que alguna pose haya que ajustarla. Ver [Ajustar animaciones](#ajustar-animaciones).

## Instalacion

1. Instala **Forge 1.20.1** (47.3.0 o superior).
2. Instala el mod **Player Animator** (Modrinth / CurseForge, version para Forge 1.20.1). Sin el, el parkour funciona pero **sin animaciones**. Si el juego te lo pide, instala tambien **Bendy Lib** (para que se doblen codos y rodillas).
3. Descarga `parkourflow-1.0.0.jar` desde [Releases](../../releases/latest) y ponlo en la carpeta `mods`.

En el celular (PojavLauncher / Zalith) es igual: Forge 1.20.1 + los `.jar` en la carpeta `mods` de tu instancia.

## Controles

| Movimiento | Como hacerlo |
|---|---|
| **Colgarte de un borde** | En el aire, cerca de un borde (a la altura de tus manos), **manten SALTO** |
| Desplazarte colgado | **A / D** |
| Subir al borde | **SALTO** o **W** (pulsacion nueva) |
| Soltarte | **SHIFT** |
| Saltar hacia atras desde el borde | **S + SALTO** |
| **Trepar pared** (2+ bloques) | Corre contra la pared, **SALTO** y manten **W** |
| Salto de pared | **SALTO** mientras trepas |
| **Vault** (obstaculo de 1 bloque) | Corre (sprint) y **SALTO** frente al obstaculo |
| **Deslizarte** | Corre (sprint) y pulsa **SHIFT** |
| Salto desde el deslizamiento | **SALTO** mientras te deslizas |
| **Rodada** | **SHIFT** justo antes de aterrizar de una caida de 3+ bloques (reduce ~80% del dano) |
| Activar / desactivar el mod | Tecla **P** (configurable) |

Ademas hay animacion de **correr** (sprint) y de **caida**.

## Configuracion

Archivo `config/parkourflow-client.toml`: activar/desactivar cada movimiento, duracion de la trepada, mostrar el cuerpo en primera persona (`firstPersonBody`) y los efectos de camara (`cameraEffects`).

## Multijugador

Funciona en servidores **con o sin** el mod instalado. Si el servidor lo tiene, los demas jugadores ven tus animaciones y el servidor evita el dano de caida falso al subir de un borde y aplica la reduccion de dano de la rodada. Sin el mod en el servidor, el parkour es solo local (tu lo ves, los demas no).

## Compilar

El repo compila solo con **GitHub Actions** en cada push (`.github/workflows/build.yml`):
- El `.jar` aparece en [Releases](../../releases/latest) (etiqueta `latest`).
- Si falla, el log queda en la rama `ci-logs`.

Local: `./gradlew build` (necesita JDK 17), el jar queda en `build/libs/`.

## Ajustar animaciones

Las animaciones estan en `src/main/resources/assets/parkourflow/player_animation/*.json` y se generan con:

```
python3 tools/gen_animations.py
```

Edita los numeros del script (radianes) y vuelve a generarlas. Convenciones: `pitch` negativo en brazos/piernas = hacia adelante, `bend` = codo/rodilla, `roll` = abrir/cerrar lateralmente.

## Estructura

```
src/main/java/com/haligarry/parkourflow/
  ParkourFlow.java          entrada del mod
  ParkourConfig.java        opciones
  common/                   estados + logica de servidor (dano de caida)
  network/                  paquetes cliente <-> servidor
  client/ParkourController  maquina de estados del movimiento
  client/AnimationBridge    unico punto que usa Player Animator
  client/ParkourCamera      efectos de camara
  client/FirstPersonBody    cuerpo en primera persona
```
