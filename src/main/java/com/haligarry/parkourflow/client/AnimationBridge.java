package com.haligarry.parkourflow.client;

import com.haligarry.parkourflow.ParkourFlow;
import com.haligarry.parkourflow.common.ParkourState;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * Unico punto que toca la API de Player Animator. Solo se carga si la libreria esta instalada.
 * Las animaciones viven en assets/parkourflow/player_animation/*.json
 */
public final class AnimationBridge {
    private static final ResourceLocation LAYER_ID = new ResourceLocation(ParkourFlow.MODID, "parkour");

    private record Applied(AbstractClientPlayer player, ParkourState state) {}

    private static final Map<Integer, Applied> APPLIED = new HashMap<>();

    private AnimationBridge() {}

    public static void registerLayer() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER_ID, 42,
                player -> new ModifierLayer<IAnimation>());
    }

    public static void clear() {
        APPLIED.clear();
    }

    @SuppressWarnings("unchecked")
    public static void apply(AbstractClientPlayer player, ParkourState state) {
        Applied prev = APPLIED.get(player.getId());
        ParkourState before = prev != null && prev.player() == player ? prev.state() : ParkourState.NONE;
        if (before == state) {
            return;
        }

        Object raw = PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER_ID);
        if (!(raw instanceof ModifierLayer<?> rawLayer)) {
            return;
        }
        ModifierLayer<IAnimation> layer = (ModifierLayer<IAnimation>) rawLayer;

        if (state == ParkourState.NONE) {
            try {
                layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(5, Ease.INOUTSINE), null);
            } catch (RuntimeException e) {
                layer.setAnimation(null);
            }
        } else {
            KeyframeAnimation animation = PlayerAnimationRegistry.getAnimation(
                    new ResourceLocation(ParkourFlow.MODID, state.animation()));
            if (animation == null) {
                ParkourFlow.LOGGER.warn("Parkour Flow: animation '{}' was not found", state.animation());
            } else {
                KeyframeAnimationPlayer animationPlayer = new KeyframeAnimationPlayer(animation);
                // Brazos (y objetos en mano) visibles en primera persona
                animationPlayer.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
                animationPlayer.setFirstPersonConfiguration(new FirstPersonConfiguration()
                        .setShowRightArm(true)
                        .setShowLeftArm(true)
                        .setShowRightItem(true)
                        .setShowLeftItem(true));
                layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, Ease.INOUTSINE), animationPlayer);
            }
        }
        APPLIED.put(player.getId(), new Applied(player, state));
    }
}
