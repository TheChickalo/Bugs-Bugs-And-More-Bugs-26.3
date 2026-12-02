package net.chickalo.bugsbugsandmorebugs.block.entity;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import net.chickalo.bugsbugsandmorebugs.block.custom.MyrmidColonyBlocks;
import net.chickalo.bugsbugsandmorebugs.inventory.SupplyCrateMenu;
import net.chickalo.bugsbugsandmorebugs.inventory.SupplyCrateStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Nine-slot Myrmid storage. Contents are kept when the crate is broken (they travel in the item's container
 * component, like a Shulker Box) and are never spilled on removal.
 */
public class SupplyCrateBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    private static final int[] ALL_SLOTS = IntStream.range(0, SupplyCrateStorage.SIZE).toArray();
    /** How often an open crate re-checks that its viewers really still have it open. */
    public static final int VIEWER_RECHECK_TICKS = 5;
    private NonNullList<ItemStack> items = NonNullList.withSize(SupplyCrateStorage.SIZE, ItemStack.EMPTY);
    // Transient: never saved. A stale "open" block state after a restart is corrected by the scheduled re-check.
    private final Set<UUID> viewers = new HashSet<>();

    public SupplyCrateBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SUPPLY_CRATE, pos, state);
    }

    @Override protected Component getDefaultName() {
        return Component.translatable("container.bugsbugsandmorebugs.supply_crate");
    }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> items) { this.items = items; }
    @Override public int getContainerSize() { return SupplyCrateStorage.SIZE; }
    @Override protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return SupplyCrateMenu.forBlock(id, inventory, this);
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
    }
    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
    }

    // -- item form ------------------------------------------------------------------------------------------
    /** A filled crate's drop is marked unstackable; consume that marker so it is never stored on the block. */
    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        components.get(DataComponents.MAX_STACK_SIZE);
    }
    @Override protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!isEmpty()) components.set(DataComponents.MAX_STACK_SIZE, 1);
    }
    /** Contents go into the dropped item, never onto the ground. */
    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) { }

    // -- container rules ------------------------------------------------------------------------------------
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return SupplyCrateStorage.canStore(stack); }
    @Override public int[] getSlotsForFace(Direction side) { return ALL_SLOTS; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return SupplyCrateStorage.canStore(stack);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return true; }

    // -- open / closed state ----------------------------------------------------------------------------------
    public void viewerOpened(Player player) {
        if (!(level instanceof ServerLevel server) || player.isSpectator()) return;
        boolean first = viewers.isEmpty();
        if (viewers.add(player.getUUID()) && first) {
            setOpen(server, true);
            server.scheduleTick(worldPosition, getBlockState().getBlock(), VIEWER_RECHECK_TICKS);
        }
    }
    public void viewerClosed(Player player) {
        if (!(level instanceof ServerLevel server)) return;
        if (viewers.remove(player.getUUID()) && viewers.isEmpty()) setOpen(server, false);
    }
    /** Drops viewers who logged out or whose open menu is no longer this crate; keeps re-checking while open. */
    public void recheckViewers(ServerLevel server) {
        viewers.removeIf(id -> {
            ServerPlayer player = server.getServer().getPlayerList().getPlayer(id);
            return player == null || !(player.containerMenu instanceof SupplyCrateMenu menu) || !menu.isFor(this);
        });
        if (viewers.isEmpty()) setOpen(server, false);
        else server.scheduleTick(worldPosition, getBlockState().getBlock(), VIEWER_RECHECK_TICKS);
    }
    private void setOpen(ServerLevel server, boolean open) {
        BlockState state = getBlockState();
        if (!state.hasProperty(MyrmidColonyBlocks.SupplyCrate.OPEN) || state.getValue(MyrmidColonyBlocks.SupplyCrate.OPEN) == open) return;
        server.setBlock(worldPosition, state.setValue(MyrmidColonyBlocks.SupplyCrate.OPEN, open), Block.UPDATE_ALL);
        server.playSound(null, worldPosition, open ? SoundEvents.BARREL_OPEN : SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS,
                0.5F, server.getRandom().nextFloat() * 0.1F + 0.95F);
    }

    /** Exposed for menus: the live crate container (hoppers use this same object). */
    public Container container() { return this; }
}
