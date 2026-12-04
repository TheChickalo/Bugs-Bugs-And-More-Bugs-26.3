package net.chickalo.bugsbugsandmorebugs.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The single, canonical hanging-rope behaviour for the mod. It is owned by the passive ecosystem package, which
 * registers {@code climbing_rope} and {@code luminous_climbing_rope} with this class (the luminous one only differs
 * by {@code lightLevel(s -> 7)} in its properties). The predator package ships this class because it is the merged
 * successor of its former Silk Rope block; the predator package itself registers no rope block.
 *
 * Behaviour (merged from Silk Rope + the passive rope specification):
 *  - hangs from the sturdy underside of a block, or from any rope in {@code #bugsbugsandmorebugs:climbing_ropes};
 *  - climbable through {@code #minecraft:climbable} (data), no collision, thin selection box;
 *  - using a rope item on a rope lowers that rope to the bottom of the line (max 64 below), consuming one item;
 *    mixed lines work (a luminous rope can be hung under a plain one and vice versa);
 *  - sneak-using with an empty hand pulls up the bottom segment of the line back into the inventory;
 *  - a rope whose support disappears breaks, and the break cascades down the line.
 */
public class ClimbingRopeBlock extends Block {
    public static final TagKey<Block> CLIMBING_ROPES = TagKey.create(Registries.BLOCK,
        Identifier.fromNamespaceAndPath("bugsbugsandmorebugs", "climbing_ropes"));
    private static final VoxelShape SHAPE = Block.box(6.5, 0, 6.5, 9.5, 16, 9.5);
    private static final int MAX_LINE = 64;

    public ClimbingRopeBlock(Properties properties) { super(properties); }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return Shapes.empty(); }

    private static boolean isRope(BlockState state) { return state.is(CLIMBING_ROPES) || state.getBlock() instanceof ClimbingRopeBlock; }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        return isRope(above) || above.isFaceSturdy(level, pos.above(), Direction.DOWN);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
                                     BlockPos neighbor, BlockState neighborState, RandomSource random) {
        return side == Direction.UP && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    private static BlockPos bottomOf(Level level, BlockPos pos) {
        BlockPos end = pos;
        while (isRope(level.getBlockState(end.below())) && pos.getY() - end.getY() < MAX_LINE) end = end.below();
        return end;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof net.minecraft.world.item.BlockItem bi) || !(bi.getBlock() instanceof ClimbingRopeBlock rope)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        BlockPos target = bottomOf(level, pos).below();
        BlockState there = level.getBlockState(target);
        if (pos.getY() - target.getY() > MAX_LINE || !there.canBeReplaced() || !level.getFluidState(target).isEmpty()) return InteractionResult.FAIL;
        if (!level.isClientSide()) {
            level.setBlock(target, rope.defaultBlockState(), Block.UPDATE_ALL);
            level.playSound(null, target, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1.0F, 0.9F);
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown()) return InteractionResult.PASS;
        BlockPos bottom = bottomOf(level, pos);
        if (!level.isClientSide()) {
            BlockState removed = level.getBlockState(bottom);
            level.removeBlock(bottom, false);
            if (!player.getAbilities().instabuild) {
                ItemStack back = new ItemStack(removed.getBlock().asItem());
                if (!player.getInventory().add(back)) Block.popResource(level, player.blockPosition(), back);
            }
            level.playSound(null, bottom, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 0.8F, 1.1F);
        }
        return InteractionResult.SUCCESS;
    }
}
