package net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.chickalo.bugsbugsandmorebugs.block.custom.MyrmidColonyBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Baked example settlements (data/bugsbugsandmorebugs/myrmid_settlement/&lt;culture&gt;_&lt;size&gt;.json, written by
 * scripts/myrmid/settlement.py) for creative test worlds. Each file is a palette plus row runs
 * {@code [y, z, x0, length, paletteIndex]} relative to the surface entrance; cells not listed keep the existing
 * terrain, so the settlement is carved into whatever ground it is placed in. The layout itself (room placement,
 * hallway choice, vertical modules) is procedural and validated offline: every room is recognised and reachable on
 * foot from the entrance. This is a test fixture, not natural colony generation.
 */
public final class MyrmidSettlements {
    private MyrmidSettlements() {}

    private static final String ROOT = "/data/bugsbugsandmorebugs/myrmid_settlement/";
    public static final List<String> SIZES = List.of("small", "established", "large", "grand");

    public record Placed(int blocks, int scentstones, List<BlockPos> scentstonePositions) {}

    public static List<String> names() {
        try (InputStream in = MyrmidSettlements.class.getResourceAsStream(ROOT + "index.json")) {
            if (in == null) return List.of();
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            List<String> out = new ArrayList<>();
            for (JsonElement e : root.getAsJsonArray("settlements")) out.add(e.getAsString());
            return out;
        } catch (Exception e) {
            return List.of();
        }
    }

    /**
     * Carves the settlement with its surface entrance at {@code entrance} (the walking level of the entrance passage).
     * Structure is placed before attachments; afterwards every Scentstone is activated so the colony is founded and
     * room recognition starts immediately.
     */
    public static Optional<Placed> place(ServerLevel level, String culture, String size, BlockPos entrance) {
        String name = culture + "_" + size;
        if (!name.matches("[a-z_]+")) return Optional.empty();
        try (InputStream in = MyrmidSettlements.class.getResourceAsStream(ROOT + name + ".json")) {
            if (in == null) return Optional.empty();
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray pal = root.getAsJsonArray("palette");
            BlockState[] states = new BlockState[pal.size()];
            for (int i = 0; i < states.length; i++) {
                states[i] = MyrmidRoomTemplates.parseState(pal.get(i).getAsString());
                if (states[i] == null) throw new IllegalStateException("Unknown block state " + pal.get(i));
            }
            JsonArray runs = root.getAsJsonArray("runs");
            // BBMB Grand: reject layouts reaching the Sundering Horizon.
            if (size.equals("grand")) {
                for (JsonElement e : runs) {
                    int y = entrance.getY() + e.getAsJsonArray().get(0).getAsInt();
                    if (y < -57 || y >= 640) return Optional.empty();
                }
            }
            int placed = 0;
            List<BlockPos> scentstones = new ArrayList<>();
            List<BlockPos> newCrates = new ArrayList<>();
            Map<BlockPos, BlockState> hanging = new HashMap<>();
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (int pass = 0; pass < 2; pass++) {
                for (JsonElement e : runs) {
                    JsonArray r = e.getAsJsonArray();
                    int y = r.get(0).getAsInt(), z = r.get(1).getAsInt(), x0 = r.get(2).getAsInt(), len = r.get(3).getAsInt();
                    BlockState s = states[r.get(4).getAsInt()];
                    boolean attachment = !s.isAir() && s.getCollisionShape(level, entrance).isEmpty();
                    if ((pass == 0) == attachment) continue;
                    for (int x = x0; x < x0 + len; x++) {
                        cursor.set(entrance.getX() + x, entrance.getY() + y, entrance.getZ() + z);
                        if (MyrmidHangingPlacement.isHanging(s)) {
                            hanging.put(cursor.immutable(), s);
                            continue;
                        }
                        boolean newCrate = s.getBlock() instanceof MyrmidColonyBlocks.SupplyCrate
                                && !level.getBlockState(cursor).is(s.getBlock());
                        level.setBlock(cursor, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        if (newCrate && level.getBlockState(cursor).is(s.getBlock()))
                            newCrates.add(cursor.immutable());
                        placed++;
                        if (s.getBlock() instanceof MyrmidColonyBlocks.Scentstone) scentstones.add(cursor.immutable());
                    }
                }
            }
            placed += MyrmidHangingPlacement.place(level, hanging);
            for (BlockPos p : scentstones) {
                if (level.getBlockState(p).getBlock() instanceof MyrmidColonyBlocks.Scentstone stone) stone.activate(level, p);
            }
            for (BlockPos pos : newCrates) seedNewCrate(level, pos, culture);
            return Optional.of(new Placed(placed, scentstones.size(), scentstones));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to place Myrmid settlement " + name, e);
        }
    }

    // Initial supplies for freshly placed creative test settlements, not an automatic restock.
    private static void seedNewCrate(ServerLevel level, BlockPos pos, String culture) {
        if (!(level.getBlockEntity(pos) instanceof net.chickalo.bugsbugsandmorebugs.block.entity.SupplyCrateBlockEntity crate)
                || !crate.isEmpty()) return;
        var random = level.getRandom();
        var goods = new ArrayList<net.minecraft.world.item.Item>(List.of(
                net.minecraft.world.item.Items.BROWN_MUSHROOM,
                net.minecraft.world.item.Items.RED_MUSHROOM,
                net.minecraft.world.item.Items.STICK,
                net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidContent.HONEYDEW));
        if (culture.equals("red_clay")) goods.add(net.minecraft.world.item.Items.CLAY_BALL);
        var slots = new ArrayList<Integer>();
        for (int i = 0; i < crate.getContainerSize(); i++) slots.add(i);
        int stacks = 2 + random.nextInt(3);
        for (int i = 0; i < stacks && !goods.isEmpty() && !slots.isEmpty(); i++) {
            var item = goods.remove(random.nextInt(goods.size()));
            int slot = slots.remove(random.nextInt(slots.size()));
            crate.setItem(slot, new net.minecraft.world.item.ItemStack(item, 2 + random.nextInt(5)));
        }
        crate.setChanged();
    }
}
