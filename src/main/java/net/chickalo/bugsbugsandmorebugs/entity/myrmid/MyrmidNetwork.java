package net.chickalo.bugsbugsandmorebugs.entity.myrmid;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.chickalo.bugsbugsandmorebugs.block.custom.MyrmidColonyBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Physical, expandable colony network: mirrors {@code scripts/myrmid/network.py}. A colony's territory is the union
 * of a cylindrical coverage region (horizontal radius {@link #R}, vertical range {@link #V}) around its founding
 * Scentstone and every Scentnode that is <i>connected</i> to it - never one fixed, ever-growing central radius.
 *
 * <p>A Scentnode only registers when placed inside its colony's already-connected territory; once registered it
 * belongs to that colony permanently (ownership is never transferred, and a competing colony can never claim it).
 * Destroying a node recomputes connectivity for its colony: nodes a chain of links no longer reaches become
 * {@code ISOLATED} but keep their colony id, and restoring a link (or the node) reconnects them. Destroying the
 * anchor itself abandons every node that depended on it. An unloaded chunk is never evidence that a node was
 * destroyed; nodes are only ever removed when the block at their position is actually observed to be gone.
 */
public final class MyrmidNetwork extends SavedData {
    public static final int R = 32, V = 48, RECRUIT = 16;

    public record Node(BlockPos pos, String colonyId, MyrmidColonyBlocks.NodeState state) {
        static final Codec<Node> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockPos.CODEC.fieldOf("pos").forGetter(Node::pos),
            Codec.STRING.fieldOf("colony").forGetter(Node::colonyId),
            MyrmidColonyBlocks.NodeState.CODEC.fieldOf("state").forGetter(Node::state)
        ).apply(i, Node::new));
        public Node { pos = pos.immutable(); }
    }

    // pos -> node. A node's colonyId never changes once set, even once ISOLATED or ABANDONED.
    private final Map<BlockPos, Node> nodes = new HashMap<>();
    private static final Codec<MyrmidNetwork> CODEC = Node.CODEC.listOf().xmap(MyrmidNetwork::new,
        net -> new ArrayList<>(net.nodes.values()));
    private static final SavedDataType<MyrmidNetwork> TYPE = new SavedDataType<>(
        MyrmidContent.id("myrmid_network"), MyrmidNetwork::new, CODEC, null);

    public MyrmidNetwork() {}
    private MyrmidNetwork(List<Node> saved) {
        for (Node n : saved) nodes.put(n.pos(), n);
    }
    public static MyrmidNetwork get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    // -- coverage --------------------------------------------------------------------------------------------
    public static boolean covers(BlockPos centre, BlockPos pos, int r, int v) {
        long dx = pos.getX() - centre.getX(), dz = pos.getZ() - centre.getZ();
        int dy = pos.getY() - centre.getY();
        return dx * dx + dz * dz <= (long) r * r && Math.abs(dy) <= v;
    }
    public static boolean covers(BlockPos centre, BlockPos pos) { return covers(centre, pos, R, V); }
    public static boolean linked(BlockPos a, BlockPos b) { return covers(a, b) || covers(b, a); }

    /** Every connected element (anchor plus ACTIVE nodes) of a colony - the basis of its whole territory. */
    public List<BlockPos> elements(MyrmidColonyData.Colony colony) {
        List<BlockPos> out = new ArrayList<>();
        out.add(colony.anchor());
        for (Node n : nodes.values())
            if (n.colonyId().equals(colony.id()) && n.state() == MyrmidColonyBlocks.NodeState.ACTIVE) out.add(n.pos());
        return out;
    }

    public boolean inTerritory(MyrmidColonyData.Colony colony, BlockPos pos) {
        for (BlockPos e : elements(colony)) if (covers(e, pos)) return true;
        return false;
    }

    /** Colony whose territory covers pos, nearest element wins overlaps (ties: lexicographically smallest id). */
    public MyrmidColonyData.Colony owner(MyrmidColonyData data, BlockPos pos) {
        MyrmidColonyData.Colony best = null;
        double bestDist = Double.MAX_VALUE;
        for (MyrmidColonyData.Colony c : data.all()) {
            for (BlockPos e : elements(c)) {
                if (!covers(e, pos)) continue;
                double d = e.distSqr(pos);
                if (best == null || d < bestDist || (d == bestDist && c.id().compareTo(best.id()) < 0)) { best = c; bestDist = d; }
            }
        }
        return best;
    }

    /** Colony recruiting at pos: same union-of-elements idea, smaller radius. */
    public MyrmidColonyData.Colony recruiter(MyrmidColonyData data, BlockPos pos) {
        MyrmidColonyData.Colony best = null;
        double bestDist = Double.MAX_VALUE;
        for (MyrmidColonyData.Colony c : data.all()) {
            for (BlockPos e : elements(c)) {
                if (!covers(e, pos, RECRUIT, V)) continue;
                double d = e.distSqr(pos);
                if (best == null || d < bestDist || (d == bestDist && c.id().compareTo(best.id()) < 0)) { best = c; bestDist = d; }
            }
        }
        return best;
    }

    /** Where a worker outside the territory heads home to: the nearest connected element, not always the anchor. */
    public BlockPos nearestSection(MyrmidColonyData.Colony colony, BlockPos from) {
        BlockPos best = colony.anchor();
        double bestDist = best.distSqr(from);
        for (BlockPos e : elements(colony)) {
            double d = e.distSqr(from);
            if (d < bestDist) { best = e; bestDist = d; }
        }
        return best;
    }

    public MyrmidColonyBlocks.NodeState stateOf(BlockPos pos) {
        Node n = nodes.get(pos);
        return n == null ? null : n.state();
    }
    public String colonyOf(BlockPos pos) {
        Node n = nodes.get(pos);
        return n == null ? null : n.colonyId();
    }

    // -- placing / destroying nodes ---------------------------------------------------------------------------
    /**
     * Registers a Scentnode placed at pos. A restored node (one this position already belongs to) keeps its
     * colony id and goes back to ISOLATED until recompute finds it reconnected. A fresh placement only registers
     * when pos lies inside an existing, already-connected colony territory - a Scentnode never founds a colony.
     */
    public MyrmidColonyBlocks.NodeState placeNode(ServerLevel level, BlockPos pos, MyrmidColonyData data) {
        Node existing = nodes.get(pos);
        if (existing != null) {
            if (data.byId(existing.colonyId()) == null) {
                nodes.put(pos, new Node(pos, existing.colonyId(), MyrmidColonyBlocks.NodeState.ABANDONED));
                setDirty();
                return MyrmidColonyBlocks.NodeState.ABANDONED;
            }
            nodes.put(pos, new Node(pos, existing.colonyId(), MyrmidColonyBlocks.NodeState.ISOLATED));
            recompute(data.byId(existing.colonyId()));
            return nodes.get(pos).state();
        }
        MyrmidColonyData.Colony colony = owner(data, pos);
        if (colony == null) return MyrmidColonyBlocks.NodeState.UNREGISTERED;
        nodes.put(pos, new Node(pos, colony.id(), MyrmidColonyBlocks.NodeState.ACTIVE));
        setDirty();
        recompute(colony);
        return nodes.get(pos).state();
    }

    /** Generated nodes have a known owner even when the connecting relay chunk is not yet ready. */
    public boolean registerNaturalNode(MyrmidColonyData.Colony colony,BlockPos pos){
        if(nodes.containsKey(pos))return false;
        nodes.put(pos.immutable(),new Node(pos,colony.id(),MyrmidColonyBlocks.NodeState.ISOLATED));
        setDirty();recompute(colony);return true;
    }

    /** loaded=false (an unloaded-chunk tick) is never treated as the node having been destroyed. */
    public void destroyNode(BlockPos pos, boolean loaded) {
        if (!loaded) return;
        Node n = nodes.remove(pos);
        if (n == null) return;
        setDirty();
        // colonyId is intentionally not re-looked-up here: it may already be gone from MyrmidColonyData.
    }

    /** Called when a colony's anchor is destroyed: every one of its nodes becomes ABANDONED, never claimable again. */
    public void abandon(String colonyId) {
        boolean changed = false;
        for (Map.Entry<BlockPos, Node> e : new HashMap<>(nodes).entrySet()) {
            if (e.getValue().colonyId().equals(colonyId) && e.getValue().state() != MyrmidColonyBlocks.NodeState.ABANDONED) {
                nodes.put(e.getKey(), new Node(e.getKey(), colonyId, MyrmidColonyBlocks.NodeState.ABANDONED));
                changed = true;
            }
        }
        if (changed) setDirty();
    }

    /** Recomputes connectivity for one colony: BFS from the anchor across its own nodes only (bounded by colony size,
     * never a world scan). Reached nodes become ACTIVE, unreached ones ISOLATED (keeping their colony id). */
    public void recompute(MyrmidColonyData.Colony colony) {
        List<BlockPos> owned = new ArrayList<>();
        for (Node n : nodes.values()) if (n.colonyId().equals(colony.id())) owned.add(n.pos());
        Set<BlockPos> reached = new HashSet<>();
        reached.add(colony.anchor());
        Deque<BlockPos> frontier = new ArrayDeque<>();
        frontier.add(colony.anchor());
        Set<BlockPos> pending = new HashSet<>(owned);
        while (!frontier.isEmpty()) {
            BlockPos cur = frontier.poll();
            for (BlockPos p : new ArrayList<>(pending)) {
                if (linked(cur, p)) { pending.remove(p); reached.add(p); frontier.add(p); }
            }
        }
        boolean changed = false;
        for (BlockPos p : owned) {
            MyrmidColonyBlocks.NodeState want = reached.contains(p) ? MyrmidColonyBlocks.NodeState.ACTIVE : MyrmidColonyBlocks.NodeState.ISOLATED;
            Node n = nodes.get(p);
            if (n.state() != want) { nodes.put(p, new Node(p, n.colonyId(), want)); changed = true; }
        }
        if (changed) setDirty();
    }

    /** All nodes belonging to one colony (any state), for debug visualization and "report uncovered rooms". */
    public List<BlockPos> nodesOf(String colonyId) {
        List<BlockPos> out = new ArrayList<>();
        for (Node n : nodes.values()) if (n.colonyId().equals(colonyId)) out.add(n.pos());
        return out;
    }
}
