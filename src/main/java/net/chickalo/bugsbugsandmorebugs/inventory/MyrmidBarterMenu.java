package net.chickalo.bugsbugsandmorebugs.inventory;

import java.util.List;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidAppraisal;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidAppraisal.Offer;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidAppraisal.Verdict;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidWorkerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Myrmid bartering: one reserved preview slot for the Myrmid's goods above one slot for the player's goods.
 * Everything that matters happens on the server: offers are real items reserved in the worker's own inventory,
 * evaluations are re-done on every change, and the exchange re-validates both sides immediately before moving
 * items exactly once. The upper slot is display-only: it holds a copy and can never be taken from.
 */
public class MyrmidBarterMenu extends AbstractContainerMenu {
    // Menu buttons (sent with the vanilla container-button packet).
    public static final int BUTTON_EVALUATE = 0, BUTTON_ACCEPT = 1, BUTTON_MODE = 2, BUTTON_ANOTHER = 3;
    // Synced data.
    public static final int DATA_MODE = 0, DATA_STATE = 1, DATA_PATIENCE = 2, DATA_COUNT = 3;
    public static final int MODE_MYRMID = 0, MODE_PLAYER = 1;
    public static final int STATE_IDLE = 0, STATE_OFFERING = 1, STATE_ENTHUSIASTIC = 2, STATE_ACCEPTED = 3,
        STATE_HESITANT = 4, STATE_UNFAVORABLE = 5, STATE_INSULTED = 6, STATE_DISLIKED = 7, STATE_FAVORITE = 8,
        STATE_PROPOSED = 9, STATE_NO_OFFER = 10, STATE_NO_ROOM = 11, STATE_EXHAUSTED = 12, STATE_COMPLETED = 13,
        STATE_NOTHING_TO_OFFER = 14, STATE_UNTRADEABLE = 15, STATE_NEED_PAYMENT = 16;
    public static final int OFFER_SLOT = 0, PAYMENT_SLOT = 1, PLAYER_START = 2, PLAYER_END = 38;
    /** Free "show me something else" requests per session before each further one costs patience. */
    private static final int FREE_REQUESTS = 2;

    public static boolean acceptable(int state) {
        return state == STATE_ENTHUSIASTIC || state == STATE_ACCEPTED || state == STATE_FAVORITE || state == STATE_PROPOSED;
    }

    private final SimpleContainer offerDisplay = new SimpleContainer(1);
    private final SimpleContainer payment;
    private final ContainerData data;
    private final MyrmidWorkerEntity myrmid;    // server only
    private final Player player;
    private final Slot offerSlot;
    // Server-side session state.
    private Offer offer;                 // what is reserved in the worker's inventory right now
    private ItemStack judgedPayment = ItemStack.EMPTY;
    private int candidateIndex, requests;
    private boolean quiet;               // suppress change handling while the server itself edits the slots

