package net.chickalo.bugsbugsandmorebugs.block.custom;

import net.minecraft.core.BlockPos;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidColonyData;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms.MyrmidRoom;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms.MyrmidRoomDebug;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidNetwork;

/** Physical blocks and persistent visual states for the first colony asset delivery.
 * Colony ownership, brood, inventories and job AI are deliberately independent of the models.
 */
public final class MyrmidColonyBlocks {
    private MyrmidColonyBlocks() {}

    public enum ScentState implements StringRepresentable {
        ACTIVE("active"), INACTIVE("inactive"), ABANDONED("abandoned");
        private final String id;
        ScentState(String id) { this.id = id; }
        public String getSerializedName() { return id; }
    }
    /** Scentnode visual/registration state; mirrors network.py's UNREGISTERED/ACTIVE/ISOLATED/ABANDONED. */
    public enum NodeState implements StringRepresentable {
        UNREGISTERED("unregistered"), ACTIVE("active"), ISOLATED("isolated"), ABANDONED("abandoned");
        private final String id;
        NodeState(String id) { this.id = id; }
        public String getSerializedName() { return id; }
        public static final com.mojang.serialization.Codec<NodeState> CODEC = com.mojang.serialization.Codec.STRING.xmap(
            s -> { for (NodeState v : values()) if (v.id.equals(s)) return v; return UNREGISTERED; },
            NodeState::getSerializedName);
    }
    public enum Goods implements StringRepresentable {
        NONE("none"), SEEDS("seeds"), FUNGI("fungi"), MIXED("mixed");
        private final String id;
        Goods(String id) { this.id = id; }
        public String getSerializedName() { return id; }
    }

