package net.chickalo.bugsbugsandmorebugs.entity.myrmid;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.UUID;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.chickalo.bugsbugsandmorebugs.entity.predator.ai.AvoidPredatorHabitatGoal;

public final class MyrmidWorkerEntity extends PathfinderMob implements MyrmidAnimated {
    private static final byte GREET = 60, INVESTIGATE = 61, OFFER = 100, RECEIVE = 101, REJECT = 102, DISAGREE = 103;
    private static final byte APOLOGY_OFFER = 104, APOLOGY_ACCEPT = 105, APOLOGY_REJECT = 106,
        MAKE_UP = 107, GIFT_FAVORITE = 108, GIFT_ORDINARY = 109, GIFT_DISLIKE = 110,
        REST_END = 111, WARNING = 112, RELAX = 113, FEUD_REFUSE = 114;
    private static final EntityDataAccessor<Integer> SOCIAL_POSE = SynchedEntityData.defineId(MyrmidWorkerEntity.class, EntityDataSerializers.INT);
    private static final int NEUTRAL = 0, TALK = 1, LISTEN = 2, REST = 3, CONSIDER = 4, DEFENSIVE = 5, RELUCTANT = 6;
    private static final byte EXAMINE_QUICK = 115, EXAMINE_CAREFUL = 116;
    // Bartering reactions (existing myrmid.trade.* clips).
    private static final byte TRADE_ACCEPT = 118, TRADE_ACCEPT_EAGER = 119, TRADE_HESITATE = 120, TRADE_REJECT_FIRM = 121,
        TRADE_COMPLETE = 122, TRADE_COUNTEROFFER = 123, TRADE_DISINTEREST = 124;
    private static final int FEEDBACK_NONE = 0, FEEDBACK_HAPPY = 1, FEEDBACK_DELIGHTED = 2, FEEDBACK_SMOKE = 3, FEEDBACK_ANGRY = 4;
    private static final EntityDataAccessor<ItemStack> DISPLAY_ITEM = SynchedEntityData.defineId(MyrmidWorkerEntity.class, EntityDataSerializers.ITEM_STACK);
    private int displayTicks, reactionAt;
    private byte pendingReaction;
    private int pendingFeedback;
    // One negotiation at a time, so the same goods can never be offered to two players. Transient.
    private net.chickalo.bugsbugsandmorebugs.inventory.MyrmidBarterMenu negotiation;
    /** Per-player haggling patience; bounded, transient, regenerates over time. */
    private static final class Haggle { int patience; long updated; long exhaustedUntil; int insults; }
    private final java.util.LinkedHashMap<UUID, Haggle> haggles = new java.util.LinkedHashMap<>();
    public ItemStack displayedItem() { return entityData.get(DISPLAY_ITEM); }
    private void showItem(ItemStack item, int ticks) {
        if (item.isEmpty()) return;
        entityData.set(DISPLAY_ITEM, item.copyWithCount(1));
        displayTicks = ticks;
        pendingReaction = 0;
        pendingFeedback = FEEDBACK_NONE;
    }
    private void inspectItem(ServerLevel server, ItemStack item, byte reaction) {
        boolean careful = traits().curiosity() >= 55;
        int duration = careful ? 48 : 28;
        showItem(item, duration + (reaction == 0 ? 6 : 35));
        pendingReaction = reaction;
        reactionAt = displayTicks - duration;
        server.broadcastEntityEvent(this, careful ? EXAMINE_CAREFUL : EXAMINE_QUICK);
        getNavigation().stop();
    }
    private void clearDisplayedItem() {
        displayTicks = 0;
        pendingReaction = 0;
        pendingFeedback = FEEDBACK_NONE;
        entityData.set(DISPLAY_ITEM, ItemStack.EMPTY);
    }
    private static final EntityDataAccessor<Integer> COLONY_PALETTE = SynchedEntityData.defineId(MyrmidWorkerEntity.class, EntityDataSerializers.INT);
    private String colonyId = "", colonyDimension = "";
    private MyrmidColonyData.Colony home;
    private boolean defensive;
    private int nextColonyCheck;
    private final MyrmidInventory inventory = new MyrmidInventory();
    // Existing saved workers are not restocked; new workers receive their belongings once.
    private boolean starterGoodsInitialized;
    private final MyrmidMemory playerTrust = new MyrmidMemory();
    private final MyrmidMemory acquaintances = new MyrmidMemory();
    private MyrmidTraits traits;
    private UUID traitId;
    private MyrmidAnimator animator;
    private int greetingCooldown, investigateCooldown, socialCooldown = 100, restCooldown = 160;
    private boolean playerWasNear, resting;
    // Reservations are transient; only the initiator advances the encounter.
    private MyrmidWorkerEntity partner;
    private boolean socialInitiator, reconciliation, disagreement, forgiven;
    private int apologySlot = -1;
    private int socialTicks, conversationTicks, nextSocialScan;

