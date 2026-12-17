package com.haligarry.parkourflow.client;

import com.haligarry.parkourflow.ParkourConfig;
import com.haligarry.parkourflow.ParkourFlow;
import com.haligarry.parkourflow.common.ParkourState;
import com.haligarry.parkourflow.network.RollArmPacket;
import com.haligarry.parkourflow.network.StatePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Maquina de estados del parkour del jugador local.
 *
 * Controles:
 *  - Aire + mantener SALTO cerca de un borde: colgarse. A/D = desplazarse, W (nueva pulsacion) o SALTO = subir,
 *    SHIFT = soltarse, S + SALTO = saltar hacia atras.
 *  - Correr + SALTO contra una pared de 2+ bloques (mantener W): trepar. SALTO = salto de pared.
 *  - Correr + SALTO ante un obstaculo de 1 bloque: vault.
 *  - Correr + SHIFT: deslizarse (SALTO durante el deslizamiento = salto con impulso).
 *  - SHIFT justo antes de aterrizar de una caida de 3+ bloques: rodada (casi sin dano).
 */
@Mod.EventBusSubscriber(modid = ParkourFlow.MODID, value = Dist.CLIENT)
public final class ParkourController {

    // ---- estado publico (lo leen la camara y las animaciones) ----
    public static ParkourState state = ParkourState.NONE;
    public static int stateTicks = 0;

    // ---- entrada capturada en MovementInputUpdateEvent (valores reales, antes de anularlos) ----
    private static float forward;
    private static float strafe;
    private static boolean jumpHeld;
    private static boolean sneakHeld;
    private static boolean prevForward;
    private static boolean prevJump;
    private static boolean prevSneak;
    private static boolean forwardEdge;
    private static boolean jumpEdge;
    private static boolean sneakEdge;

    // ---- estado interno ----
    private static Direction wallDir = Direction.NORTH;
    private static int climbEnergy;
    private static int cooldown;
    private static int rollBuffer;
    private static int sprintMemory;
    private static int airTicks;
    private static float lastFall;
    private static boolean wasOnGround = true;
    private static boolean gravityOff;
    private static Vec3 slideDir = Vec3.ZERO;
    private static double slideSpeed;
    private static Vec3 pullStart = Vec3.ZERO;
    private static Vec3 pullEnd = Vec3.ZERO;
    private static Vec3 rollDir = Vec3.ZERO;

    private static final int PULL_UP_TICKS = 16;
    private static final int ROLL_TICKS = 14;

    private ParkourController() {}

    // =====================================================================================
    // Eventos
    // =====================================================================================

