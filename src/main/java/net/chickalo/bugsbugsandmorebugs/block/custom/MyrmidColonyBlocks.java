package net.chickalo.bugsbugsandmorebugs.block.custom;

import net.minecraft.core.BlockPos;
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
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(STATE) == ScentState.ABANDONED ? Block.box(1,0,1,15,13,15) : Block.box(1,0,1,15,16,15);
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
            return Block.box(0,0,0,16,5,16);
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
            return Block.box(1,0,1,15,state.getValue(OPEN) ? 13 : 14,15);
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
            return Block.box(0,0,0,16,1,16);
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
            return Block.box(0,0,0,16,6,16);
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
            return state.getValue(FUNGI) == 1 ? Block.box(4,0,4,12,8,12) : Block.box(1,0,1,15,9,15);
        }
    }
}