    public MyrmidWorkerEntity(EntityType<? extends MyrmidWorkerEntity> type, Level level) { super(type, level); }
    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createLivingAttributes().add(Attributes.MAX_HEALTH, 20.0)
            .add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.FOLLOW_RANGE, 16.0);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SOCIAL_POSE, NEUTRAL);
        builder.define(COLONY_PALETTE, -1);
        builder.define(DISPLAY_ITEM, ItemStack.EMPTY);
    }
    private void socialPose(int pose) { entityData.set(SOCIAL_POSE, pose); }
    private String poseClip() {
        return switch (entityData.get(SOCIAL_POSE)) {
            case TALK -> (getUUID().hashCode() & 1) == 0 ? "myrmid.talk.casual" : "myrmid.talk.casual_b";
            case LISTEN -> (getUUID().hashCode() & 1) == 0 ? "myrmid.talk.listen" : "myrmid.talk.listen_b";
            case REST -> "myrmid.rest.lazy";
            case CONSIDER -> "myrmid.feud.reconcile_consider";
            case DEFENSIVE -> "myrmid.colony.raise_gaster";
            case RELUCTANT -> "myrmid.feud.reluctant_approach";
            default -> null;
        };
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        goalSelector.addGoal(1, new NegotiateGoal());
        goalSelector.addGoal(2, new ReturnHomeGoal());
        goalSelector.addGoal(2, new AvoidPredatorHabitatGoal(this));
        goalSelector.addGoal(3, new InspectItemGoal());
        goalSelector.addGoal(4, new SocialGoal());
        goalSelector.addGoal(5, new RestGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public int myrmidColony() {
        int palette = entityData.get(COLONY_PALETTE);
        return palette < 0 ? Math.floorMod(getUUID().hashCode(), 4) : palette;
    }
    public String colonyId() { return colonyId; }
    /** Natural residents use the existing persistent home and palette fields. */
    public void assignNaturalColony(ServerLevel level,MyrmidColonyData.Colony colony){
        if(!colonyId.isEmpty())return;
        home=colony;colonyId=colony.id();colonyDimension=level.dimension().identifier().toString();
        entityData.set(COLONY_PALETTE,colony.palette());
    }
    /** The colony this worker currently belongs to and can reach (null when homeless or away from its dimension). */
    public MyrmidColonyData.Colony home() { return home; }
    /** Saw a player take from colony stores: a personal grudge and a visible warning, but no attack. */
    public void witnessTheft(ServerLevel server, Player thief, int severity) {
        playerTrust.change(thief.getUUID(), -2 * severity);
        getLookControl().setLookAt(thief, 30F, 30F);
        server.broadcastEntityEvent(this, WARNING);
        socialParticles(server, this, false);
    }
    public boolean isNestmate(MyrmidWorkerEntity other) {
        return !colonyId.isEmpty() && colonyId.equals(other.colonyId) && colonyDimension.equals(other.colonyDimension);
    }
    private boolean foreignTo(MyrmidWorkerEntity other) {
        return !(colonyId.isEmpty() && other.colonyId.isEmpty()) && !isNestmate(other);
    }
    private void refreshColony(ServerLevel level) {
        if (tickCount < nextColonyCheck) return;
        nextColonyCheck = tickCount + 80 + random.nextInt(40);
        MyrmidColonyData data = MyrmidColonyData.get(level);
        String dimension = level.dimension().identifier().toString();
        if (colonyId.isEmpty()) {
            home = data.recruiterAt(level, blockPosition());
            if (home != null) {
                colonyId = home.id();
                colonyDimension = dimension;
                entityData.set(COLONY_PALETTE, home.palette());
                socialParticles(level, this, true);
                level.broadcastEntityEvent(this, (byte)117);
                if (partner != null && foreignTo(partner)) endEncounter();
            }
        } else {
            // Destruction or interdimensional travel does not silently reassign a worker.
            home = colonyDimension.equals(dimension) ? data.validate(level, colonyId) : null;
            if (home != null) entityData.set(COLONY_PALETTE, home.palette());
        }
    }
    private int colonyReputation(UUID player) { return home == null ? 0 : home.reputationOf(player); }
    /** Outside the colony's physical network territory (Scentstone + every connected Scentnode), not just far from
     * the founding anchor - a worker near a satellite Scentnode is still "home" even far from the Scentstone. */
    private boolean outsideHome() {
        return home != null && level() instanceof ServerLevel server
            && !net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidNetwork.get(server).inTerritory(home, blockPosition());
    }
    public MyrmidTraits traits() {
        UUID id = getUUID();
        if (!id.equals(traitId)) { traitId = id; traits = MyrmidTraits.from(id); }
        return traits;
    }
    public MyrmidPersonality personality() { return traits().animation(); }
    public MyrmidInventory inventory() { return inventory; }
    public int trustOf(UUID player) { return playerTrust.get(player); }
    public int familiarityWith(UUID worker) { return acquaintances.get(worker); }
    @Override public MyrmidAnimator myrmidAnimator() {
        int seed = getUUID().hashCode();
        if (animator == null || animator.seed != seed) animator = new MyrmidAnimator(seed, personality());
        return animator;
    }
    @Override public void tick() {
        super.tick();
        if (level().isClientSide()) {
            MyrmidAnimator a = myrmidAnimator();
            a.setState(poseClip());
            // Subtle individual overlays, attenuated during authored action states.
            float w = entityData.get(SOCIAL_POSE) == NEUTRAL ? 0.22F : 0.0F;
            a.setEmotion("myrmid.personality.lazy", w * traits().laziness() / 100F);
            a.setEmotion("myrmid.personality.industrious", w * traits().diligence() / 100F);
            a.setEmotion("myrmid.personality.friendly", w * traits().friendliness() / 100F);
            a.setEmotion("myrmid.personality.curious", w * traits().curiosity() / 100F);
            a.tick(this);
            myrmidAnimator().drainEvents();
            return;
        }
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        initializeStarterGoods();
        refreshColony(server);
        if (home != null) {
            MyrmidColonyData data = MyrmidColonyData.get(server);
            data.rooms().tick(server, data, home);
        }
        if (displayTicks > 0) {
            --displayTicks;
            if (pendingReaction != 0 && displayTicks == reactionAt) {
                server.broadcastEntityEvent(this, pendingReaction);
                pendingReaction = 0;
                feedbackParticles(server, pendingFeedback);
                pendingFeedback = FEEDBACK_NONE;
            }
            if (displayTicks == 0) clearDisplayedItem();
        }
        tickNegotiation(server);
        if (greetingCooldown > 0) --greetingCooldown;
        if (investigateCooldown > 0) --investigateCooldown;
        if (socialCooldown > 0) --socialCooldown;
        if (restCooldown > 0) --restCooldown;
        if (partner != null && (!partner.isAlive() || partner.isRemoved() || partner.level() != level()
                || partner.partner != this || isInWater() || hurtTime > 0)) endEncounter();
        if (tickCount % 10 != 0) return;
        Player nearby = server.players().stream()
            .filter(p -> p.isAlive() && !p.isSpectator() && distanceToSqr(p) <= 16 && hasLineOfSight(p))
            .min(Comparator.comparingDouble(p -> distanceToSqr(p))).orElse(null);
        // Treat a stranger as a visitor, not an automatic combat target.
        Player distrusted = server.players().stream()
            .filter(p -> p.isAlive() && !p.isSpectator() && distanceToSqr(p) <= 25 && hasLineOfSight(p)
                && (trustOf(p.getUUID()) <= -20 || colonyReputation(p.getUUID()) <= -20))
            .min(Comparator.comparingDouble(p -> distanceToSqr(p))).orElse(null);
        MyrmidWorkerEntity foreign = colonyId.isEmpty() ? null : server.getEntitiesOfClass(MyrmidWorkerEntity.class,
            getBoundingBox().inflate(4), m -> m != this && m.isAlive() && foreignTo(m)
                && distanceToSqr(m) <= 16 && hasLineOfSight(m))
            .stream().min(Comparator.comparingDouble(m -> distanceToSqr(m))).orElse(null);
        LivingEntity threat = distrusted != null ? distrusted : foreign;
        boolean shouldDefend = threat != null && hurtTime == 0 && !outsideHome();
        if (shouldDefend && partner != null) endEncounter();
        if (shouldDefend != defensive) {
            defensive = shouldDefend;
            socialPose(defensive ? DEFENSIVE : (resting && traits().laziness() >= 50 ? REST : NEUTRAL));
            server.broadcastEntityEvent(this, defensive ? WARNING : RELAX);
            if (defensive) {
                clearDisplayedItem();
                socialParticles(server, this, false);
            }
        }
        if (defensive && threat != null) {
            getLookControl().setLookAt(threat, 30F, 30F);
            if (tickCount % 80 == 0) socialParticles(server, this, false);
        }
        if (nearby != null && !playerWasNear && greetingCooldown == 0 && partner == null && !defensive && displayTicks == 0 && hurtTime == 0) {
            int trust = Math.min(trustOf(nearby.getUUID()), colonyReputation(nearby.getUUID()));
            if (trust >= 0 && random.nextInt(100) < Math.clamp(traits().friendliness() + trust / 2, 5, 95)) {
                getLookControl().setLookAt(nearby, 30F, 30F);
                server.broadcastEntityEvent(this, GREET);
                investigateCooldown = 65;
            }
            greetingCooldown = 160;
        }
        playerWasNear = nearby != null;
    }
    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        // Empty hand opens bartering; sneaking keeps the old "show me something" behaviour; gift foods stay gifts.
        if (held.isEmpty() && hand == InteractionHand.MAIN_HAND && !player.isSecondaryUseActive() && !player.isSpectator()) {
            if (level() instanceof ServerLevel server) tryOpenBarter(server, player);
            return InteractionResult.SUCCESS;
        }
        if (!held.isEmpty() && !traits().acceptsGiftType(held)) return super.mobInteract(player, hand);
        if (player.isSpectator()) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel server && investigateCooldown == 0 && displayTicks == 0 && partner == null && hurtTime == 0) {
            getLookControl().setLookAt(player, 30F, 30F);
            if (held.isEmpty()) {
                ItemStack sample = inventory.firstItem();
                if (!sample.isEmpty() && !defensive) inspectItem(server, sample, (byte)0);
                else server.broadcastEntityEvent(this, INVESTIGATE);
            } else {
                int preference = traits().preference(held);
                ItemStack preview = held.copyWithCount(1);
                if (preference < 0 || !inventory.insertOne(held)) {
                    inspectItem(server, preview, preference < 0 ? GIFT_DISLIKE : REJECT);
                } else {
                    if (!player.isCreative()) held.shrink(1);
                    playerTrust.change(player.getUUID(), preference == 2 ? 8 : 3);
                    MyrmidColonyData.get(server).changeReputation(home, player.getUUID(), preference == 2 ? 3 : 1);
                    inspectItem(server, preview, preference == 2 ? GIFT_FAVORITE : GIFT_ORDINARY);
                }
            }
            investigateCooldown = 90;
        }
        return InteractionResult.SUCCESS;
    }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hit = super.hurtServer(level, source, amount);
        if (hit) {
            clearDisplayedItem();
            endEncounter();
            greetingCooldown = 200;
            if (source.getEntity() instanceof Player p) {
                playerTrust.change(p.getUUID(), -20);
                MyrmidColonyData.get(level).changeReputation(home, p.getUUID(), -12);
            }
        }
        return hit;
    }
    @Override public void handleEntityEvent(byte id) {
        switch (id) {
            case EXAMINE_QUICK -> myrmidAnimator().play("myrmid.trade.examine_quick");
            case EXAMINE_CAREFUL -> myrmidAnimator().play("myrmid.trade.examine_careful");
            case 117 -> myrmidAnimator().play("myrmid.colony.recognize_member");
            case GREET -> myrmidAnimator().play("myrmid.greet");
            case INVESTIGATE -> myrmidAnimator().play("myrmid.investigate");
            case OFFER -> myrmidAnimator().play("myrmid.trade.offer");
            case RECEIVE -> myrmidAnimator().play("myrmid.trade.receive");
            case REJECT -> myrmidAnimator().play("myrmid.trade.reject");
            case DISAGREE -> myrmidAnimator().play("myrmid.feud.mild_disagree");
            case FEUD_REFUSE -> myrmidAnimator().play("myrmid.feud.refuse");
            case APOLOGY_OFFER -> myrmidAnimator().play("myrmid.feud.reconcile_offer");
            case APOLOGY_ACCEPT -> myrmidAnimator().play("myrmid.feud.reconcile_accept");
            case APOLOGY_REJECT -> myrmidAnimator().play("myrmid.feud.reconcile_reject");
            case MAKE_UP -> myrmidAnimator().play("myrmid.feud.make_up");
            case GIFT_FAVORITE -> myrmidAnimator().play("myrmid.friend.gift_appreciate");
            case GIFT_ORDINARY -> myrmidAnimator().play("myrmid.friend.gift_indifferent");
            case GIFT_DISLIKE -> myrmidAnimator().play("myrmid.friend.gift_dislike");
            case REST_END -> myrmidAnimator().play("myrmid.rest.reluctant_start");
            case TRADE_ACCEPT -> myrmidAnimator().play("myrmid.trade.accept");
            case TRADE_ACCEPT_EAGER -> myrmidAnimator().play("myrmid.trade.accept_eager");
            case TRADE_HESITATE -> myrmidAnimator().play("myrmid.trade.hesitate");
            case TRADE_REJECT_FIRM -> myrmidAnimator().play("myrmid.trade.reject_firm");
            case TRADE_COMPLETE -> myrmidAnimator().play("myrmid.trade.complete");
            case TRADE_COUNTEROFFER -> myrmidAnimator().play("myrmid.trade.counteroffer");
            case TRADE_DISINTEREST -> myrmidAnimator().play("myrmid.trade.disinterest");
            case WARNING -> myrmidAnimator().play("myrmid.colony.warning");
            case RELAX -> myrmidAnimator().play("myrmid.colony.relax");
            default -> super.handleEntityEvent(id);
        }
    }
    private boolean available() {
        return isAlive() && !isRemoved() && partner == null && negotiation == null && !resting && !defensive && !outsideHome() && socialCooldown == 0
            && displayTicks == 0 && hurtTime == 0 && onGround() && !isInWater() && investigateCooldown == 0;
    }
    private boolean feudingWith(MyrmidWorkerEntity other) {
        return familiarityWith(other.getUUID()) < 0 || other.familiarityWith(getUUID()) < 0;
    }
    private boolean validPartner() {
        return partner != null && partner.partner == this && partner.isAlive() && !partner.isRemoved()
            && partner.level() == level() && hurtTime == 0 && partner.hurtTime == 0
            && !isInWater() && !partner.isInWater() && onGround() && partner.onGround()
            && !foreignTo(partner) && !outsideHome() && !partner.outsideHome() && distanceToSqr(partner) <= 100;
    }
    private void endEncounter() {
        MyrmidWorkerEntity other = partner;
        if (other == null) return;
        partner = null;
        clearDisplayedItem();
        socialPose(NEUTRAL);
        socialInitiator = false;
        socialCooldown = traits().socialCooldown() + random.nextInt(100);
        getNavigation().stop();
        if (other.partner == this) {
            other.partner = null;
            other.clearDisplayedItem();
            other.socialPose(NEUTRAL);
            other.socialInitiator = false;
            other.socialCooldown = other.traits().socialCooldown() + other.random.nextInt(100);
            other.getNavigation().stop();
        }
    }
    private final class SocialGoal extends Goal {
        SocialGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() {
            if (partner != null) return validPartner();
            if (!available() || !(level() instanceof ServerLevel server)) return false;
            // Stagger expensive queries; at most one bounded neighborhood scan every two seconds.
            if (tickCount < nextSocialScan) return false;
            nextSocialScan = tickCount + 40 + random.nextInt(20);
            if (random.nextInt(100) >= traits().sociability()) return false;
            boolean tryApology = random.nextInt(100) < (traits().generosity() + traits().friendliness()) / 3;
            MyrmidWorkerEntity next = server.getEntitiesOfClass(MyrmidWorkerEntity.class, getBoundingBox().inflate(7),
                    m -> m != MyrmidWorkerEntity.this && !foreignTo(m) && m.available() && hasLineOfSight(m) && distanceToSqr(m) <= 49
                        && (!feudingWith(m) || (tryApology && inventory.hasApologyGift(m.traits()))))
                .stream().min(Comparator.comparingDouble(m -> distanceToSqr(m)
                    + (feudingWith(m) ? -8.0 : -familiarityWith(m.getUUID()) * 0.04)))
                .orElse(null);
            if (next == null) { socialCooldown = 40; return false; }
            partner = next;
            socialInitiator = true;
            socialTicks = 0;
            conversationTicks = 0;
            reconciliation = feudingWith(next);
            if (reconciliation) socialPose(RELUCTANT);
            disagreement = false;
            forgiven = false;
            apologySlot = -1;
            next.partner = MyrmidWorkerEntity.this;
            next.socialInitiator = false;
            return true;
        }
        @Override public boolean canContinueToUse() { return validPartner(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void start() { getNavigation().stop(); }
        @Override public void stop() { endEncounter(); }
        @Override public void tick() {
            if (!validPartner() || !(level() instanceof ServerLevel server)) { endEncounter(); return; }
            MyrmidWorkerEntity other = partner;
            getLookControl().setLookAt(other, 30F, 30F);
            if (!socialInitiator) { getNavigation().stop(); return; }
            if (++socialTicks > 420) { endEncounter(); return; }
            float distance = Math.max(traits().personalSpace(), other.traits().personalSpace());
            if (distanceToSqr(other) > distance * distance || !hasLineOfSight(other)) {
                if (conversationTicks > 0) { endEncounter(); return; }
                if (socialTicks % 10 == 1) getNavigation().moveTo(other, 0.85);
                return;
            }
            getNavigation().stop();
            other.getNavigation().stop();
            other.getLookControl().setLookAt(MyrmidWorkerEntity.this, 30F, 30F);
            ++conversationTicks;
            if (reconciliation) {
                tickApology(server, other);
                return;
            }
            if (conversationTicks == 1) server.broadcastEntityEvent(MyrmidWorkerEntity.this, GREET);
            if (conversationTicks == 18) server.broadcastEntityEvent(other, GREET);
            if (conversationTicks == 60) { socialPose(TALK); other.socialPose(LISTEN); }
            if (conversationTicks == 112 && !disagreement) { socialPose(LISTEN); other.socialPose(TALK); }
            if (conversationTicks == 68) {
                int chance = Math.clamp((100 - Math.min(traits().patience(), other.traits().patience())) / 8
                    + (100 - Math.min(traits().friendliness(), other.traits().friendliness())) / 20, 2, 16);
                if (random.nextInt(100) < chance) {
                    disagreement = true;
                    socialPose(NEUTRAL);
                    other.socialPose(NEUTRAL);
                    acquaintances.set(other.getUUID(), -10 - (100 - traits().patience()) / 3);
                    other.acquaintances.set(getUUID(), -10 - (100 - other.traits().patience()) / 3);
                    server.broadcastEntityEvent(MyrmidWorkerEntity.this, DISAGREE);
                    socialParticles(server, MyrmidWorkerEntity.this, false);
                } else if (random.nextInt(100) < Math.max(traits().curiosity(), other.traits().curiosity())) {
                    server.broadcastEntityEvent(other, INVESTIGATE);
                }
            }
            if (disagreement) {
                if (conversationTicks == 96) {
                    server.broadcastEntityEvent(other, FEUD_REFUSE);
                    socialParticles(server, other, false);
                }
                if (conversationTicks >= 140) endEncounter();
                return;
            }
            if (conversationTicks == 145) {
                socialPose(NEUTRAL);
                other.socialPose(NEUTRAL);
                boolean shared = false;
                if (random.nextInt(100) < traits().generosity())
                    shared = shareWith(server, MyrmidWorkerEntity.this, other);
                if (!shared && random.nextInt(100) < other.traits().generosity())
                    shareWith(server, other, MyrmidWorkerEntity.this);
                acquaintances.change(other.getUUID(), 2);
                other.acquaintances.change(getUUID(), 2);
            }
            if (conversationTicks >= 190) endEncounter();
        }
    }
    private void tickApology(ServerLevel server, MyrmidWorkerEntity other) {
        if (conversationTicks == 1) {
            // Attentive workers may select a suitable gift; others guess from their belongings.
            boolean thoughtful = random.nextInt(100) < traits().curiosity();
            apologySlot = inventory.selectApologyGift(other.traits(), thoughtful, random);
            if (apologySlot < 0) { endEncounter(); return; }
            socialPose(NEUTRAL);
            other.socialPose(CONSIDER);
            showItem(inventory.item(apologySlot), 115);
            server.broadcastEntityEvent(this, APOLOGY_OFFER);
        }
        // Allow the longer Stage 5 offer to finish before moving the item.
        if (conversationTicks == 80) {
            other.socialPose(NEUTRAL);
            ItemStack gift = inventory.item(apologySlot);
            int preference = other.traits().preference(gift);
            int chance = preference == 2 ? Math.min(95, 75 + other.traits().patience() / 4)
                : preference == 0 ? 20 + other.traits().patience() / 2 : 0;
            forgiven = !gift.isEmpty() && chance > 0 && random.nextInt(100) < chance
                && inventory.transferOne(apologySlot, other.inventory);
            if (forgiven) {
                clearDisplayedItem();
                other.showItem(gift, 55);
                acquaintances.set(other.getUUID(), 10);
                other.acquaintances.set(getUUID(), 10);
                server.broadcastEntityEvent(other, APOLOGY_ACCEPT);
                socialParticles(server, other, true);
            } else {
                if (!gift.isEmpty() && preference < 0) other.acquaintances.change(getUUID(), -3);
                server.broadcastEntityEvent(other, APOLOGY_REJECT);
                socialParticles(server, other, false);
            }
        }
        if (forgiven && conversationTicks == 145) {
            server.broadcastEntityEvent(this, MAKE_UP);
            socialParticles(server, this, true);
        }
        if (forgiven && conversationTicks == 165) server.broadcastEntityEvent(other, MAKE_UP);
        if (conversationTicks >= (forgiven ? 245 : 145)) endEncounter();
    }
    private static void socialParticles(ServerLevel server, MyrmidWorkerEntity worker, boolean happy) {
        if (happy) server.sendParticles(ParticleTypes.HAPPY_VILLAGER, worker.getX(), worker.getY() + 1.65,
            worker.getZ(), 3, 0.18, 0.12, 0.18, 0.01);
        else server.sendParticles(ParticleTypes.ANGRY_VILLAGER, worker.getX(), worker.getY() + 1.65,
            worker.getZ(), 1, 0.12, 0.1, 0.12, 0.0);
    }
    private static boolean shareWith(ServerLevel server, MyrmidWorkerEntity donor, MyrmidWorkerEntity receiver) {
        ItemStack shared = donor.inventory.shareOneForDisplay(receiver.inventory, receiver.traits());
        if (shared.isEmpty()) return false;
        donor.showItem(shared, 24);
        receiver.showItem(shared, 45);
        server.broadcastEntityEvent(donor, OFFER);
        server.broadcastEntityEvent(receiver, RECEIVE);
        receiver.acquaintances.change(donor.getUUID(), 5);
        return true;
    }
    private final class InspectItemGoal extends Goal {
        InspectItemGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return displayTicks > 0 && partner == null && !defensive && !outsideHome() && !isInWater() && hurtTime == 0; }
        @Override public boolean canContinueToUse() { return canUse(); }
        @Override public void start() { getNavigation().stop(); }
        @Override public void tick() { getNavigation().stop(); }
    }
    private final class ReturnHomeGoal extends Goal {
        private int retryAt, nextPath;
        private BlockPos section;  // the nearest connected network element to navigate toward, not always the anchor
        ReturnHomeGoal() { setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() {
            if (tickCount < retryAt || !outsideHome() || isInWater() || !(level() instanceof ServerLevel server)) return false;
            section = net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidNetwork.get(server).nearestSection(home, blockPosition());
            return server.isLoaded(section);
        }
        @Override public boolean canContinueToUse() {
            return home != null && section != null && section.distSqr(blockPosition()) > 16 * 16
                && !isInWater() && !getNavigation().isDone();
        }
        @Override public void start() {
            endEncounter();
            nextPath = 0;
            tick();
        }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void tick() {
            if (home == null || tickCount < nextPath) return;
            nextPath = tickCount + 20;
            // Re-pick the nearest section each path (it may change as nodes come and go) and navigate beside it,
            // not into its solid model.
            if (level() instanceof ServerLevel server)
                section = net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidNetwork.get(server).nearestSection(home, blockPosition());
            BlockPos pos = section != null ? section : home.anchor();
            for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos target = pos.relative(direction);
                if (level().getBlockState(target).isAir() && level().getBlockState(target.above()).isAir()
                    && getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 0.9)) return;
            }
            getNavigation().stop();
        }
        @Override public void stop() { retryAt = tickCount + 60; getNavigation().stop(); }
    }
    private final class RestGoal extends Goal {
        private int remaining;
        RestGoal() { setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() {
            return partner == null && negotiation == null && !defensive && restCooldown == 0 && onGround() && !isInWater() && hurtTime == 0;
        }
        @Override public boolean canContinueToUse() {
            return remaining > 0 && partner == null && negotiation == null && !defensive && !outsideHome() && onGround() && !isInWater() && hurtTime == 0;
        }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void start() {
            resting = true;
            if (traits().laziness() >= 50) socialPose(REST);
            remaining = traits().breakDurationTicks();
            getNavigation().stop();
        }
        @Override public void tick() { --remaining; getNavigation().stop(); }
        @Override public void stop() {
            resting = false;
            if (entityData.get(SOCIAL_POSE) == REST) {
                socialPose(NEUTRAL);
                if (remaining <= 0 && level() instanceof ServerLevel server)
                    server.broadcastEntityEvent(MyrmidWorkerEntity.this, REST_END);
            }
            restCooldown = traits().breakIntervalTicks() + random.nextInt(80);
        }
    }
    // -- bartering ------------------------------------------------------------------------------------------------
    private static final int HAGGLE_MEMORY = 8, PATIENCE_REGEN_TICKS = 30, EXHAUSTED_TICKS = 1200;
    private int maxHagglePatience() { return 30 + traits().patience(); }
    private Haggle haggle(UUID player) {
        long now = level().getGameTime();
        Haggle h = haggles.remove(player);
        if (h == null) { h = new Haggle(); h.patience = maxHagglePatience(); h.updated = now; }
        if (h.exhaustedUntil > 0 && now >= h.exhaustedUntil) {
            h.exhaustedUntil = 0;
            h.patience = Math.max(h.patience, maxHagglePatience() / 2);
        }
        if (h.exhaustedUntil == 0 && negotiation == null) {
            h.patience = (int) Math.min(maxHagglePatience(), h.patience + (now - h.updated) / PATIENCE_REGEN_TICKS);
        }
        h.updated = now;
        haggles.put(player, h);
        while (haggles.size() > HAGGLE_MEMORY) haggles.remove(haggles.keySet().iterator().next());
        return h;
    }
    public boolean negotiationExhausted(Player player) { return haggle(player.getUUID()).exhaustedUntil > 0; }
    public int negotiationPatiencePercent(Player player) {
        Haggle h = haggle(player.getUUID());
        return h.exhaustedUntil > 0 ? 0 : Math.clamp(h.patience * 100 / maxHagglePatience(), 0, 100);
    }
    /** Poor offers and endless "show me another" wear patience down; at zero the worker stops haggling for a while. */
    public void spendNegotiationPatience(ServerLevel server, Player player, int cost) {
        Haggle h = haggle(player.getUUID());
        h.patience -= cost;
        if (h.patience <= 0) { h.patience = 0; h.exhaustedUntil = server.getGameTime() + EXHAUSTED_TICKS; }
    }
    /** One insult changes nothing lasting; every third one is remembered personally and by the colony. */
    public void noteInsult(ServerLevel server, Player player) {
        Haggle h = haggle(player.getUUID());
        if (++h.insults % 3 == 0) {
            playerTrust.change(player.getUUID(), -4);
            MyrmidColonyData.get(server).changeReputation(home, player.getUUID(), -1);
        }
    }
    public void completeBarter(ServerLevel server, Player player, boolean eager) {
        Haggle h = haggle(player.getUUID());
        h.patience = Math.min(maxHagglePatience(), h.patience + 8);
        playerTrust.change(player.getUUID(), eager ? 3 : 2);
    }
    public boolean isNegotiatingWith(net.chickalo.bugsbugsandmorebugs.inventory.MyrmidBarterMenu menu) { return negotiation == menu; }
    public boolean canKeepNegotiating() { return !defensive && hurtTime == 0 && partner == null && !isInWater(); }
    public void endNegotiation(net.chickalo.bugsbugsandmorebugs.inventory.MyrmidBarterMenu menu) {
        if (negotiation != menu) return;
        negotiation = null;
        clearDisplayedItem();
        investigateCooldown = 40;
    }
    private void tryOpenBarter(ServerLevel server, Player player) {
        getLookControl().setLookAt(player, 30F, 30F);
        UUID id = player.getUUID();
        if (negotiation != null) {
            if (negotiation.player() != player)
                player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.bugsbugsandmorebugs.barter.busy"));
            return;
        }
        if (defensive || trustOf(id) <= -20 || colonyReputation(id) <= -20) {
            server.broadcastEntityEvent(this, REJECT);
            player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.bugsbugsandmorebugs.barter.refuses"));
            return;
        }
        if (partner != null || hurtTime > 0 || isInWater()) return;
        if (negotiationExhausted(player)) {
            server.broadcastEntityEvent(this, FEUD_REFUSE);
            player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.bugsbugsandmorebugs.barter.tired"));
            return;
        }
        clearDisplayedItem();
        getNavigation().stop();
        player.openMenu(new net.minecraft.world.SimpleMenuProvider((containerId, inventory, p) -> {
            negotiation = null;
            var menu = new net.chickalo.bugsbugsandmorebugs.inventory.MyrmidBarterMenu(containerId, inventory, this);
            negotiation = menu;
            return menu;
        }, getDisplayName()));
    }
    /** Frees a lock whose player closed the interface without the menu noticing (crash, odd disconnect). */
    private void tickNegotiation(ServerLevel server) {
        if (negotiation == null) return;
        Player p = negotiation.player();
        if (p.isRemoved() || p.containerMenu != negotiation) {
            negotiation = null;
            clearDisplayedItem();
            return;
        }
        getNavigation().stop();
        getLookControl().setLookAt(p, 30F, 30F);
        // Hold the offered goods up while waiting (only between examinations, never over a pending reaction).
        if (displayTicks == 0) showItem(negotiation.offeredGoods(), 100);
    }
    /** Animation, particles and (once) a sound for a negotiation state change; never repeated per tick. */
    public void barterFeedback(ServerLevel server, int state, ItemStack examined) {
        byte reaction;
        int feedback = FEEDBACK_NONE;
        switch (state) {
            case net.chickalo.bugsbugsandmorebugs.inventory.MyrmidBarterMenu.STATE_OFFERING -> {
                clearDisplayedItem();
                showItem(examined, 60);
                server.broadcastEntityEvent(this, OFFER);
                return;
            }
            case net.chickalo.bugsbugsandmorebugs.inventory.MyrmidBarterMenu.STATE_ENTHUSIASTIC -> { reaction = TRADE_ACCEPT_EAGER; feedback = FEEDBACK_DELIGHTED; }
            case net.chickalo.bugsbugsandmorebugs.inventory.MyrmidBarterMenu.STATE_ACCEPTED -> { reaction = TRADE_ACCEPT; feedback = FEEDBACK_HAPPY; }
            case net.chickalo.bugsbugsandmorebugs.inventory.MyrmidBarterMenu.STATE_FAVORITE -> { reaction = GIFT_FAVORITE; feedback = FEEDBACK_DELIGHTED; }
            case net.chickalo.bugsbugsandmorebugs.inventory.MyrmidBarterMenu.STATE_HESITANT -> reaction = TRADE_HESITATE;
            case net.chickalo.bugsbugsandmorebugs.inventory.MyrmidBarterMenu.STATE_UNFAVORABLE -> { reaction = REJECT; feedback = FEEDBACK_SMOKE; }
            case net.chickalo.bugsbugsandmorebugs.inventory.MyrmidBarterMenu.STATE_INSULTED -> { reaction = TRADE_REJECT_FIRM; feedback = FEEDBACK_ANGRY; }
            case net.chickalo.bugsbugsandmorebugs.inventory.MyrmidBarterMenu.STATE_DISLIKED -> { reaction = GIFT_DISLIKE; feedback = FEEDBACK_SMOKE; }
            case net.chickalo.bugsbugsandmorebugs.inventory.MyrmidBarterMenu.STATE_PROPOSED -> reaction = TRADE_COUNTEROFFER;
            case net.chickalo.bugsbugsandmorebugs.inventory.MyrmidBarterMenu.STATE_EXHAUSTED -> {
                clearDisplayedItem();
                server.broadcastEntityEvent(this, FEUD_REFUSE);
                feedbackParticles(server, FEEDBACK_ANGRY);
                return;
            }
            case net.chickalo.bugsbugsandmorebugs.inventory.MyrmidBarterMenu.STATE_COMPLETED -> {
                clearDisplayedItem();
                showItem(examined, 50);
                server.broadcastEntityEvent(this, TRADE_COMPLETE);
                feedbackParticles(server, FEEDBACK_HAPPY);
                server.playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.ITEM_PICKUP,
                    net.minecraft.sounds.SoundSource.NEUTRAL, 0.4F, 0.9F + random.nextFloat() * 0.2F);
                return;
            }
            default -> reaction = TRADE_DISINTEREST;
        }
        clearDisplayedItem();
        if (examined.isEmpty()) {
            server.broadcastEntityEvent(this, reaction);
            feedbackParticles(server, feedback);
        } else {
            // Examine the goods first (existing examination clips), then react once.
            inspectItem(server, examined.copyWithCount(1), reaction);
            pendingFeedback = feedback;
        }
    }
    private void feedbackParticles(ServerLevel server, int feedback) {
        double y = getY() + 1.65;
        switch (feedback) {
            case FEEDBACK_HAPPY -> server.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), y, getZ(), 2, 0.15, 0.1, 0.15, 0.01);
            case FEEDBACK_DELIGHTED -> server.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), y, getZ(), 6, 0.25, 0.15, 0.25, 0.02);
            case FEEDBACK_SMOKE -> server.sendParticles(ParticleTypes.SMOKE, getX(), y, getZ(), 3, 0.1, 0.05, 0.1, 0.0);
            case FEEDBACK_ANGRY -> server.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), y, getZ(), 1, 0.12, 0.1, 0.12, 0.0);
            default -> { }
        }
    }
    private final class NegotiateGoal extends Goal {
        NegotiateGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return negotiation != null; }
        @Override public boolean canContinueToUse() { return negotiation != null; }
        @Override public void start() { getNavigation().stop(); }
        @Override public void tick() { getNavigation().stop(); }
    }
    /** Small, ordinary personal possessions, not a restocking or loot-on-open mechanism. */
    private void initializeStarterGoods() {
        if (starterGoodsInitialized) return;
        starterGoodsInitialized = true;
        if (!inventory.firstItem().isEmpty()) return;
        var goods = new java.util.ArrayList<net.minecraft.world.item.Item>(java.util.List.of(
                net.minecraft.world.item.Items.BROWN_MUSHROOM,
                net.minecraft.world.item.Items.RED_MUSHROOM,
                net.minecraft.world.item.Items.WHEAT_SEEDS,
                net.minecraft.world.item.Items.STICK,
                net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidContent.HONEYDEW));
        int stacks = 1 + random.nextInt(3);
        for (int i = 0; i < stacks; i++) {
            ItemStack item = new ItemStack(goods.remove(random.nextInt(goods.size())));
            int count = 1 + random.nextInt(4);
            for (int j = 0; j < count; j++) {
                if (!inventory.insertOne(item)) break;
            }
        }
    }
    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putBoolean("MyrmidStarterGoodsInitialized", starterGoodsInitialized);
        out.putString("MyrmidColonyId", colonyId);
        out.putString("MyrmidColonyDimension", colonyDimension);
        out.putInt("MyrmidColonyPalette", entityData.get(COLONY_PALETTE));
        inventory.save(out);
        playerTrust.save(out, "MyrmidTrust");
        acquaintances.save(out, "MyrmidFamiliar");
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        colonyId = in.read("MyrmidColonyId", Codec.STRING).orElse("");
        colonyDimension = in.read("MyrmidColonyDimension", Codec.STRING).orElse("");
        entityData.set(COLONY_PALETTE, Math.clamp(in.getIntOr("MyrmidColonyPalette", -1), -1, 3));
        home = null;
        nextColonyCheck = 0;
        inventory.load(in);
        // Legacy saves default to initialized, even when their inventories are empty.
        starterGoodsInitialized = in.getBooleanOr("MyrmidStarterGoodsInitialized", true);
        playerTrust.load(in, "MyrmidTrust");
        acquaintances.load(in, "MyrmidFamiliar");
    }
}
