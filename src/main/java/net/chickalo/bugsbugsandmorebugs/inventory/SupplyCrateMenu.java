package net.chickalo.bugsbugsandmorebugs.inventory;

import net.chickalo.bugsbugsandmorebugs.block.entity.SupplyCrateBlockEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * One row of nine crate slots above the standard player inventory. Backed either by a placed crate's block
 * entity, or by one specific crate stack held in the player's hand. A held crate is locked in place while its
 * interface is open: it cannot be picked up, swapped, thrown, collected by double-click or put into itself.
 */
public class SupplyCrateMenu extends AbstractContainerMenu {
    public static final int CRATE_SLOTS = 9, PLAYER_START = 9, PLAYER_END = 45;
    private final Container crate;
    private final SupplyCrateBlockEntity blockEntity;     // placed crate, else null
    private final ItemStack heldCrate;                    // the exact hand-held stack being edited, else EMPTY
    private final int heldInventorySlot;                  // its player-inventory index (hotbar 0-8 or offhand), else -1
    private final Player player;
    private Slot lockedSlot;
    // Contents when an untrusted player opened a living colony's crate; compared on close to find what left it.
    private java.util.List<ItemStack> colonySnapshot;

    /** Client-side constructor (the client never needs to know the backing object). */
    public SupplyCrateMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SupplyCrateStorage.SIZE), null, ItemStack.EMPTY, -1);
    }

    public static SupplyCrateMenu forBlock(int id, Inventory inventory, SupplyCrateBlockEntity crate) {
        return new SupplyCrateMenu(id, inventory, crate, crate, ItemStack.EMPTY, -1);
    }

    public static SupplyCrateMenu forHeld(int id, Inventory inventory, int inventorySlot, ItemStack crate) {
        return new SupplyCrateMenu(id, inventory, new HeldCrateContainer(crate, inventory.player, inventorySlot),
                null, crate, inventorySlot);
    }

    protected SupplyCrateMenu(int id, Inventory inventory, Container crate, SupplyCrateBlockEntity blockEntity,
                              ItemStack heldCrate, int heldInventorySlot) {
        super(ModMenus.SUPPLY_CRATE, id);
        checkContainerSize(crate, SupplyCrateStorage.SIZE);
        this.crate = crate;
        this.blockEntity = blockEntity;
        this.heldCrate = heldCrate;
        this.heldInventorySlot = heldInventorySlot;
        this.player = inventory.player;
        for (int i = 0; i < CRATE_SLOTS; i++) {
            addSlot(new Slot(crate, i, 8 + i * 18, 20) {
                @Override public boolean mayPlace(ItemStack stack) { return SupplyCrateStorage.canStore(stack); }
            });
        }
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                addPlayerSlot(inventory, col + row * 9 + 9, 8 + col * 18, 51 + row * 18);
        for (int col = 0; col < 9; col++) addPlayerSlot(inventory, col, 8 + col * 18, 109);
        if (blockEntity != null) {
            blockEntity.viewerOpened(player);
            if (player.level() instanceof ServerLevel server) {
                var colony = blockEntity.owningColony(server);
                if (colony != null && !net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidColonyStorage.trusted(colony, player)) {
                    colonySnapshot = new java.util.ArrayList<>();
                    for (int i = 0; i < crate.getContainerSize(); i++) colonySnapshot.add(crate.getItem(i).copy());
                }
            }
        }
    }

    private void addPlayerSlot(Inventory inventory, int index, int x, int y) {
        if (index == heldInventorySlot) {
            lockedSlot = addSlot(new Slot(inventory, index, x, y) {
                @Override public boolean mayPickup(Player player) { return false; }
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        } else {
            addSlot(new Slot(inventory, index, x, y));
        }
    }

    public boolean isFor(SupplyCrateBlockEntity crate) { return blockEntity == crate; }
    public boolean isHeld() { return heldInventorySlot >= 0; }

    @Override public boolean stillValid(Player player) {
        if (blockEntity != null) return Container.stillValidBlockEntity(blockEntity, player);
        if (heldInventorySlot >= 0) return player.isAlive() && player.getInventory().getItem(heldInventorySlot) == heldCrate;
        return true;
    }

    @Override public void clicked(int slotId, int button, ContainerInput input, Player player) {
        if (heldInventorySlot >= 0) {
            if (lockedSlot != null && slotId == lockedSlot.index) return;
            // Number keys / F swap the hovered slot with a hotbar or offhand slot: never with the open crate.
            if (input == ContainerInput.SWAP && (button == heldInventorySlot
                    || (button == 40 && heldInventorySlot == Inventory.SLOT_OFFHAND))) return;
        }
        super.clicked(slotId, button, input, player);
    }

    @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot != lockedSlot && super.canTakeItemForPickAll(stack, slot);
    }
    @Override public boolean canDragTo(Slot slot) { return slot != lockedSlot && super.canDragTo(slot); }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == lockedSlot || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < CRATE_SLOTS) {
            if (!moveItemStackTo(stack, PLAYER_START, PLAYER_END, true)) return ItemStack.EMPTY;
        } else if (!SupplyCrateStorage.canStore(stack) || !moveItemStackTo(stack, 0, CRATE_SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }

    @Override public void removed(Player player) {
        super.removed(player);
        if (blockEntity != null) {
            blockEntity.viewerClosed(player);
            if (colonySnapshot != null && player.level() instanceof ServerLevel server) reportTaken(server, player);
        } else if (crate instanceof HeldCrateContainer held && player.level() instanceof ServerLevel server) {
            held.writeBack();
            server.playSound(null, player.blockPosition(), SoundEvents.BARREL_CLOSE, SoundSource.PLAYERS, 0.5F,
                    server.getRandom().nextFloat() * 0.1F + 0.95F);
        }
    }

    /**
     * Inspecting colony stores is fine; taking is not. Counts only net removals per item type (putting junk in
     * does not offset taking something valuable) and reports them once, when the interface closes.
     */
    private void reportTaken(ServerLevel server, Player player) {
        var colony = blockEntity.owningColony(server);
        if (colony == null || net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidColonyStorage.trusted(colony, player)) return;
        java.util.List<ItemStack> before = merged(colonySnapshot), after = new java.util.ArrayList<>();
        for (int i = 0; i < crate.getContainerSize(); i++) after.add(crate.getItem(i));
        after = merged(after);
        double value = 0;
        for (ItemStack type : before) {
            int now = 0;
            for (ItemStack s : after) if (ItemStack.isSameItemSameComponents(s, type)) now += s.getCount();
            if (type.getCount() > now)
                value += net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidItemValues.unitValue(type) * (type.getCount() - now);
        }
        net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidColonyStorage.reportTheft(server, colony, player, blockEntity.getBlockPos(), value);
    }
    private static java.util.List<ItemStack> merged(java.util.List<ItemStack> stacks) {
        java.util.List<ItemStack> out = new java.util.ArrayList<>();
        outer:
        for (ItemStack s : stacks) {
            if (s.isEmpty()) continue;
            for (ItemStack o : out) if (ItemStack.isSameItemSameComponents(o, s)) { o.grow(s.getCount()); continue outer; }
            out.add(s.copy());
        }
        return out;
    }

    /** Edits one exact crate stack; every change is written straight back into that stack's components. */
    static final class HeldCrateContainer extends SimpleContainer {
        private final ItemStack crate;
        private final Player player;
        private final int inventorySlot;
        private boolean loading = true;

        HeldCrateContainer(ItemStack crate, Player player, int inventorySlot) {
            super(SupplyCrateStorage.SIZE);
            this.crate = crate;
            this.player = player;
            this.inventorySlot = inventorySlot;
            var stored = SupplyCrateStorage.read(crate);
            for (int i = 0; i < stored.size(); i++) setItem(i, stored.get(i));
            loading = false;
        }
        @Override public void setChanged() {
            super.setChanged();
            if (!loading) writeBack();
        }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return SupplyCrateStorage.canStore(stack); }
        @Override public boolean stillValid(Player player) {
            return player.getInventory().getItem(inventorySlot) == crate;
        }
        /** Only ever writes into the stack that was opened, and only while it is still where it was. */
        void writeBack() {
            if (player.getInventory().getItem(inventorySlot) == crate) SupplyCrateStorage.write(crate, getItems());
        }
    }
}
