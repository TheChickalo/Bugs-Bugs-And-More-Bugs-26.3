package net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms;

import com.mojang.serialization.Codec;
import java.util.*;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidContent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Dimension-local persistent store of recognised rooms. Kept separate from MyrmidColonyData so the colony save
 * format is unchanged. Persisting means AI can use rooms immediately after a reload, and rooms whose chunks are
 * unloaded are neither forgotten nor re-scanned.
 */
public final class MyrmidRoomData extends SavedData {
    private final Map<String, List<MyrmidRoom>> byColony = new HashMap<>();
    private final Map<Long, String> fixtureOwner = new HashMap<>(); // fixture pos -> room id (no double registration)

    private static final Codec<MyrmidRoomData> CODEC = MyrmidRoom.CODEC.listOf().xmap(MyrmidRoomData::new,
        data -> data.byColony.values().stream().flatMap(List::stream).toList());
    private static final SavedDataType<MyrmidRoomData> TYPE = new SavedDataType<>(
        MyrmidContent.id("myrmid_rooms"), MyrmidRoomData::new, CODEC, null);

    public MyrmidRoomData() {}

    private MyrmidRoomData(List<MyrmidRoom> saved) {
        for (MyrmidRoom r : saved) if (r.roomType() != null) add(r);
    }

    public static MyrmidRoomData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    private void add(MyrmidRoom r) {
        for (BlockPos f : r.fixtures()) {
            String previous = fixtureOwner.get(f.asLong());
            if (previous != null && !previous.equals(r.id())) return; // first registration wins
        }
        byColony.computeIfAbsent(r.colony(), k -> new ArrayList<>()).add(r);
        for (BlockPos f : r.fixtures()) fixtureOwner.put(f.asLong(), r.id());
    }

    private void removeRoom(MyrmidRoom r) {
        List<MyrmidRoom> list = byColony.get(r.colony());
        if (list != null) list.removeIf(x -> x.id().equals(r.id()));
        for (BlockPos f : r.fixtures()) fixtureOwner.remove(f.asLong(), r.id());
    }

    public List<MyrmidRoom> rooms(String colony) {
        return Collections.unmodifiableList(byColony.getOrDefault(colony, List.of()));
    }

    public Optional<MyrmidRoom> byFixture(String colony, BlockPos fixture) {
        String id = fixtureOwner.get(fixture.asLong());
        if (id == null) return Optional.empty();
        return rooms(colony).stream().filter(r -> r.id().equals(id)).findFirst();
    }

    /** Replaces every room of a colony (end of a full pass). */
    public void replaceColony(String colony, List<MyrmidRoom> rooms) {
        for (MyrmidRoom r : new ArrayList<>(byColony.getOrDefault(colony, List.of()))) removeRoom(r);
        byColony.remove(colony);
        for (MyrmidRoom r : rooms) add(r);
        setDirty();
    }

    /** Incremental update: drop {@code stale} rooms and register {@code fresh} ones. */
    public void update(String colony, Collection<MyrmidRoom> stale, Collection<MyrmidRoom> fresh) {
        for (MyrmidRoom r : stale) removeRoom(r);
        for (MyrmidRoom r : fresh) {
            // A fresh analysis is authoritative for its chamber and fixtures.
            for (MyrmidRoom old : new ArrayList<>(byColony.getOrDefault(colony, List.of()))) {
                boolean overlap = old.chamberKey() == r.chamberKey() && old.type().equals(r.type());
                for (BlockPos f : r.fixtures()) overlap |= r.id().equals(old.id()) || old.fixtures().contains(f);
                if (overlap) removeRoom(old);
            }
            add(r);
        }
        setDirty();
    }

    public void removeColony(String colony) {
        for (MyrmidRoom r : new ArrayList<>(byColony.getOrDefault(colony, List.of()))) removeRoom(r);
        byColony.remove(colony);
        setDirty();
    }
}
