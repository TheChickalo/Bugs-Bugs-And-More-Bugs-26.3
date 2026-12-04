package net.chickalo.bugsbugsandmorebugs.upper;

import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.shapes.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.chickalo.bugsbugsandmorebugs.block.custom.CaveSpeleothemBlock;
import net.chickalo.bugsbugsandmorebugs.block.custom.CaveHangingBlock;

public final class UpperDecor {
    private UpperDecor() {}
    static final BooleanProperty WATER = BlockStateProperties.WATERLOGGED;
    static boolean wet(LevelReader l,BlockPos p){return l.getFluidState(p).is(Fluids.WATER);}
    static boolean support(LevelReader l,BlockPos p,Direction face){return l.getBlockState(p).isFaceSturdy(l,p,face);}
    static BlockState gone(BlockState s){return s.getValue(WATER)?Blocks.WATER.defaultBlockState():Blocks.AIR.defaultBlockState();}
    public static class Floor extends Block implements SimpleWaterloggedBlock {
        final VoxelShape shape;
        Floor(Properties p,int height){super(p);shape=Block.box(0,0,0,16,height,16);registerDefaultState(stateDefinition.any().setValue(WATER,false));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState>b){b.add(WATER);}
        @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos p){return support(l,p.below(),Direction.UP);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext c){BlockPos p=c.getClickedPos();BlockState s=defaultBlockState().setValue(WATER,wet(c.getLevel(),p));return s.canSurvive(c.getLevel(),p)?s:null;}
        @Override protected FluidState getFluidState(BlockState s){return s.getValue(WATER)?Fluids.WATER.getSource(false):super.getFluidState(s);}
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess t,BlockPos p,Direction d,BlockPos n,BlockState ns,RandomSource r){if(!s.canSurvive(l,p))return gone(s);if(s.getValue(WATER))t.scheduleTick(p,Fluids.WATER,Fluids.WATER.getTickDelay(l));return super.updateShape(s,l,t,p,d,n,ns,r);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return shape;}
    }
    public static class Crust extends Block implements SimpleWaterloggedBlock {
        public static final EnumProperty<Direction> FACING=BlockStateProperties.FACING;
        private final double thickness;
        Crust(Properties p){this(p, 0.125);}
        Crust(Properties p, double thickness){super(p);this.thickness=thickness;registerDefaultState(stateDefinition.any().setValue(FACING,Direction.UP).setValue(WATER,false));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState>b){b.add(FACING,WATER);}
        @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos p){Direction d=s.getValue(FACING);return support(l,p.relative(d.getOpposite()),d);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext c){BlockState s=defaultBlockState().setValue(FACING,c.getClickedFace()).setValue(WATER,wet(c.getLevel(),c.getClickedPos()));return s.canSurvive(c.getLevel(),c.getClickedPos())?s:null;}
        @Override protected FluidState getFluidState(BlockState s){return s.getValue(WATER)?Fluids.WATER.getSource(false):super.getFluidState(s);}
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess t,BlockPos p,Direction d,BlockPos n,BlockState ns,RandomSource r){if(!s.canSurvive(l,p))return gone(s);if(s.getValue(WATER))t.scheduleTick(p,Fluids.WATER,Fluids.WATER.getTickDelay(l));return super.updateShape(s,l,t,p,d,n,ns,r);}
        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            double far = 16 - thickness;
            return switch (state.getValue(FACING)) {
                case UP -> Block.box(0, 0, 0, 16, thickness, 16);
                case DOWN -> Block.box(0, far, 0, 16, 16, 16);
                case NORTH -> Block.box(0, 0, far, 16, 16, 16);
                case SOUTH -> Block.box(0, 0, 0, 16, 16, thickness);
                case WEST -> Block.box(far, 0, 0, 16, 16, 16);
                case EAST -> Block.box(0, 0, 0, thickness, 16, 16);
            };
        }
    }
    public static class Nodule extends Crust {
        public static final IntegerProperty NODULES=IntegerProperty.create("nodules",1,3);
        Nodule(Properties p){super(p,2);registerDefaultState(defaultBlockState().setValue(NODULES,1));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState>b){super.createBlockStateDefinition(b);b.add(NODULES);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext c){BlockState s=super.getStateForPlacement(c);return s==null?null:s.setValue(NODULES,1+Math.floorMod(c.getClickedPos().hashCode(),3));}
    }
    public static class Spire extends CaveSpeleothemBlock implements SimpleWaterloggedBlock {
        Spire(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(WATER,false));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState>b){super.createBlockStateDefinition(b);b.add(WATER);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext c){BlockState s=super.getStateForPlacement(c);return s==null?null:s.setValue(WATER,wet(c.getLevel(),c.getClickedPos()));}
        @Override protected FluidState getFluidState(BlockState s){return s.getValue(WATER)?Fluids.WATER.getSource(false):super.getFluidState(s);}
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess t,BlockPos p,Direction d,BlockPos n,BlockState ns,RandomSource r){if(s.getValue(WATER))t.scheduleTick(p,Fluids.WATER,Fluids.WATER.getTickDelay(l));BlockState result=super.updateShape(s,l,t,p,d,n,ns,r);return result.isAir()?gone(s):result;}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){double w=switch(s.getValue(SEGMENT)){case 3->4;case 2->3.5;case 1->3;default->2;};return Block.box(8-w,0,8-w,8+w,16,8+w);}
    }
    public static class Roots extends MangroveRootsBlock {
        Roots(Properties properties) {
            super(properties);
        }

        @Override
        protected boolean skipRendering(BlockState state, BlockState adjacent, Direction face) {
            return (face.getAxis() == Direction.Axis.Y && adjacent.getBlock() instanceof Roots)
                    || super.skipRendering(state, adjacent, face);
        }
    }

    /** The hanging variants remain serialized for existing chunks. */
    public static class LegacyRoots extends Roots {
        LegacyRoots(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(CaveHangingBlock.BASE, true)
                    .setValue(CaveHangingBlock.TIP, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(CaveHangingBlock.BASE, CaveHangingBlock.TIP);
        }
    }

    public static class GeodeCrystal extends Block {
        private final VoxelShape shape;

        GeodeCrystal(Properties properties, double min, double max, double height) {
            super(properties);
            // Thin stepped diagonals follow the two crossing planes. The extents
            // come from the opaque pixels after the cross model's 0.9 scale.
            VoxelShape cross = Shapes.empty();
            for (double start = min; start < max; start += 1.0) {
                double end = Math.min(start + 1.0, max);
                cross = Shapes.or(cross, Block.box(start, 0, start, end, height, end),
                        Block.box(start, 0, 16 - end, end, height, 16 - start));
            }
            shape = cross.optimize();
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return shape;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return shape;
        }
    }
    public static class Reed extends Floor {
        public static final IntegerProperty PART=IntegerProperty.create("part",0,2);
        Reed(Properties p){super(p,16);registerDefaultState(defaultBlockState().setValue(PART,0));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState>b){super.createBlockStateDefinition(b);b.add(PART);}
        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            int part = state.getValue(PART);
            if (part == 0) return super.canSurvive(state, level, pos);
            BlockState below = level.getBlockState(pos.below());
            return below.is(this) && below.getValue(PART) == part - 1;
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            BlockPos top = context.getClickedPos().above();
            Level level = context.getLevel();
            if (level.isOutsideBuildHeight(top) || !canPlaceTop(level, top)) return null;
            return super.getStateForPlacement(context);
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
            BlockPos top = pos.above();
            if (canPlaceTop(level, top)) {
                level.setBlock(top, state.setValue(PART, 1).setValue(WATER, wet(level, top)), Block.UPDATE_ALL);
            }
        }

        @Override
        public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
            int part = state.getValue(PART);
            if (!level.isClientSide() && part > 0) {
                BlockPos root = pos.below(part);
                BlockState base = level.getBlockState(root);
                if (base.is(this) && base.getValue(PART) == 0) {
                    if (!player.isCreative()) {
                        Block.dropResources(base, level, root, null, player, player.getMainHandItem());
                    }
                    level.setBlock(root, gone(base), Block.UPDATE_ALL);
                }
            }
            return super.playerWillDestroy(level, pos, state, player);
        }

        private boolean canPlaceTop(LevelReader level, BlockPos top) {
            return level.isEmptyBlock(top)
                    || (level.getBlockState(top).is(Blocks.WATER) && wet(level, top));
        }
    }
    public static class Lotus extends Block {
        public enum Stage implements net.minecraft.util.StringRepresentable { PAD,CLOSED,OPEN; public String getSerializedName(){return name().toLowerCase(java.util.Locale.ROOT);} }
        public static final EnumProperty<Stage> STAGE=EnumProperty.create("stage",Stage.class);
        Lotus(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(STAGE,Stage.PAD));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState>b){b.add(STAGE);}
        @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos p){return l.getFluidState(p.below()).is(Fluids.WATER)&&l.getFluidState(p.below()).isSource()&&l.getFluidState(p).isEmpty();}
        @Override public BlockState getStateForPlacement(BlockPlaceContext c){BlockState s=defaultBlockState();return s.canSurvive(c.getLevel(),c.getClickedPos())?s:null;}
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess t,BlockPos p,Direction d,BlockPos n,BlockState ns,RandomSource r){return s.canSurvive(l,p)?s:Blocks.AIR.defaultBlockState();}
        @Override protected void randomTick(BlockState s,ServerLevel l,BlockPos p,RandomSource r){if(s.getValue(STAGE)!=Stage.OPEN&&r.nextInt(4)==0)l.setBlock(p,s.cycle(STAGE),3);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return Block.box(1,0,1,15,2,15);}
    }
    public static class Vent extends Block {
        public static final BooleanProperty ACTIVE=BooleanProperty.create("active");
        Vent(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(ACTIVE,true));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState>b){b.add(ACTIVE);}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player player,BlockHitResult hit){if(!l.isClientSide())l.setBlock(p,s.cycle(ACTIVE),3);return InteractionResult.SUCCESS;}
    }
}
