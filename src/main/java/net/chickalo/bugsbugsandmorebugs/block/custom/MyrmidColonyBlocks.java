package net.chickalo.bugsbugsandmorebugs.block.custom;

import net.minecraft.core.BlockPos;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidColonyData;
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
        private MyrmidColonyData.Colony activate(ServerLevel level, BlockPos pos) {
            MyrmidColonyData data = MyrmidColonyData.get(level);
            boolean fresh = data.at(pos) == null;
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
                MyrmidColonyData.Colony colony = activate(server, pos);
                MyrmidColonyData data = MyrmidColonyData.get(server);
                data.rooms().tick(server, data, colony);
                player.sendOverlayMessage(Component.literal("Colony " + colony.id().substring(0, 8)
                    + " | Reputation: " + colony.reputationOf(player.getUUID()) + " | " + data.rooms().summary(colony.id())));
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
            super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
            if (!level.getBlockState(pos).is(this)) MyrmidColonyData.get(level).remove(pos);
        }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return net.minecraft.world.phys.shapes.Shapes.or(Block.box(0,0,0,16,3,16), Block.box(1,3,1,15,16,15));
        }
    }

    public static class NestBedding extends HorizontalDirectionalBlock {
        public NestBedding(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Block.box(0,0,0,16,5,16);
        }
    }

    public static class BroodBedding extends Block {
        public BroodBedding(Properties p) { super(p); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Block.box(0,0,0,16,6,16);
        }
    }

    public static class SupplyCrate extends HorizontalDirectionalBlock {
        public static final BooleanProperty OPEN = BooleanProperty.create("open");
        public SupplyCrate(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, OPEN); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Block.box(1,0,1,15,state.getValue(OPEN) ? 14 : 16,15);
        }
    }

    public static class BarteringMat extends Block {
        public static final EnumProperty<Goods> GOODS = EnumProperty.create("goods", Goods.class);
        public BarteringMat(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(GOODS, Goods.NONE));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(GOODS); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Block.box(0,0,0,16,2,16);
        }
    }

    public static class FungalBed extends Block {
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
}
