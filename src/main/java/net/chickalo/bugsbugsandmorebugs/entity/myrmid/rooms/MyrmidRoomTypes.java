package net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidContent;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms.MyrmidRoomType.Access;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms.MyrmidRoomType.Capacity;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The seven Myrmid room types. Thresholds mirror scripts/myrmid/recognize.py, which validates them headlessly. */
public final class MyrmidRoomTypes {
    private MyrmidRoomTypes() {}

    public static TagKey<Block> tag(String path) {
        return TagKey.create(Registries.BLOCK, MyrmidContent.id("myrmid_room/" + path));
    }

    /** Non-structural full blocks (crates, fungal beds, Scentstone, leaves): part of a chamber, never its walls. */
    public static final TagKey<Block> FURNISHING = tag("furnishing");

    public static final MyrmidRoomType SCENT_CHAMBER = new MyrmidRoomType("scent_chamber", tag("scent_chamber"),
        Access.ADJACENT, 0, 1, 1, 12, Capacity.GATHERING_SPACE, false);
    public static final MyrmidRoomType NURSERY = new MyrmidRoomType("nursery", tag("nursery"),
        Access.ADJACENT, 4, 1, 2, 6, Capacity.PER_FIXTURE, false); // brood bedding has four brood cells
    public static final MyrmidRoomType SLEEPING_QUARTERS = new MyrmidRoomType("sleeping_quarters", tag("sleeping_quarters"),
        Access.ON_OR_ADJACENT, 1, 1, 2, 4, Capacity.PER_FIXTURE, false);
    public static final MyrmidRoomType STOREROOM = new MyrmidRoomType("storeroom", tag("storeroom"),
        Access.ADJACENT, 1, 1, 3, 4, Capacity.PER_FIXTURE, false);
    public static final MyrmidRoomType FUNGAL_GARDEN = new MyrmidRoomType("fungal_garden", tag("fungal_garden"),
        Access.ADJACENT, 1, 1, 2, 6, Capacity.PER_FIXTURE, false);
    public static final MyrmidRoomType BARTERING_HALL = new MyrmidRoomType("bartering_hall", tag("bartering_hall"),
        Access.ON_OR_ADJACENT, 1, 1, 2, 9, Capacity.PER_FIXTURE, false);
    /** Forage = the same blocks AphidEntity feeds on (#crops, #leaves, #flowers); needs a reachable honeydew trough. */
    public static final MyrmidRoomType APHID_PASTURE = new MyrmidRoomType("aphid_pasture", tag("aphid_pasture_forage"),
        Access.ON_OR_ADJACENT, 1, 4, 4, 20, Capacity.PER_FIXTURE, true, tag("aphid_pasture_infrastructure"), 1);

    public static final List<MyrmidRoomType> ALL = List.of(SCENT_CHAMBER, NURSERY, SLEEPING_QUARTERS, STOREROOM,
        FUNGAL_GARDEN, BARTERING_HALL, APHID_PASTURE);
    private static final Map<String, MyrmidRoomType> BY_ID = new LinkedHashMap<>();
    static { for (MyrmidRoomType t : ALL) BY_ID.put(t.id(), t); }

    public static MyrmidRoomType byId(String id) { return BY_ID.get(id); }

    /** The room type whose functional block this is, or null. Dedicated fixtures win over forage. */
    public static MyrmidRoomType of(BlockState state) {
        if (state.isAir()) return null;
        for (MyrmidRoomType t : ALL) if (state.is(t.fixtures())) return t;
        return null;
    }
}