    public static class Scentstone extends Block {
        public static final EnumProperty<ScentState> STATE = EnumProperty.create("state", ScentState.class);
        public Scentstone(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(STATE, ScentState.INACTIVE));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(STATE); }
        /** Biomes Myrmids never settle in (data tag; Eclogite Depths by default). */
        public static final net.minecraft.tags.TagKey<net.minecraft.world.level.biome.Biome> UNINHABITABLE =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BIOME,
                net.minecraft.resources.Identifier.fromNamespaceAndPath("bugsbugsandmorebugs", "myrmid_uninhabitable"));

        public static boolean habitable(ServerLevel level, BlockPos pos) {
            return !level.getBiome(pos).is(UNINHABITABLE);
        }

        /**
         * Founds (or wakes) the colony anchored here. Also used by the creative placement commands. Returns null when
         * no colony exists here yet and the biome is uninhabitable for Myrmids: the stone stays inactive.
         */
        public MyrmidColonyData.Colony activate(ServerLevel level, BlockPos pos) {
            MyrmidColonyData data = MyrmidColonyData.get(level);
            boolean fresh = data.at(pos) == null;
            if (fresh && !habitable(level, pos)) return null;
            MyrmidColonyData.Colony colony = data.establish(level, pos);
            if (fresh) level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX()+0.5, pos.getY()+1.2, pos.getZ()+0.5, 8, 0.35, 0.25, 0.35, 0.02);
            BlockState state = level.getBlockState(pos);
            if (state.is(this) && state.getValue(STATE) != ScentState.ACTIVE)
                level.setBlock(pos, state.setValue(STATE, ScentState.ACTIVE), Block.UPDATE_ALL);
            return colony;
        }
        @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {
            super.setPlacedBy(level, pos, state, by, stack);
            if (level instanceof ServerLevel server) activate(server, pos);
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel server) {
                if (net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms.MyrmidNaturalActivation.pendingAnchor(server,pos)) {
                    player.sendOverlayMessage(Component.literal("This colony has not awakened yet."));
                    return InteractionResult.SUCCESS;
                }
                MyrmidColonyData.Colony colony = activate(server, pos);
                if (colony == null) {
                    player.sendOverlayMessage(Component.literal("Myrmids will not settle here."));
                    return InteractionResult.SUCCESS;
                }
                MyrmidColonyData data = MyrmidColonyData.get(server);
                data.rooms().tick(server, data, colony);
                if (player.isShiftKeyDown()) { // show every recognised room's centre and entrances
                    for (MyrmidRoom room : data.rooms().rooms(server, colony.id())) {
                        MyrmidRoomDebug.show(server, java.util.List.of(room.center()), ParticleTypes.HAPPY_VILLAGER, 1);
                        MyrmidRoomDebug.show(server, room.entrances(), ParticleTypes.END_ROD, 8);
                    }
                }
                player.sendOverlayMessage(Component.literal("Colony " + colony.id().substring(0, 8)
                    + " | Reputation: " + colony.reputationOf(player.getUUID()) + " | " + data.rooms().summary(server, colony.id())));
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
            super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
            if (!level.getBlockState(pos).is(this)) MyrmidColonyData.get(level).remove(level, pos);
        }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return net.minecraft.world.phys.shapes.Shapes.or(Block.box(0,0,0,16,3,16), Block.box(1,3,1,15,16,15));
        }
    }

    public static class NestBedding extends HorizontalDirectionalBlock {
        // Room recognition: report changes and allow sneak + empty-hand inspection.
        @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
            super.onPlace(state, level, pos, oldState, moved);
            if (!oldState.is(this)) MyrmidRoomDebug.changed(level, pos);
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
            super.affectNeighborsAfterRemoval(state, level, pos, moved);
            if (!level.getBlockState(pos).is(this)) MyrmidRoomDebug.changed(level, pos);
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.isShiftKeyDown()) return super.useWithoutItem(state, level, pos, player, hit);
            if (level instanceof ServerLevel server) MyrmidRoomDebug.inspect(server, pos, player);
            return InteractionResult.SUCCESS;
        }
        public NestBedding(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }
        // Model-derived: a 2 px moss pad, low side rims and a raised back rim. Lets workers and players
        // stand on the pad instead of floating on an invisible 5 px slab.
        private static final java.util.EnumMap<Direction, VoxelShape> SHAPES = new java.util.EnumMap<>(Direction.class);
        static {
            for (Direction d : Direction.Plane.HORIZONTAL) SHAPES.put(d, rotated(d,
                new double[]{0,0,0,16,2,16},
                new double[]{1,2,0,15,4,3},
                new double[]{3,4,0,13,5,2},
                new double[]{0,2,3,2,3,13},
                new double[]{14,2,3,16,3,13}));
        }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPES.get(state.getValue(FACING));
        }
    }

    /** Rotates north-authored model boxes (x1,y1,z1,x2,y2,z2 in pixels) the same way blockstate y-rotation does. */
    static VoxelShape rotated(Direction facing, double[]... boxes) {
        VoxelShape out = net.minecraft.world.phys.shapes.Shapes.empty();
        for (double[] b : boxes) {
            double x1 = b[0], z1 = b[2], x2 = b[3], z2 = b[5];
            double nx1, nz1, nx2, nz2;
            switch (facing) {
                case EAST -> { nx1 = 16 - z2; nx2 = 16 - z1; nz1 = x1; nz2 = x2; }
                case SOUTH -> { nx1 = 16 - x2; nx2 = 16 - x1; nz1 = 16 - z2; nz2 = 16 - z1; }
                case WEST -> { nx1 = z1; nx2 = z2; nz1 = 16 - x2; nz2 = 16 - x1; }
                default -> { nx1 = x1; nx2 = x2; nz1 = z1; nz2 = z2; }
            }
            out = net.minecraft.world.phys.shapes.Shapes.or(out, Block.box(nx1, b[1], nz1, nx2, b[4], nz2));
        }
        return out;
    }

    public static class BroodBedding extends Block {
        // Room recognition: report changes and allow sneak + empty-hand inspection.
        @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
            super.onPlace(state, level, pos, oldState, moved);
            if (!oldState.is(this)) MyrmidRoomDebug.changed(level, pos);
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
            super.affectNeighborsAfterRemoval(state, level, pos, moved);
            if (!level.getBlockState(pos).is(this)) MyrmidRoomDebug.changed(level, pos);
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.isShiftKeyDown()) return super.useWithoutItem(state, level, pos, player, hit);
            if (level instanceof ServerLevel server) MyrmidRoomDebug.inspect(server, pos, player);
            return InteractionResult.SUCCESS;
        }
        public BroodBedding(Properties p) { super(p); }
        // Model-derived basin: 2 px substrate, 6 px outer walls, 4 px dividers forming four brood cells.
        private static final VoxelShape SHAPE = net.minecraft.world.phys.shapes.Shapes.or(
            Block.box(0,0,0,16,2,16),
            Block.box(0,2,0,16,6,1), Block.box(0,2,15,16,6,16),
            Block.box(0,2,1,1,6,15), Block.box(15,2,1,16,6,15),
            Block.box(7,2,1,9,4,15), Block.box(1,2,7,7,4,9), Block.box(9,2,7,15,4,9));
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }
    }

    /**
     * Functional nine-slot storage (see {@link net.chickalo.bugsbugsandmorebugs.block.entity.SupplyCrateBlockEntity}).
     * Right-click opens it; sneak + empty hand keeps the room-inspection behaviour. Contents survive breaking.
     */
    public static class SupplyCrate extends HorizontalDirectionalBlock implements net.minecraft.world.level.block.EntityBlock {
        // Room recognition: report changes and allow sneak + empty-hand inspection.
        @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
            super.onPlace(state, level, pos, oldState, moved);
            if (!oldState.is(this)) MyrmidRoomDebug.changed(level, pos);
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
            super.affectNeighborsAfterRemoval(state, level, pos, moved);
            if (!level.getBlockState(pos).is(this)) {
                MyrmidRoomDebug.changed(level, pos);
                net.minecraft.world.Containers.updateNeighboursAfterDestroy(state, level, pos);
                net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidColonyStorage.get(level).unregister(pos);
            }
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (player.isShiftKeyDown()) {
                if (level instanceof ServerLevel server) MyrmidRoomDebug.inspect(server, pos, player);
                return InteractionResult.SUCCESS;
            }
            if (level instanceof ServerLevel server
                    && server.getBlockEntity(pos) instanceof net.chickalo.bugsbugsandmorebugs.block.entity.SupplyCrateBlockEntity crate) {
                // Looking is always allowed; only what leaves the crate counts (see SupplyCrateMenu).
                MyrmidColonyData.Colony colony = crate.owningColony(server);
                player.openMenu(crate);
                if (colony != null && !net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidColonyStorage.trusted(colony, player))
                    player.sendOverlayMessage(Component.translatable("message.bugsbugsandmorebugs.colony_store.notice"));
            }
            return InteractionResult.SUCCESS;
        }
        public static final BooleanProperty OPEN = BooleanProperty.create("open");
        public SupplyCrate(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, OPEN); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }
        @Override public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new net.chickalo.bugsbugsandmorebugs.block.entity.SupplyCrateBlockEntity(pos, state);
        }
        /** Re-checks who still has the crate open, closing the lid once nobody does. */
        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
            if (level.getBlockEntity(pos) instanceof net.chickalo.bugsbugsandmorebugs.block.entity.SupplyCrateBlockEntity crate)
                crate.recheckViewers(level);
        }
        @Override protected boolean hasAnalogOutputSignal(BlockState state) { return true; }
        @Override protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
            return net.minecraft.world.inventory.AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
        }
        /** A player-placed crate is personal, even inside Myrmid territory. */
        @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {
            super.setPlacedBy(level, pos, state, by, stack);
            if (level instanceof ServerLevel server
                    && server.getBlockEntity(pos) instanceof net.chickalo.bugsbugsandmorebugs.block.entity.SupplyCrateBlockEntity crate)
                crate.markPersonal();
        }
        /** Blowing up a colony store is theft by whoever lit the fuse. */
        @Override protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.world.level.Explosion explosion,
                                                java.util.function.BiConsumer<ItemStack, BlockPos> drops) {
            if (explosion.getIndirectSourceEntity() instanceof Player player) reportBreak(level, pos, player);
            super.onExplosionHit(state, level, pos, explosion, drops);
        }
        private static void reportBreak(ServerLevel level, BlockPos pos, Player player) {
            if (!(level.getBlockEntity(pos) instanceof net.chickalo.bugsbugsandmorebugs.block.entity.SupplyCrateBlockEntity crate)) return;
            MyrmidColonyData.Colony colony = crate.owningColony(level);
            if (colony == null || net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidColonyStorage.trusted(colony, player)) return;
            double value = net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidItemValues.DEFAULT * 2;
            for (int i = 0; i < crate.getContainerSize(); i++)
                value += net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidItemValues.stackValue(crate.getItem(i));
            net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidColonyStorage.reportTheft(level, colony, player, pos, value);
        }
        /** Creative players breaking a filled crate still get it back with its contents, like a Shulker Box. */
        @Override public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
            if (level instanceof ServerLevel server && !player.isCreative()) reportBreak(server, pos, player);
            if (level instanceof ServerLevel server && player.isCreative()
                    && server.getBlockEntity(pos) instanceof net.chickalo.bugsbugsandmorebugs.block.entity.SupplyCrateBlockEntity crate
                    && !crate.isEmpty()) {
                ItemStack drop = new ItemStack(this);
                drop.applyComponents(crate.collectComponents());
                net.minecraft.world.entity.item.ItemEntity entity = new net.minecraft.world.entity.item.ItemEntity(
                        server, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop);
                entity.setDefaultPickUpDelay();
                server.addFreshEntity(entity);
            }
            return super.playerWillDestroy(level, pos, state, player);
        }
        private static final VoxelShape CLOSED = Block.box(1,0,1,15,16,15);
        // Model-derived (supply_crate_open.json): feet, body to 11 px, a rim to 13 px and corner posts to 14 px.
        // The crate is open at the top between the rims, as drawn; the handle plate is too thin to matter.
        private static final VoxelShape OPEN_SHAPE = net.minecraft.world.phys.shapes.Shapes.or(
            Block.box(3,0,1,13,2,15), Block.box(1,0,3,3,2,13), Block.box(13,0,3,15,2,13),
            Block.box(2,2,2,14,11,14),
            Block.box(3,11,2,13,13,3), Block.box(3,11,13,13,13,14), Block.box(2,11,3,3,13,13), Block.box(13,11,3,14,13,13),
            Block.box(1,0,1,3,14,3), Block.box(13,0,1,15,14,3), Block.box(1,0,13,3,14,15), Block.box(13,0,13,15,14,15));
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(OPEN) ? OPEN_SHAPE : CLOSED;
        }
        // The visual lid may open, but the standing surface must not drop under a player.
        @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return CLOSED;
        }
    }

    public static class BarteringMat extends Block {
        // Room recognition: report changes and allow sneak + empty-hand inspection.
        @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
            super.onPlace(state, level, pos, oldState, moved);
            if (!oldState.is(this)) MyrmidRoomDebug.changed(level, pos);
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
            super.affectNeighborsAfterRemoval(state, level, pos, moved);
            if (!level.getBlockState(pos).is(this)) MyrmidRoomDebug.changed(level, pos);
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.isShiftKeyDown()) return super.useWithoutItem(state, level, pos, player, hit);
            if (level instanceof ServerLevel server) MyrmidRoomDebug.inspect(server, pos, player);
            return InteractionResult.SUCCESS;
        }
        public static final EnumProperty<Goods> GOODS = EnumProperty.create("goods", Goods.class);
        public BarteringMat(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(GOODS, Goods.NONE));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(GOODS); }
        // Model-derived: a 1 px mat with 2 px corner weights.
        private static final VoxelShape SHAPE = net.minecraft.world.phys.shapes.Shapes.or(Block.box(0,0,0,16,1,16),
            Block.box(0,1,0,2,2,2), Block.box(14,1,0,16,2,2), Block.box(0,1,14,2,2,16), Block.box(14,1,14,16,2,16));
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }
    }

    public static class FungalBed extends Block {
        // Room recognition: report changes and allow sneak + empty-hand inspection.
        @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
            super.onPlace(state, level, pos, oldState, moved);
            if (!oldState.is(this)) MyrmidRoomDebug.changed(level, pos);
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
            super.affectNeighborsAfterRemoval(state, level, pos, moved);
            if (!level.getBlockState(pos).is(this)) MyrmidRoomDebug.changed(level, pos);
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.isShiftKeyDown()) return super.useWithoutItem(state, level, pos, player, hit);
            if (level instanceof ServerLevel server) MyrmidRoomDebug.inspect(server, pos, player);
            return InteractionResult.SUCCESS;
        }
        public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 6);
        public FungalBed(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(STAGE, 0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(STAGE); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Block.box(0,0,0,16,16,16);
        }
    }

    public static class NestFungus extends Block {
        public static final IntegerProperty FUNGI = IntegerProperty.create("fungi", 1, 4);
        public NestFungus(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FUNGI, 1));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FUNGI); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            BlockState existing = ctx.getLevel().getBlockState(ctx.getClickedPos());
            if (existing.is(this) && existing.getValue(FUNGI) < 4) {
                return existing.setValue(FUNGI, existing.getValue(FUNGI) + 1);
            }
            return defaultBlockState();
        }
        @Override protected boolean canBeReplaced(BlockState state, BlockPlaceContext ctx) {
            return ctx.getItemInHand().is(asItem()) && state.getValue(FUNGI) < 4
                    || super.canBeReplaced(state, ctx);
        }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(FUNGI) == 1 ? Block.box(6,0,6,10,6,10) : Block.box(2,0,2,14,6,14);
        }
    }

    /** Amber-lined basin where farmers collect aphid honeydew. Counts as aphid-pasture infrastructure. */
    public static class HoneydewTrough extends Block {
        public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 3);
        private static final VoxelShape SHAPE = net.minecraft.world.phys.shapes.Shapes.or(
            Block.box(1,0,1,15,2,15),
            Block.box(1,2,1,15,7,3), Block.box(1,2,13,15,7,15),
            Block.box(1,2,3,3,7,13), Block.box(13,2,3,15,7,13));
        public HoneydewTrough(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(LEVEL, 0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(LEVEL); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }
        @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
            super.onPlace(state, level, pos, oldState, moved);
            if (!oldState.is(this)) MyrmidRoomDebug.changed(level, pos);
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
            super.affectNeighborsAfterRemoval(state, level, pos, moved);
            if (!level.getBlockState(pos).is(this)) MyrmidRoomDebug.changed(level, pos);
        }
        /** Pour honeydew in. */
        @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                        net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidContent.HONEYDEW) || state.getValue(LEVEL) >= 3)
                return super.useItemOn(stack, state, level, pos, player, hand, hit);
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(LEVEL, state.getValue(LEVEL) + 1), Block.UPDATE_ALL);
                if (!player.isCreative()) stack.shrink(1);
            }
            return InteractionResult.SUCCESS;
        }
        /** Empty hand takes one honeydew out; sneak + empty hand inspects the room. */
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (player.isShiftKeyDown()) {
                if (level instanceof ServerLevel server) MyrmidRoomDebug.inspect(server, pos, player);
                return InteractionResult.SUCCESS;
            }
            if (state.getValue(LEVEL) == 0) return super.useWithoutItem(state, level, pos, player, hit);
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(LEVEL, state.getValue(LEVEL) - 1), Block.UPDATE_ALL);
                Block.popResource(level, pos.above(), new ItemStack(net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidContent.HONEYDEW));
            }
            return InteractionResult.SUCCESS;
        }
    }

    /**
     * Scentnode: a smaller, squat satellite anchor that extends a colony's physical network instead of one fixed
     * central radius (see {@link net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidNetwork}). A Scentnode never
     * founds a colony on its own; it only registers when placed inside its colony's already-connected territory.
     */
    public static class Scentnode extends Block {
        public static final EnumProperty<NodeState> STATE = EnumProperty.create("state", NodeState.class);
        public Scentnode(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(STATE, NodeState.UNREGISTERED));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(STATE); }
        @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {
            super.setPlacedBy(level, pos, state, by, stack);
            if (level instanceof ServerLevel server) {
                MyrmidColonyData data = MyrmidColonyData.get(server);
                NodeState result = net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidNetwork.get(server).placeNode(server, pos, data);
                BlockState now = server.getBlockState(pos);
                if (now.is(this) && now.getValue(STATE) != result)
                    server.setBlock(pos, now.setValue(STATE, result), Block.UPDATE_ALL);
                if (result == NodeState.UNREGISTERED && by instanceof Player player)
                    player.sendOverlayMessage(Component.literal("Outside any colony's territory: this Scentnode is unregistered."));
            }
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel server) {
                MyrmidNetwork net = MyrmidNetwork.get(server);
                String cid = net.colonyOf(pos);
                MyrmidColonyData.Colony colony = cid == null ? null : MyrmidColonyData.get(server).byId(cid);
                String status = String.valueOf(net.stateOf(pos));
                player.sendOverlayMessage(Component.literal(colony == null
                    ? "Unregistered Scentnode."
                    : "Colony " + colony.id().substring(0, 8) + " | node " + status));
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
            super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
            if (!level.getBlockState(pos).is(this))
                net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidNetwork.get(level).destroyNode(pos, true);
        }
        // Model-derived (scentnode_*.json): a 14x14 plinth to 2 px, then a narrower 12x12 collar/column/capstone
        // up to 11 px - squarely in the spec's ~8-12 px range.
        private static final VoxelShape SHAPE = net.minecraft.world.phys.shapes.Shapes.or(
            Block.box(1, 0, 1, 15, 2, 15), Block.box(2, 2, 2, 14, 11, 14));
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }
    }
}
