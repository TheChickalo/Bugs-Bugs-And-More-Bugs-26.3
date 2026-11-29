package net.chickalo.bugsbugsandmorebugs.entity.myrmid;

import net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class MyrmidWorkerEntity extends PathfinderMob implements MyrmidAnimated {
    private static final byte GREET = 60, INVESTIGATE = 61;
    private MyrmidAnimator animator;
    private int greetingCooldown, investigateCooldown;
    private boolean playerWasNear;

    public MyrmidWorkerEntity(EntityType<? extends MyrmidWorkerEntity> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createLivingAttributes().add(Attributes.MAX_HEALTH, 20.0)
            .add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.FOLLOW_RANGE, 16.0);
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    // UUID is persisted and sent to clients; deterministic defaults do not change on reload.
    // Replace palette selection with colony data when colonies are implemented.
    @Override public int myrmidColony() { return Math.floorMod(getUUID().hashCode(), 4); }
    public MyrmidPersonality personality() {
        int seed = getUUID().hashCode();
        MyrmidPersonality base = switch (Math.floorMod((int)(getUUID().getMostSignificantBits() >>> 32), 5)) {
            case 1 -> MyrmidPersonality.FRIENDLY;
            case 2 -> MyrmidPersonality.SECRETIVE;
            case 3 -> MyrmidPersonality.CONFIDENT_MERCHANT;
            case 4 -> MyrmidPersonality.INEXPERIENCED_MERCHANT;
            default -> MyrmidPersonality.NEUTRAL;
        };
        return MyrmidPersonality.varied(base, seed);
    }
    @Override public MyrmidAnimator myrmidAnimator() {
        int seed = getUUID().hashCode();
        if (animator == null || animator.seed != seed) animator = new MyrmidAnimator(seed, personality());
        return animator;
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide()) {
            myrmidAnimator().tick(this);
            // Sound/particle markers are reserved until actual assets and event handlers exist.
            myrmidAnimator().drainEvents();
            return;
        }
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        if (greetingCooldown > 0) --greetingCooldown;
        if (investigateCooldown > 0) --investigateCooldown;
        if (tickCount % 10 != 0) return;
        boolean near = server.players().stream().anyMatch(p -> p.isAlive() && !p.isSpectator() && distanceToSqr(p) <= 16 && hasLineOfSight(p));
        if (near && !playerWasNear && greetingCooldown == 0) {
            server.broadcastEntityEvent(this, GREET);
            greetingCooldown = 160;
            investigateCooldown = 65;
        }
        playerWasNear = near;
    }
    // Empty-hand interaction provides an investigation animation test, not a trade.
    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!player.getItemInHand(hand).isEmpty()) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel server && investigateCooldown == 0) {
            server.broadcastEntityEvent(this, INVESTIGATE);
            investigateCooldown = 100;
        }
        return InteractionResult.SUCCESS;
    }
    @Override public void handleEntityEvent(byte id) {
        if (id == GREET) myrmidAnimator().play("myrmid.greet");
        else if (id == INVESTIGATE) myrmidAnimator().play("myrmid.investigate");
        else super.handleEntityEvent(id);
    }
}