    @SubscribeEvent
    public static void onInput(MovementInputUpdateEvent event) {
        Input in = event.getInput();
        forward = in.forwardImpulse;
        strafe = in.leftImpulse;
        jumpHeld = in.jumping;
        sneakHeld = in.shiftKeyDown;

        boolean fwd = forward > 0.5F;
        if (fwd && !prevForward) forwardEdge = true;
        if (jumpHeld && !prevJump) jumpEdge = true;
        if (sneakHeld && !prevSneak) sneakEdge = true;
        prevForward = fwd;
        prevJump = jumpHeld;
        prevSneak = sneakHeld;

        if (state.controlsMovement()) {
            in.forwardImpulse = 0;
            in.leftImpulse = 0;
            in.jumping = false;
            if (state != ParkourState.SLIDE) {
                in.shiftKeyDown = false;
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !event.side.isClient()) return;
        if (!(event.player instanceof LocalPlayer player)) return;
        if (player != Minecraft.getInstance().player) return;
        tick(player);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        state = ParkourState.NONE;
        stateTicks = 0;
        gravityOff = false;
        cooldown = 0;
        rollBuffer = 0;
        clearEdges();
    }

    // =====================================================================================
    // Bucle principal
    // =====================================================================================

    private static void tick(LocalPlayer p) {
        if (!ParkourConfig.ENABLED.get() || blocked(p)) {
            release(p);
            clearEdges();
            return;
        }

        if (cooldown > 0) cooldown--;
        if (p.isSprinting()) sprintMemory = 6;
        else if (sprintMemory > 0) sprintMemory--;

        boolean onGround = p.onGround();
        if (onGround) airTicks = 0;
        else airTicks++;

        // Rodada: agacharse en el aire "arma" la rodada, y al aterrizar se ejecuta.
        if (!onGround) {
            lastFall = p.fallDistance;
            if (sneakEdge && ParkourConfig.ROLL.get() && !state.controlsMovement()
                    && p.fallDistance > 1.5F && rollBuffer == 0) {
                rollBuffer = 14;
                ClientNetwork.send(new RollArmPacket());
            }
        }
        boolean landed = onGround && !wasOnGround;
        wasOnGround = onGround;
        if (landed && rollBuffer > 0 && lastFall >= 3.0F && !state.controlsMovement() && state != ParkourState.ROLL) {
            startRoll(p);
        }
        if (rollBuffer > 0) rollBuffer--;

        stateTicks++;
        switch (state) {
            case HANG_IDLE, HANG_SHIMMY -> tickHang(p);
            case PULL_UP -> tickPullUp(p);
            case WALL_CLIMB -> tickWallClimb(p);
            case WALL_JUMP -> tickWallJump(p);
            case VAULT -> tickVault(p);
            case SLIDE -> tickSlide(p);
            case ROLL -> tickRoll(p);
            default -> tickFree(p, onGround);
        }
        clearEdges();
    }

    private static void clearEdges() {
        forwardEdge = false;
        jumpEdge = false;
        sneakEdge = false;
    }

    private static boolean blocked(LocalPlayer p) {
        return p.isSpectator() || p.getAbilities().flying || p.isPassenger() || p.isInWater() || p.isInLava()
                || p.isFallFlying() || p.isSleeping() || p.onClimbable() || p.isDeadOrDying();
    }

    // =====================================================================================
    // Estado libre: aqui se detecta el inicio de cada movimiento
    // =====================================================================================

    private static void tickFree(LocalPlayer p, boolean onGround) {
        Direction d = p.getDirection();

        // 1) Colgarse de un borde: en el aire manteniendo SALTO.
        if (!onGround && jumpHeld && cooldown <= 0 && ParkourConfig.LEDGE_GRAB.get()) {
            BlockPos ledge = findLedge(p, d);
            if (ledge != null) {
                Vec3 target = hangTarget(p, d, ledge);
                AABB box = p.getBoundingBox().move(target.subtract(p.position()));
                if (p.level().noCollision(p, box)) {
                    startHang(p, d);
                    return;
                }
            }
        }

        // 2) Vault / trepar: SALTO hacia delante contra un obstaculo.
        if (cooldown <= 0 && jumpEdge && forward > 0.1F) {
            int obstacle = obstacleHeight(p, d);
            boolean justJumped = airTicks <= 2;
            if (obstacle == 1 && justJumped && sprintMemory > 0 && ParkourConfig.VAULT.get()) {
                startVault(p, d);
                return;
            }
            if (obstacle >= 2 && ParkourConfig.WALL_CLIMB.get()) {
                startWallClimb(p, d);
                return;
            }
        }

        // 3) Deslizarse: SHIFT corriendo.
        if (onGround && sneakEdge && sprintMemory > 0 && ParkourConfig.SLIDE.get() && horizontalSpeed(p) > 0.14) {
            startSlide(p);
        }
    }

    // =====================================================================================
    // Colgarse / desplazarse / subir
    // =====================================================================================

    private static void startHang(LocalPlayer p, Direction d) {
        wallDir = d;
        p.fallDistance = 0;
        p.setDeltaMovement(Vec3.ZERO);
        setState(p, ParkourState.HANG_IDLE);
    }

    private static void tickHang(LocalPlayer p) {
        Direction d = wallDir;
        p.fallDistance = 0;
        setGravityOff(p, true);

        BlockPos ledge = findLedgeAt(p.level(), d, p.getX(), p.getY(), p.getZ());
        if (ledge == null) {
            drop(p);
            return;
        }
        if (sneakEdge) {
            drop(p);
            return;
        }
        if (jumpEdge && forward < -0.5F) {
            startWallJump(p, d);
            return;
        }
        if ((jumpEdge || forwardEdge) && stateTicks > 2) {
            startPullUp(p, d, ledge);
            return;
        }

        Vec3 pos = p.position();
        Vec3 corr = hangTarget(p, d, ledge).subtract(pos).scale(0.5);
        double len = corr.length();
        if (len > 0.3) corr = corr.scale(0.3 / len);

        Vec3 move = Vec3.ZERO;
        double side = -strafe; // leftImpulse > 0 = izquierda
        if (Math.abs(side) > 0.1) {
            Vec3 lateral = Vec3.atLowerCornerOf(d.getClockWise().getNormal());
            Vec3 step = lateral.scale(Math.signum(side) * 0.075);
            Vec3 ahead = pos.add(step.scale(3));
            if (findLedgeAt(p.level(), d, ahead.x, ahead.y, ahead.z) != null) {
                move = step;
            }
        }
        p.setDeltaMovement(corr.add(move));
        setState(p, move == Vec3.ZERO ? ParkourState.HANG_IDLE : ParkourState.HANG_SHIMMY);
    }

    private static void startPullUp(LocalPlayer p, Direction d, BlockPos ledge) {
        pullStart = p.position();
        pullEnd = new Vec3(
                ledge.getX() + 0.5 - d.getStepX() * 0.1,
                ledge.getY() + 1.001,
                ledge.getZ() + 0.5 - d.getStepZ() * 0.1);
        setState(p, ParkourState.PULL_UP);
    }

    private static void tickPullUp(LocalPlayer p) {
        p.fallDistance = 0;
        if (stateTicks >= PULL_UP_TICKS) {
            p.setDeltaMovement(wallDir.getStepX() * 0.06, 0, wallDir.getStepZ() * 0.06);
            finish(p, 10);
            return;
        }
        double u = stateTicks / (double) PULL_UP_TICKS;
        double up = easeOut(Mth.clamp(u / 0.6, 0.0, 1.0));
        double fwd = easeInOut(Mth.clamp((u - 0.55) / 0.45, 0.0, 1.0));
        Vec3 target = new Vec3(
                Mth.lerp(fwd, pullStart.x, pullEnd.x),
                Mth.lerp(up, pullStart.y, pullEnd.y),
                Mth.lerp(fwd, pullStart.z, pullEnd.z));
        p.setDeltaMovement(target.subtract(p.position()));
    }

    // =====================================================================================
    // Trepar pared / salto de pared
    // =====================================================================================

    private static void startWallClimb(LocalPlayer p, Direction d) {
        wallDir = d;
        climbEnergy = ParkourConfig.CLIMB_TICKS.get();
        p.fallDistance = 0;
        setState(p, ParkourState.WALL_CLIMB);
    }

    private static void tickWallClimb(LocalPlayer p) {
        Direction d = wallDir;
        p.fallDistance = 0;
        setGravityOff(p, true);

        if (sneakEdge) {
            drop(p);
            return;
        }
        if (jumpEdge) {
            startWallJump(p, d);
            return;
        }
        if (forward <= 0.1F || !wallAhead(p, d) || climbEnergy <= 0) {
            finish(p, climbEnergy <= 0 ? 8 : 4);
            return;
        }
        if (ParkourConfig.LEDGE_GRAB.get() && findLedge(p, d) != null) {
            Vec3 target = hangTarget(p, d, findLedge(p, d));
            AABB box = p.getBoundingBox().move(target.subtract(p.position()));
            if (p.level().noCollision(p, box)) {
                startHang(p, d);
                return;
            }
        }

        double frac = climbEnergy / (double) ParkourConfig.CLIMB_TICKS.get();
        double vy = 0.12 + 0.16 * frac;
        p.setDeltaMovement(d.getStepX() * 0.05, vy, d.getStepZ() * 0.05);
        climbEnergy--;
    }

    private static void startWallJump(LocalPlayer p, Direction d) {
        p.fallDistance = 0;
        p.setDeltaMovement(-d.getStepX() * 0.42, 0.52, -d.getStepZ() * 0.42);
        cooldown = 12;
        setState(p, ParkourState.WALL_JUMP);
    }

    private static void tickWallJump(LocalPlayer p) {
        if (stateTicks >= 10 || (stateTicks > 4 && p.onGround())) {
            finish(p, 0);
        }
    }

    // =====================================================================================
    // Vault
    // =====================================================================================

    private static void startVault(LocalPlayer p, Direction d) {
        double speed = Math.max(0.28, horizontalSpeed(p)) * 1.1;
        p.setDeltaMovement(d.getStepX() * speed, 0.47, d.getStepZ() * speed);
        setState(p, ParkourState.VAULT);
    }

    private static void tickVault(LocalPlayer p) {
        if (stateTicks >= 12 || (stateTicks > 4 && p.onGround())) {
            finish(p, 4);
        }
    }

    // =====================================================================================
    // Deslizamiento
    // =====================================================================================

    private static void startSlide(LocalPlayer p) {
        Vec3 v = p.getDeltaMovement();
        Vec3 h = new Vec3(v.x, 0, v.z);
        slideDir = h.lengthSqr() > 1.0E-6 ? h.normalize() : Vec3.directionFromRotation(0, p.getYRot());
        slideSpeed = Mth.clamp(h.length() * 1.35, 0.32, 0.6);
        setState(p, ParkourState.SLIDE);
    }

    private static void tickSlide(LocalPlayer p) {
        if (jumpEdge) {
            p.setDeltaMovement(slideDir.x * slideSpeed * 0.9, 0.46, slideDir.z * slideSpeed * 0.9);
            finish(p, 4);
            return;
        }
        boolean ended = (!sneakHeld && stateTicks > 6) || slideSpeed < 0.1 || stateTicks > 40
                || (stateTicks > 3 && !p.onGround()) || p.horizontalCollision;
        if (ended) {
            finish(p, 6);
            return;
        }
        slideSpeed *= 0.94;
        p.setDeltaMovement(slideDir.x * slideSpeed, p.getDeltaMovement().y, slideDir.z * slideSpeed);
    }

    // =====================================================================================
    // Rodada
    // =====================================================================================

    private static void startRoll(LocalPlayer p) {
        Vec3 look = p.getLookAngle();
        Vec3 h = new Vec3(look.x, 0, look.z);
        rollDir = h.lengthSqr() > 1.0E-6 ? h.normalize() : Vec3.directionFromRotation(0, p.getYRot());
        rollBuffer = 0;
        setState(p, ParkourState.ROLL);
    }

    private static void tickRoll(LocalPlayer p) {
        if (stateTicks >= ROLL_TICKS) {
            finish(p, 4);
            return;
        }
        double speed = 0.28 * (1.0 - stateTicks / 18.0);
        p.setDeltaMovement(rollDir.x * speed, p.getDeltaMovement().y, rollDir.z * speed);
    }

    // =====================================================================================
    // Deteccion del entorno
    // =====================================================================================

    /** Borde agarrable delante del jugador (a la altura de sus manos), o null. */
    private static BlockPos findLedge(LocalPlayer p, Direction d) {
        return findLedgeAt(p.level(), d, p.getX(), p.getY(), p.getZ());
    }

    private static BlockPos findLedgeAt(Level level, Direction d, double px, double feetY, double pz) {
        int bx = Mth.floor(px + d.getStepX() * 0.55);
        int bz = Mth.floor(pz + d.getStepZ() * 0.55);
        // la parte superior del bloque debe quedar entre feetY+1.4 y feetY+2.3 (alcance de las manos)
        int yMin = Mth.ceil(feetY + 0.4);
        int yMax = Mth.floor(feetY + 1.3);
        for (int y = yMax; y >= yMin; y--) {
            BlockPos pos = new BlockPos(bx, y, bz);
            if (!hasFullTop(level, pos)) continue;
            if (!isPassable(level, pos.above()) || !isPassable(level, pos.above(2))) continue;
            return pos;
        }
        return null;
    }

    private static Vec3 hangTarget(LocalPlayer p, Direction d, BlockPos ledge) {
        double x = p.getX();
        double z = p.getZ();
        // 0.82 = medio bloque + medio ancho del jugador (0.3) + margen
        if (d.getAxis() == Direction.Axis.X) {
            x = ledge.getX() + 0.5 - d.getStepX() * 0.82;
        } else {
            z = ledge.getZ() + 0.5 - d.getStepZ() * 0.82;
        }
        return new Vec3(x, ledge.getY() + 1 - 1.95, z);
    }

    /** 0 = nada, 1 = obstaculo de un bloque con espacio libre encima, 2 = pared alta. */
    private static int obstacleHeight(LocalPlayer p, Direction d) {
        Level level = p.level();
        int bx = Mth.floor(p.getX() + d.getStepX() * 0.7);
        int bz = Mth.floor(p.getZ() + d.getStepZ() * 0.7);
        int by = Mth.floor(p.getY() + 0.001);
        boolean s0 = isSolid(level, bx, by, bz);
        boolean s1 = isSolid(level, bx, by + 1, bz);
        boolean s2 = isSolid(level, bx, by + 2, bz);
        if (s0 && s1) return 2;
        if (s0 && !s1 && !s2) return 1;
        return 0;
    }

    private static boolean wallAhead(LocalPlayer p, Direction d) {
        Level level = p.level();
        int bx = Mth.floor(p.getX() + d.getStepX() * 0.55);
        int bz = Mth.floor(p.getZ() + d.getStepZ() * 0.55);
        int by = Mth.floor(p.getY() + 0.5);
        return isSolid(level, bx, by, bz) || isSolid(level, bx, by + 1, bz);
    }

    private static boolean isSolid(Level level, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static boolean isPassable(Level level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static boolean hasFullTop(Level level, BlockPos pos) {
        return Block.isFaceFull(level.getBlockState(pos).getCollisionShape(level, pos), Direction.UP);
    }

    private static double horizontalSpeed(LocalPlayer p) {
        Vec3 v = p.getDeltaMovement();
        return Math.sqrt(v.x * v.x + v.z * v.z);
    }

    // =====================================================================================
    // Utilidades de estado
    // =====================================================================================

    private static void setState(LocalPlayer p, ParkourState next) {
        if (state == next) return;
        if (!(state.isHanging() && next.isHanging())) {
            stateTicks = 0;
        }
        state = next;
        setGravityOff(p, next.isHanging() || next == ParkourState.WALL_CLIMB || next == ParkourState.PULL_UP);
        if (next.isNetworked()) {
            ClientNetwork.send(new StatePacket(next.id()));
        }
    }

    private static void setGravityOff(LocalPlayer p, boolean off) {
        if (gravityOff != off) {
            p.setNoGravity(off);
            gravityOff = off;
        }
    }

    private static void finish(LocalPlayer p, int cooldownTicks) {
        cooldown = Math.max(cooldown, cooldownTicks);
        setState(p, ParkourState.NONE);
    }

    private static void drop(LocalPlayer p) {
        p.setDeltaMovement(0, -0.05, 0);
        finish(p, 10);
    }

    private static void release(LocalPlayer p) {
        if (state != ParkourState.NONE) {
            setState(p, ParkourState.NONE);
        }
        setGravityOff(p, false);
    }

    private static double easeOut(double x) {
        return 1.0 - (1.0 - x) * (1.0 - x);
    }

    private static double easeInOut(double x) {
        return x * x * (3.0 - 2.0 * x);
    }
}
