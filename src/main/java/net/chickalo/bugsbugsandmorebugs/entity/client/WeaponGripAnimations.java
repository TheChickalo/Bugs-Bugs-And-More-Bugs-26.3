package net.chickalo.bugsbugsandmorebugs.entity.client;

import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.animation.layered.modifier.MirrorModifier;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.easing.EasingType;
import com.zigythebird.playeranimcore.enums.PlayState;
import net.chickalo.bugsbugsandmorebugs.item.WeaponGrip;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** A cosmetic layer driven by the vanilla swing/equipment state already sent to observers. */
public final class WeaponGripAnimations {
    private static final Identifier LAYER = id("weapon_grip_layer");

    private WeaponGripAnimations() {}
    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("bugsbugsandmorebugs", path);
    }

    public static void register() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 1500, avatar ->
                avatar instanceof Player player ? new GripController(player) : null);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level == null || client.isPaused()) return;
            var world = client.level;
            for (var player : world.players()) {
                if (PlayerAnimationAccess.getPlayerAnimationLayer(player, LAYER) instanceof GripController grip)
                    grip.update(player);
            }
        });
    }

    private static final class GripController extends PlayerAnimationController {
        private final MirrorModifier mirror = new MirrorModifier();
        private WeaponGrip.Kind kind = WeaponGrip.Kind.NONE;
        private boolean oneHand, leftHand, alternate, queued;
        private int lastSwingTick = Integer.MIN_VALUE / 2;
        private int startTick, chain, duration;
        private String active = "";
        private LivingEntity.SwingDescription previousSwing;

        GripController(Player player) {
            super(player, (controller, state, setter) -> PlayState.STOP);
            setFirstPersonMode(FirstPersonMode.NONE);
            mirror.enabled = false;
            addModifierLast(mirror);
        }

        private boolean allowed(Player p) {
            return p.isAlive() && !p.isSpectator() && !p.isSleeping()
                    && !p.isSwimming() && !p.isFallFlying() && !p.onClimbable()
                    && !(p.isUsingItem() && p.getUsedItemHand() == InteractionHand.MAIN_HAND);
        }

        void update(Player p) {
            int now = p.tickCount;
            var swing = p.getCurrentSwing();
            // SwingDescription is replaced by vanilla when a new swing starts. Do not
            // compare records by value: two successive swings can have identical values.
            boolean newSwing = swing != null && swing != previousSwing && swing.hand() == InteractionHand.MAIN_HAND;
            previousSwing = swing;
            var nextKind = allowed(p) ? WeaponGrip.kind(p.getMainHandItem()) : WeaponGrip.Kind.NONE;
            boolean nextOne = WeaponGrip.oneHanded(p);
            boolean nextLeft = p.getMainArm() == HumanoidArm.LEFT;

            if (nextKind != kind || nextOne != oneHand || nextLeft != leftHand) {
                // End the old chain instead of jumping into the other grip's unmatched pose.
                boolean differentWeapon = nextKind != kind;
                kind = nextKind;
                oneHand = nextOne;
                leftHand = nextLeft;
                mirror.enabled = leftHand;
                queued = false;
                chain = 0;
                if (differentWeapon) {
                    lastSwingTick = Integer.MIN_VALUE / 2;
                    alternate = false;
                }
                if (kind == WeaponGrip.Kind.NONE) {
                    stopTriggeredAnimation();
                    stop();
                    active = "";
                    return;
                }
                play("hold", now, 0, 3);
            }
            if (kind == WeaponGrip.Kind.NONE) return;

            if (newSwing) {
                // Observer-side approximation; no damage is delayed or replayed.
                boolean ready = now - lastSwingTick >= kind.cooldownTicks;
                lastSwingTick = now;
                if (chain > 0 && now - startTick <= kind.chainJoinTicks) {
                    queued = true;
                } else if (ready) {
                    chain = 0;
                    queued = false;
                    String name = kind == WeaponGrip.Kind.GREATSWORD && alternate ? "attack_2" : "attack";
                    if (kind == WeaponGrip.Kind.GREATSWORD) alternate = !alternate;
                    play(name, now, kind.fullClipTicks, 2);
                } else {
                    chain = 1;
                    queued = false;
                    play("chain_1", now, kind.chainClipTicks(), 2);
                }
            }

            if (chain > 0 && queued && now - startTick >= kind.chainJoinTicks) {
                chain = switch (chain) {
                    case 1 -> 2;
                    case 2 -> 3;
                    case 3 -> kind == WeaponGrip.Kind.GREATSWORD ? 4 : 2;
                    default -> 2;
                };
                queued = false;
                play("chain_" + chain, now, kind.chainClipTicks(), 0);
            } else if (duration > 0 && now - startTick >= duration) {
                queued = false;
                chain = 0;
                play("hold", now, 0, 2);
            }
        }

        private void play(String clip, int now, int ticks, int fade) {
            String name = kind.animationName + (oneHand ? "_onehand_" : "_") + clip;
            var animation = id(name);
            // Missing assets or an incompatible resource pack must never break gameplay.
            if (PlayerAnimResources.getAnimation(animation) == null) {
                stopTriggeredAnimation();
                stop();
                active = "";
                duration = 0;
                return;
            }
            if (fade > 0) {
                replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(fade, EasingType.EASE_IN_OUT_SINE),
                        animation, true);
            } else {
                triggerAnimation(animation);
            }
            active = name;
            startTick = now;
            duration = ticks;
        }
    }
}
