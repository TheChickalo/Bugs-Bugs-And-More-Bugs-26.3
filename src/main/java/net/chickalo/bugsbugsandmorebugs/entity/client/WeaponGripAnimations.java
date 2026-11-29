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
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import java.util.HashMap;
import java.util.Map;
import org.joml.Vector3f;
import org.joml.Matrix3f;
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

    /**
     * Read the same cosmetic timeline from the first-person renderer. Null means
     * let vanilla render the idle/equip pose and any non-custom interaction.
     */
    public static float[] firstPersonPose(Player player, float partialTick) {
        if (PlayerAnimationAccess.getPlayerAnimationLayer(player, LAYER) instanceof GripController grip
                && grip.kind == WeaponGrip.kind(player.getMainHandItem())) {
            float elapsed = player.tickCount - grip.startTick + partialTick;
            if (grip.fpMove != null || (grip.fpFrom != null && elapsed < grip.fpFadeTicks))
                return grip.firstPersonPoseAt(elapsed);
        }
        return null;
    }

    private static final class GripController extends PlayerAnimationController {
        private final MirrorModifier mirror = new MirrorModifier();
        private WeaponGrip.Kind kind = WeaponGrip.Kind.NONE;
        private boolean oneHand, leftHand, alternate, queued;
        private int lastSwingTick = Integer.MIN_VALUE / 2;
        private int startTick, chain, duration;
        private String active = "";
        private BbmbFirstPersonAnimations.Move fpMove;
        private float[] fpFrom;
        private int fpFadeTicks;
        private LivingEntity.SwingDescription previousSwing;
        private final Map<String, PlayerAnimBone> lastRendered = new HashMap<>();
        private Map<String, PlayerAnimBone> gripFrom = Map.of();
        private int gripStart, gripLength;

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

            if (nextKind != kind || (nextKind != WeaponGrip.Kind.NONE
                    && (nextOne != oneHand || nextLeft != leftHand))) {
                // End the old chain instead of jumping into the other grip's unmatched pose.
                boolean differentWeapon = nextKind != kind;
                boolean gripChanged = !differentWeapon && nextOne != oneHand;
                boolean leaving = nextKind == WeaponGrip.Kind.NONE && kind != WeaponGrip.Kind.NONE;
                boolean changingWeapon = nextKind != WeaponGrip.Kind.NONE
                        && (kind != WeaponGrip.Kind.NONE || gripLength > 0) && differentWeapon;
                boolean blendChange = (gripChanged || leaving || changingWeapon) && nextLeft == leftHand
                        && !lastRendered.isEmpty();
                if (blendChange) {
                    gripFrom = new HashMap<>(lastRendered);
                    // A different held model must not inherit the old model's raw pose.
                    // The arms still transition into the new item or vanilla pose.
                    if (differentWeapon) {
                        gripFrom.remove("right_item");
                        gripFrom.remove("left_item");
                    }
                    gripStart = now;
                    gripLength = p.isUsingItem() ? 2 : 6;
                    removeModifierIf(m -> m instanceof AbstractFadeModifier);
                } else {
                    gripFrom = Map.of();
                    gripLength = 0;
                    lastRendered.clear();
                }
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
                    fpMove = null;
                    fpFrom = null;
                    duration = 0;
                    return;
                }
                if (differentWeapon) {
                    fpMove = null;
                    fpFrom = null;
                }
                // A real transition from the currently displayed pose, not a restart
                // from vanilla. Release immediately enough for an active offhand use.
                // A grip transition has its own per-bone blend, including the
                // supporting arm that is absent in the one-handed animation.
                play("hold", now, 0, blendChange ? 0 : 3);
                if (blendChange) return;
            }
            if (gripLength > 0 && now - gripStart >= gripLength) {
                gripFrom = Map.of();
                gripLength = 0;
                if (kind == WeaponGrip.Kind.NONE) lastRendered.clear();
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

        // PAL normally removes a stopped controller from the active render stack.
        // Keep the layer visible until both arms have blended back to the live
        // vanilla pose, including when the player selects an unrelated hotbar item.
        @Override
        public boolean isActive() {
            return gripLength > 0 || super.isActive();
        }

        @Override
        public void get3DTransform(PlayerAnimBone bone) {
            String name = bone.getName();
            String main = leftHand ? "left" : "right";
            String support = leftHand ? "right" : "left";
            boolean mainArm = name.equals(main + "_arm");
            boolean supportArm = name.equals(support + "_arm");
            boolean mainItem = name.equals(main + "_item");
            boolean exiting = kind == WeaponGrip.Kind.NONE;
            if (exiting && !mainArm && !supportArm) return;
            if (!exiting && !mainArm && !supportArm && !mainItem) {
                super.get3DTransform(bone);
                return;
            }

            // A released supporting arm and both arms on exit must use the
            // incoming live vanilla pose. Do not sample the stopped clip.
            if (!exiting && (!supportArm || !oneHand)) {
                super.get3DTransform(bone);
                // The offline rig uses +X toward the player's right, while
                // model parts use +X toward the player's left.
                if (mainArm || supportArm) bone.position.x = -bone.position.x;
            }

            PlayerAnimBone source = gripFrom.get(name);
            if (source != null && gripLength > 0) {
                float partial = getAnimationData() == null ? 0 : getAnimationData().getPartialTick();
                float elapsed = ((Player)getAvatar()).tickCount - gripStart + partial;
                float t = Math.max(0f, Math.min(1f, elapsed / gripLength));
                if ((exiting || supportArm && oneHand) && ((Player)getAvatar()).isUsingItem())
                    t = Math.max(t, Math.min(1f, elapsed / 2f));
                float a = (float)(.5 - .5 * Math.cos(Math.PI * t));
                bone.position.set(new Vector3f(source.position).lerp(bone.position, a));
                bone.scale.set(new Vector3f(source.scale).lerp(bone.scale, a));
                bone.rotation.set(angleLerp(source.rotation.x, bone.rotation.x, a),
                        angleLerp(source.rotation.y, bone.rotation.y, a),
                        angleLerp(source.rotation.z, bone.rotation.z, a));
            }

            // Store the item pose before converting its coordinate system, so
            // a grip change interpolates the original rig's rotation channels.
            lastRendered.put(name, new PlayerAnimBone(bone));
            if (!exiting && mainItem) adaptHeldItemBone(bone);
        }

        private static float angleLerp(float from, float to, float t) {
            float delta = (float)Math.atan2(Math.sin(to - from), Math.cos(to - from));
            return from + delta * t;
        }

        /**
         * The authored rotation is Rz(z) Ry(y) Rx(x) in model-arm space.
         * Minecraft's third-person item layer applies B = Rx(-90) Ry(180)
         * before PAL's item rotation. Thus the rotation at that hook must
         * equal inv(B) R B = Ry(-z) Rz(-y) Rx(-x).
         *
         * PAL consumes Rz(-channelY) Ry(-channelZ) Rx(-channelX), so convert
         * that conjugated matrix to its ZYX Euler angles rather than merely
         * changing a model's display roll. This preserves the authored pose.
         */
        private static void adaptHeldItemBone(PlayerAnimBone bone) {
            Matrix3f m = new Matrix3f().rotationY(-bone.rotation.z)
                    .rotateZ(-bone.rotation.y).rotateX(-bone.rotation.x);
            float y = (float)Math.asin(Math.max(-1f, Math.min(1f, -m.m02())));
            float x, z;
            if (Math.abs(Math.cos(y)) < 1e-5) {
                x = 0;
                z = (float)Math.atan2(-m.m10(), m.m11());
            } else {
                x = (float)Math.atan2(m.m12(), m.m22());
                z = (float)Math.atan2(m.m01(), m.m00());
            }
            bone.rotation.set(-x, -z, -y);

            // Vanilla's adult hand attachment differs from the rig's local
            // reference by one pixel vertically and one in depth. PAL adds
            // its item position before the vanilla hand-basis rotation.
            bone.position.set(-bone.position.x, bone.position.y + 1f, bone.position.z + 1f);
        }

        private BbmbFirstPersonAnimations.Weapon fpWeapon() {
            return kind == WeaponGrip.Kind.GREATSWORD
                    ? BbmbFirstPersonAnimations.Weapon.GREATSWORD
                    : BbmbFirstPersonAnimations.Weapon.HALBERD;
        }

        private float[] firstPersonPoseAt(float elapsedTicks) {
            float[] target = fpMove == null ? fpWeapon().rest()
                    : BbmbFirstPersonAnimations.sample(fpMove, Math.max(0, elapsedTicks) / 20f);
            if (fpFrom != null && fpFadeTicks > 0 && elapsedTicks < fpFadeTicks) {
                float t = Math.max(0, elapsedTicks) / fpFadeTicks;
                return BbmbFirstPersonAnimations.blend(fpFrom, target,
                        (float)(0.5 - 0.5 * Math.cos(Math.PI * t)));
            }
            return target;
        }

        private void play(String clip, int now, int ticks, int fade) {
            String name = kind.animationName + (oneHand ? "_onehand_" : "_") + clip;
            var animation = id(name);
            // Missing assets or an incompatible resource pack must never break gameplay.
            if (PlayerAnimResources.getAnimation(animation) == null) {
                stopTriggeredAnimation();
                stop();
                active = "";
                fpMove = null;
                fpFrom = null;
                duration = 0;
                return;
            }
            if (fade > 0) {
                replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(fade, EasingType.EASE_IN_OUT_SINE),
                        animation, true);
            } else {
                triggerAnimation(animation);
            }
            float[] previousPose = firstPersonPoseAt(now - startTick);
            fpMove = clip.equals("hold") ? null : BbmbFirstPersonAnimations.Move.valueOf(
                    (kind.animationName + "_" + clip).toUpperCase(java.util.Locale.ROOT));
            fpFrom = fade > 0 ? previousPose : null;
            fpFadeTicks = fade;
            active = name;
            startTick = now;
            duration = ticks;
        }
    }
}
