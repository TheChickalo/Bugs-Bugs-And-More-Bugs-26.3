package net.chickalo.bugsbugsandmorebugs.entity.myrmid;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.chickalo.bugsbugsandmorebugs.block.entity.SupplyCrateBlockEntity;
import net.chickalo.bugsbugsandmorebugs.inventory.SupplyCrateStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;

/**
 * Communal colony storage: which Supply Crates belong to which colony, plus short-lived reservations so future
 * workers can claim goods or space before walking to a crate.
 *
 * <p>The index only remembers <i>where</i> colony crates are. Quantities are always read live from the crates'
 * real inventories, and every insertion or extraction physically moves items, so this class can never create or
 * duplicate goods. Crates in unloaded chunks are simply skipped (never force-loaded). Reservations are transient:
 * they expire on their own and are all released on restart.
 */
public final class MyrmidColonyStorage extends SavedData {
    /** Colony reputation at which a player may take from colony stores without it counting as theft. */
    public static final int TRUSTED_ACCESS = 50;
    /** Default lifetime of a reservation, in ticks (one minute). */
    public static final int DEFAULT_RESERVATION_TICKS = 1200;
    private static final int WITNESS_RANGE = 16;

    private record Entry(String colony, List<BlockPos> crates) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("colony").forGetter(Entry::colony),
            BlockPos.CODEC.listOf().fieldOf("crates").forGetter(Entry::crates)
        ).apply(i, Entry::new));
    }
    private static final Codec<MyrmidColonyStorage> CODEC = Entry.CODEC.listOf().xmap(MyrmidColonyStorage::new,
        storage -> {
            List<Entry> out = new ArrayList<>();
            storage.crates.forEach((colony, set) -> out.add(new Entry(colony, new ArrayList<>(set))));
            return out;
        });
    private static final SavedDataType<MyrmidColonyStorage> TYPE = new SavedDataType<>(
        MyrmidContent.id("myrmid_colony_storage"), MyrmidColonyStorage::new, CODEC, null);

    public enum Kind { ITEMS, SPACE }
    /** A claim on {@code count} items like {@code template} (ITEMS) or room for them (SPACE) in one crate. */
    public record Reservation(UUID id, UUID holder, String colony, BlockPos crate, ItemStack template, int count,
                              Kind kind, long expiresAt) {
        public Reservation { crate = crate.immutable(); template = template.copyWithCount(1); }
        boolean matches(BlockPos pos, ItemStack stack) {
            return crate.equals(pos) && ItemStack.isSameItemSameComponents(template, stack);
        }
    }

    private final Map<String, Set<BlockPos>> crates = new HashMap<>();
    private final Map<UUID, Reservation> reservations = new LinkedHashMap<>();

    public MyrmidColonyStorage() {}
    private MyrmidColonyStorage(List<Entry> saved) {
        for (Entry e : saved) for (BlockPos p : e.crates()) crates.computeIfAbsent(e.colony(), k -> new HashSet<>()).add(p.immutable());
    }
    public static MyrmidColonyStorage get(ServerLevel level) { return level.getDataStorage().computeIfAbsent(TYPE); }

    // -- index ---------------------------------------------------------------------------------------------
    public void register(String colony, BlockPos pos) {
        if (colony.isEmpty()) return;
        if (crates.computeIfAbsent(colony, k -> new HashSet<>()).add(pos.immutable())) setDirty();
    }
    public void unregister(BlockPos pos) {
        boolean changed = false;
        for (Iterator<Set<BlockPos>> it = crates.values().iterator(); it.hasNext(); ) {
            Set<BlockPos> set = it.next();
            changed |= set.remove(pos);
            if (set.isEmpty()) it.remove();
        }
        reservations.values().removeIf(r -> r.crate().equals(pos));
        if (changed) setDirty();
    }
    /** Every known crate position of a colony, loaded or not. */
    public Set<BlockPos> knownCrates(String colony) { return Set.copyOf(crates.getOrDefault(colony, Set.of())); }

    /** Loaded crates that still belong to this colony. Stale entries (block gone or ownership changed) are pruned. */
    public List<SupplyCrateBlockEntity> accessibleCrates(ServerLevel level, MyrmidColonyData.Colony colony) {
        List<SupplyCrateBlockEntity> out = new ArrayList<>();
        Set<BlockPos> set = crates.get(colony.id());
        if (set == null) return out;
        boolean pruned = false;
        for (Iterator<BlockPos> it = set.iterator(); it.hasNext(); ) {
            BlockPos pos = it.next();
            if (!level.isLoaded(pos)) continue;
            if (level.getBlockEntity(pos) instanceof SupplyCrateBlockEntity crate && colony.id().equals(crate.colonyOwnerId())) {
                out.add(crate);
            } else {
                it.remove();
                pruned = true;
            }
        }
        if (pruned) setDirty();
        return out;
    }

    // -- queries -------------------------------------------------------------------------------------------
    /** Items physically present in the colony's loaded crates. */
    public int quantity(ServerLevel level, MyrmidColonyData.Colony colony, Predicate<ItemStack> filter) {
        int n = 0;
        for (SupplyCrateBlockEntity crate : accessibleCrates(level, colony))
            for (int i = 0; i < crate.getContainerSize(); i++) {
                ItemStack s = crate.getItem(i);
                if (!s.isEmpty() && filter.test(s)) n += s.getCount();
            }
        return n;
    }
    /** Items like {@code template} that are present and not reserved by anyone other than {@code holder}. */
    public int available(ServerLevel level, MyrmidColonyData.Colony colony, ItemStack template, UUID holder) {
        releaseExpired(level);
        int n = 0;
        for (SupplyCrateBlockEntity crate : accessibleCrates(level, colony)) n += availableIn(crate, template, holder);
        return n;
    }
    public List<SupplyCrateBlockEntity> cratesContaining(ServerLevel level, MyrmidColonyData.Colony colony, Predicate<ItemStack> filter) {
        List<SupplyCrateBlockEntity> out = new ArrayList<>();
        for (SupplyCrateBlockEntity crate : accessibleCrates(level, colony))
            for (int i = 0; i < crate.getContainerSize(); i++)
                if (!crate.getItem(i).isEmpty() && filter.test(crate.getItem(i))) { out.add(crate); break; }
        return out;
    }
    public List<SupplyCrateBlockEntity> cratesWithSpaceFor(ServerLevel level, MyrmidColonyData.Colony colony, ItemStack template, UUID holder) {
        releaseExpired(level);
        List<SupplyCrateBlockEntity> out = new ArrayList<>();
        for (SupplyCrateBlockEntity crate : accessibleCrates(level, colony))
            if (spaceIn(crate, template, holder) > 0) out.add(crate);
        return out;
    }

    // -- moving goods ----------------------------------------------------------------------------------------
    /** Moves as much of {@code stack} as fits into colony crates; returns what did not fit. Never duplicates. */
    public ItemStack insert(ServerLevel level, MyrmidColonyData.Colony colony, ItemStack stack, UUID holder) {
        releaseExpired(level);
        if (stack.isEmpty() || !SupplyCrateStorage.canStore(stack)) return stack;
        ItemStack rest = stack.copy();
        for (SupplyCrateBlockEntity crate : accessibleCrates(level, colony)) {
            int room = Math.min(spaceIn(crate, rest, holder), rest.getCount());
            if (room <= 0) continue;
            int moved = mergeInto(crate, rest.copyWithCount(room));
            rest.shrink(moved);
            consume(holder, crate.getBlockPos(), rest, moved, Kind.SPACE);
            if (rest.isEmpty()) break;
        }
        return rest;
    }
    /** Physically removes up to {@code amount} of the first matching item type; honours others' reservations. */
    public ItemStack extract(ServerLevel level, MyrmidColonyData.Colony colony, Predicate<ItemStack> filter, int amount, UUID holder) {
        releaseExpired(level);
        ItemStack taken = ItemStack.EMPTY;
        for (SupplyCrateBlockEntity crate : accessibleCrates(level, colony)) {
            for (int i = 0; i < crate.getContainerSize() && amount > 0; i++) {
                ItemStack s = crate.getItem(i);
                if (s.isEmpty() || !filter.test(s)) continue;
                if (!taken.isEmpty() && !ItemStack.isSameItemSameComponents(taken, s)) continue;
                int free = Math.min(amount, Math.min(s.getCount(), availableIn(crate, s, holder)));
                if (free <= 0) continue;
                ItemStack part = crate.removeItem(i, free);
                consume(holder, crate.getBlockPos(), part, part.getCount(), Kind.ITEMS);
                if (taken.isEmpty()) taken = part; else taken.grow(part.getCount());
                amount -= part.getCount();
            }
            if (amount <= 0) break;
        }
        return taken;
    }

    // -- reservations -----------------------------------------------------------------------------------------
    /** Atomically reserves {@code count} items like {@code template}; returns the reservations, or none at all. */
    public List<Reservation> reserveItems(ServerLevel level, MyrmidColonyData.Colony colony, UUID holder, ItemStack template,
                                          int count, int ticks) {
        return reserve(level, colony, holder, template, count, ticks, Kind.ITEMS);
    }
    /** Atomically reserves room for {@code count} items like {@code template}. */
    public List<Reservation> reserveSpace(ServerLevel level, MyrmidColonyData.Colony colony, UUID holder, ItemStack template,
                                          int count, int ticks) {
        return reserve(level, colony, holder, template, count, ticks, Kind.SPACE);
    }
    private List<Reservation> reserve(ServerLevel level, MyrmidColonyData.Colony colony, UUID holder, ItemStack template,
                                      int count, int ticks, Kind kind) {
        releaseExpired(level);
        if (count <= 0 || template.isEmpty()) return List.of();
        List<SupplyCrateBlockEntity> crates = accessibleCrates(level, colony);
        int total = 0;
        for (SupplyCrateBlockEntity crate : crates)
            total += kind == Kind.ITEMS ? availableIn(crate, template, null) : spaceIn(crate, template, null);
        if (total < count) return List.of();
        List<Reservation> made = new ArrayList<>();
        long expires = level.getGameTime() + Math.max(1, ticks);
        for (SupplyCrateBlockEntity crate : crates) {
            int here = Math.min(count, kind == Kind.ITEMS ? availableIn(crate, template, null) : spaceIn(crate, template, null));
            if (here <= 0) continue;
            Reservation r = new Reservation(UUID.randomUUID(), holder, colony.id(), crate.getBlockPos(), template, here, kind, expires);
            reservations.put(r.id(), r);
            made.add(r);
            count -= here;
            if (count <= 0) break;
        }
        return made;
    }
    public void release(UUID reservation) { reservations.remove(reservation); }
    public void releaseHolder(UUID holder) { reservations.values().removeIf(r -> r.holder().equals(holder)); }
    /** Drops expired reservations and those whose crate is gone. Called by every query, so never accumulates. */
    public void releaseExpired(ServerLevel level) {
        long now = level.getGameTime();
        reservations.values().removeIf(r -> r.expiresAt() <= now
            || (level.isLoaded(r.crate()) && !(level.getBlockEntity(r.crate()) instanceof SupplyCrateBlockEntity)));
    }
    public List<Reservation> reservationsOf(UUID holder) {
        List<Reservation> out = new ArrayList<>();
        for (Reservation r : reservations.values()) if (r.holder().equals(holder)) out.add(r);
        return out;
    }

    private int reserved(BlockPos pos, ItemStack stack, Kind kind, UUID except) {
        int n = 0;
        for (Reservation r : reservations.values())
            if (r.kind() == kind && r.matches(pos, stack) && !r.holder().equals(except)) n += r.count();
        return n;
    }
    private int availableIn(SupplyCrateBlockEntity crate, ItemStack template, UUID holder) {
        int present = 0;
        for (int i = 0; i < crate.getContainerSize(); i++)
            if (ItemStack.isSameItemSameComponents(crate.getItem(i), template)) present += crate.getItem(i).getCount();
        return Math.max(0, present - reserved(crate.getBlockPos(), template, Kind.ITEMS, holder));
    }
    /** Room for {@code template} in one crate, minus room other holders have already claimed there. */
    private int spaceIn(SupplyCrateBlockEntity crate, ItemStack template, UUID holder) {
        if (!SupplyCrateStorage.canStore(template)) return 0;
        int max = template.getMaxStackSize(), room = 0;
        for (int i = 0; i < crate.getContainerSize(); i++) {
            ItemStack s = crate.getItem(i);
            if (s.isEmpty()) room += max;
            else if (ItemStack.isSameItemSameComponents(s, template)) room += Math.max(0, Math.min(max, s.getMaxStackSize()) - s.getCount());
        }
        for (Reservation r : reservations.values()) {
            if (r.kind() != Kind.SPACE || !r.crate().equals(crate.getBlockPos()) || r.holder().equals(holder)) continue;
            room -= ItemStack.isSameItemSameComponents(r.template(), template) ? r.count()
                : (int) Math.ceil(r.count() / (double) r.template().getMaxStackSize()) * max;
        }
        return Math.max(0, room);
    }
    private static int mergeInto(SupplyCrateBlockEntity crate, ItemStack stack) {
        int start = stack.getCount();
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            for (int i = 0; i < crate.getContainerSize() && !stack.isEmpty(); i++) {
                ItemStack s = crate.getItem(i);
                if (pass == 0 && !s.isEmpty() && ItemStack.isSameItemSameComponents(s, stack)) {
                    int add = Math.min(stack.getCount(), s.getMaxStackSize() - s.getCount());
                    if (add > 0) { s.grow(add); stack.shrink(add); }
                } else if (pass == 1 && s.isEmpty()) {
                    crate.setItem(i, stack.copy());
                    stack.setCount(0);
                }
            }
        }
        if (stack.getCount() != start) crate.setChanged();
        return start - stack.getCount();
    }
    /** Uses up a holder's own reservations as the goods they covered actually move. */
    private void consume(UUID holder, BlockPos pos, ItemStack stack, int amount, Kind kind) {
        if (holder == null || amount <= 0) return;
        for (Reservation r : new ArrayList<>(reservations.values())) {
            if (amount <= 0) break;
            if (!r.holder().equals(holder) || r.kind() != kind || !r.matches(pos, stack)) continue;
            reservations.remove(r.id());
            if (r.count() > amount)
                reservations.put(r.id(), new Reservation(r.id(), holder, r.colony(), pos, r.template(), r.count() - amount, kind, r.expiresAt()));
            amount -= r.count();
        }
    }

    // -- colony economy hooks -----------------------------------------------------------------------------------
    /** How much the colony currently wants food: scarce stores raise it, overflowing stores lower it. */
    public double demandFactor(ServerLevel level, MyrmidColonyData.Colony colony, ItemStack stack) {
        if (colony == null || !(stack.has(DataComponents.FOOD) || stack.is(net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidContent.HONEYDEW)))
            return 1.0;
        int stored = quantity(level, colony, s -> ItemStack.isSameItemSameComponents(s, stack));
        return stored < 16 ? 1.2 : stored > 128 ? 0.85 : 1.0;
    }

    // -- player access ---------------------------------------------------------------------------------------------
    public static boolean trusted(MyrmidColonyData.Colony colony, Player player) {
        return colony == null || colony.reputationOf(player.getUUID()) >= TRUSTED_ACCESS;
    }

    /**
     * One theft event (closing a crate after taking from it, breaking it, blowing it up): a single colony reputation
     * penalty scaled by what was taken, and a personal grudge in workers who saw it. Never applied per tick.
     */
    public static void reportTheft(ServerLevel level, MyrmidColonyData.Colony colony, Player player, BlockPos pos, double value) {
        if (colony == null || value <= 0 || player.isCreative() || player.isSpectator()) return;
        int severity = (int) Math.clamp(1 + value / 12.0, 1, 15);
        MyrmidColonyData.get(level).changeReputation(colony, player.getUUID(), -severity);
        player.sendOverlayMessage(Component.translatable("message.bugsbugsandmorebugs.colony_store.theft"));
        for (MyrmidWorkerEntity worker : level.getEntitiesOfClass(MyrmidWorkerEntity.class, new AABB(pos).inflate(WITNESS_RANGE),
                w -> w.isAlive() && colony.id().equals(w.colonyId()) && w.hasLineOfSight(player)))
            worker.witnessTheft(level, player, severity);
    }
}