    /** Client constructor. */
    public MyrmidBarterMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    public MyrmidBarterMenu(int id, Inventory inventory, MyrmidWorkerEntity myrmid) {
        super(ModMenus.MYRMID_BARTER, id);
        this.myrmid = myrmid;
        this.player = inventory.player;
        this.data = new SimpleContainerData(DATA_COUNT);
        this.payment = new SimpleContainer(1) {
            @Override public void setChanged() {
                super.setChanged();
                paymentChanged();
            }
        };
        offerSlot = addSlot(new Slot(offerDisplay, 0, 80, 28) {
            @Override public boolean mayPickup(Player player) { return false; }
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(payment, 0, 80, 64));
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 126 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 184));
        addDataSlots(data);
        if (myrmid != null) {
            data.set(DATA_MODE, MODE_MYRMID);
            updatePatience();
            if (myrmid.level() instanceof ServerLevel server) presentNextOffer(server, false);
        }
    }

    public int mode() { return data.get(DATA_MODE); }
    public int state() { return data.get(DATA_STATE); }
    public int patiencePercent() { return data.get(DATA_PATIENCE); }
    public boolean isSession(MyrmidWorkerEntity worker) { return myrmid == worker; }
    public Player player() { return player; }
    /** The goods currently held up for this negotiation (a copy), for the worker to show in its hands. */
    public ItemStack offeredGoods() { return offer == null ? ItemStack.EMPTY : offer.stack(); }

    // -- interaction guards -------------------------------------------------------------------------------------
    @Override public void clicked(int slotId, int button, ContainerInput input, Player player) {
        if (slotId == OFFER_SLOT) return;               // the preview can never be taken, swapped, thrown or filled
        super.clicked(slotId, button, input, player);
    }
    @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot != offerSlot && super.canTakeItemForPickAll(stack, slot);
    }
    @Override public boolean canDragTo(Slot slot) { return slot != offerSlot && super.canDragTo(slot); }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index == OFFER_SLOT) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), original = stack.copy();
        if (index == PAYMENT_SLOT) {
            if (!moveItemStackTo(stack, PLAYER_START, PLAYER_END, true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, PAYMENT_SLOT, PAYMENT_SLOT + 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }

    @Override public boolean stillValid(Player player) {
        if (myrmid == null) return true;
        return player.isAlive() && myrmid.isAlive() && !myrmid.isRemoved() && myrmid.level() == player.level()
            && player.distanceToSqr(myrmid) <= 64.0 && myrmid.isNegotiatingWith(this) && myrmid.canKeepNegotiating();
    }

    /** Closing (or disconnecting, dying, walking off, the worker unloading) returns the payment and frees the goods. */
    @Override public void removed(Player player) {
        super.removed(player);
        if (myrmid == null) return;
        quiet = true;
        clearContainer(player, payment);
        offerDisplay.clearContent();
        releaseOffer();
        myrmid.endNegotiation(this);
    }

    // -- buttons ----------------------------------------------------------------------------------------------------
    @Override public boolean clickMenuButton(Player player, int id) {
        if (myrmid == null || !(myrmid.level() instanceof ServerLevel server) || !stillValid(player)) return false;
        if (myrmid.negotiationExhausted(player)) { setState(STATE_EXHAUSTED); return true; }
        switch (id) {
            case BUTTON_EVALUATE -> evaluate(server);
            case BUTTON_ACCEPT -> exchange(server);
            case BUTTON_MODE -> switchMode(server);
            case BUTTON_ANOTHER -> requestAnother(server);
            default -> { return false; }
        }
        updatePatience();
        return true;
    }

    private void switchMode(ServerLevel server) {
        releaseOffer();
        judgedPayment = ItemStack.EMPTY;
        int mode = mode() == MODE_MYRMID ? MODE_PLAYER : MODE_MYRMID;
        data.set(DATA_MODE, mode);
        if (mode == MODE_MYRMID) presentNextOffer(server, false);
        else setState(STATE_IDLE);
    }

    private void requestAnother(ServerLevel server) {
        if (mode() != MODE_MYRMID) return;
        if (++requests > FREE_REQUESTS) {
            myrmid.spendNegotiationPatience(server, player, 6);
            if (myrmid.negotiationExhausted(player)) { releaseOffer(); setState(STATE_EXHAUSTED); myrmid.barterFeedback(server, STATE_EXHAUSTED, ItemStack.EMPTY); return; }
        }
        candidateIndex++;
        presentNextOffer(server, true);
    }

    /** Myrmid-offering: hold up the next item it is willing to part with (cycling only through what it owns). */
    private void presentNextOffer(ServerLevel server, boolean announce) {
        releaseOffer();
        judgedPayment = ItemStack.EMPTY;
        List<Integer> candidates = MyrmidAppraisal.offerCandidates(myrmid);
        if (candidates.isEmpty()) { setState(STATE_NOTHING_TO_OFFER); return; }
        Offer next = MyrmidAppraisal.offerFromSlot(myrmid, candidates.get(Math.floorMod(candidateIndex, candidates.size())));
        if (next == null || !reserve(next)) { setState(STATE_NOTHING_TO_OFFER); return; }
        setState(STATE_OFFERING);
        if (announce) myrmid.barterFeedback(server, STATE_OFFERING, next.stack());
    }

    private void evaluate(ServerLevel server) {
        ItemStack pay = payment.getItem(0);
        if (pay.isEmpty()) {
            if (mode() == MODE_MYRMID && offer == null) presentNextOffer(server, true);
            else setState(STATE_NEED_PAYMENT);
            return;
        }
        if (mode() == MODE_MYRMID) {
            if (offer == null) { presentNextOffer(server, true); if (offer == null) return; }
            Verdict verdict = MyrmidAppraisal.judge(myrmid, server, player.getUUID(), pay, offer);
            judgedPayment = pay.copy();
            applyVerdict(server, verdict, pay);
        } else {
            releaseOffer();
            judgedPayment = pay.copy();
            if (!net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidItemValues.tradeable(pay)) { react(server, STATE_UNTRADEABLE, pay); return; }
            if (MyrmidAppraisal.dislikes(myrmid, pay)) { myrmid.spendNegotiationPatience(server, player, 8); react(server, STATE_DISLIKED, pay); return; }
            Offer counter = MyrmidAppraisal.counterOffer(myrmid, server, player.getUUID(), pay);
            if (counter == null || !reserve(counter)) { react(server, STATE_NO_OFFER, pay); return; }
            Verdict mood = MyrmidAppraisal.judge(myrmid, server, player.getUUID(), pay, counter);
            react(server, mood == Verdict.FAVORITE ? STATE_FAVORITE : STATE_PROPOSED, pay);
            if (mood == Verdict.FAVORITE) setState(STATE_FAVORITE);
        }
    }

    private void applyVerdict(ServerLevel server, Verdict verdict, ItemStack pay) {
        int state = switch (verdict) {
            case ENTHUSIASTIC -> STATE_ENTHUSIASTIC;
            case ACCEPT -> STATE_ACCEPTED;
            case FAVORITE -> STATE_FAVORITE;
            case HESITANT -> STATE_HESITANT;
            case UNFAVORABLE -> STATE_UNFAVORABLE;
            case INSULTING -> STATE_INSULTED;
            case DISLIKED -> STATE_DISLIKED;
            case UNTRADEABLE -> STATE_UNTRADEABLE;
        };
        int cost = switch (verdict) {
            case HESITANT -> 3;
            case UNFAVORABLE -> 10;
            case INSULTING -> 20;
            case DISLIKED -> 8;
            default -> 0;
        };
        if (cost > 0) myrmid.spendNegotiationPatience(server, player, cost);
        if (verdict == Verdict.INSULTING) myrmid.noteInsult(server, player);
        react(server, myrmid.negotiationExhausted(player) ? STATE_EXHAUSTED : state, pay);
        if (myrmid.negotiationExhausted(player)) releaseOffer();
    }

    private void react(ServerLevel server, int state, ItemStack examined) {
        setState(state);
        myrmid.barterFeedback(server, state, examined);
    }

    /** The exchange itself. Re-validates everything, then moves each item exactly once. */
    private void exchange(ServerLevel server) {
        ItemStack pay = payment.getItem(0);
        if (!acceptable(state()) || offer == null || pay.isEmpty() || !ItemStack.matches(pay, judgedPayment)) return;
        var inventory = myrmid.inventory();
        if (!inventory.holdsReserved(offer.slot(), offer.template(), offer.count())) {
            releaseOffer();
            react(server, STATE_NO_OFFER, ItemStack.EMPTY);
            return;
        }
        if (!inventory.canAcceptAfterRemoving(offer.slot(), offer.count(), pay)) {
            react(server, STATE_NO_ROOM, pay);
            return;
        }
        ItemStack goods = inventory.takeReserved(offer.slot(), offer.count());
        ItemStack paid = pay.copy();
        if (goods.isEmpty() || !inventory.insertAll(paid)) {
            // Cannot happen after the checks above; undo defensively rather than lose anything.
            if (!goods.isEmpty()) inventory.insertAll(goods);
            offer = null;
            react(server, STATE_NO_ROOM, pay);
            return;
        }
        boolean eager = state() == STATE_ENTHUSIASTIC || state() == STATE_FAVORITE;
        quiet = true;
        payment.setItem(0, goods);          // the player's goods were consumed; their purchase takes their place
        offerDisplay.setItem(0, ItemStack.EMPTY);
        quiet = false;
        offer = null;
        judgedPayment = ItemStack.EMPTY;
        candidateIndex = 0;
        myrmid.completeBarter(server, player, eager);
        react(server, STATE_COMPLETED, paid);
        broadcastChanges();
    }

    // -- bookkeeping ----------------------------------------------------------------------------------------------------
    private boolean reserve(Offer next) {
        if (!myrmid.inventory().reserve(next.slot(), next.count())) return false;
        offer = next;
        quiet = true;
        offerDisplay.setItem(0, next.stack());
        quiet = false;
        return true;
    }
    private void releaseOffer() {
        if (offer != null && myrmid != null) myrmid.inventory().release(offer.slot(), offer.count());
        offer = null;
        boolean was = quiet;
        quiet = true;
        offerDisplay.setItem(0, ItemStack.EMPTY);
        quiet = was;
    }
    /** Any change to the payment invalidates an earlier answer; in player-offering mode it also withdraws the proposal. */
    private void paymentChanged() {
        if (myrmid == null || quiet || !(myrmid.level() instanceof ServerLevel)) return;
        if (ItemStack.matches(payment.getItem(0), judgedPayment)) return;
        judgedPayment = ItemStack.EMPTY;
        if (mode() == MODE_PLAYER) {
            releaseOffer();
            setState(STATE_IDLE);
        } else if (state() != STATE_EXHAUSTED && state() != STATE_NOTHING_TO_OFFER) {
            setState(offer == null ? STATE_IDLE : STATE_OFFERING);
        }
    }
    private void setState(int state) { data.set(DATA_STATE, state); }
    private void updatePatience() { if (myrmid != null) data.set(DATA_PATIENCE, myrmid.negotiationPatiencePercent(player)); }
}
