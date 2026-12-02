package net.chickalo.bugsbugsandmorebugs.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Redstone-style interaction glow, with Corundum's original experience and loot. */
public class CorundumOreBlock extends DropExperienceBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public CorundumOreBlock(Properties properties) {
        super(UniformInt.of(3, 7), properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    private void activate(BlockState state, Level level, BlockPos pos) {
        if (level instanceof ServerLevel server) {
            if (!state.getValue(LIT)) server.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
            for (Direction face : Direction.values()) {
                BlockPos adjacent = pos.relative(face);
                if (server.getBlockState(adjacent).isFaceSturdy(server, adjacent, face.getOpposite())) continue;
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        pos.getX() + 0.5 + face.getStepX() * 0.52,
                        pos.getY() + 0.5 + face.getStepY() * 0.52,
                        pos.getZ() + 0.5 + face.getStepZ() * 0.52, 1, 0, 0, 0, 0);
            }
        }
    }

    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        activate(state, level, pos);
        super.attack(state, level, pos, player);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!entity.isSteppingCarefully()) activate(state, level, pos);
        super.stepOn(level, pos, state, entity);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        activate(state, level, pos);
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        activate(state, level, pos);
        return InteractionResult.PASS;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) { return state.getValue(LIT); }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT)) level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_ALL);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        for (Direction face : Direction.values()) {
            if (level.getBlockState(pos.relative(face)).isFaceSturdy(level, pos.relative(face), face.getOpposite())) continue;
            double x = face.getStepX() == 0 ? random.nextDouble() : 0.5 + face.getStepX() * 0.52;
            double y = face.getStepY() == 0 ? random.nextDouble() : 0.5 + face.getStepY() * 0.52;
            double z = face.getStepZ() == 0 ? random.nextDouble() : 0.5 + face.getStepZ() * 0.52;
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX()+x, pos.getY()+y, pos.getZ()+z, 0, 0, 0);
        }
    }
}
