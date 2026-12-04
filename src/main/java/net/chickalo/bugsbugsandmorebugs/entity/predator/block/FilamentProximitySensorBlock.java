package net.chickalo.bugsbugsandmorebugs.entity.predator.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Filament Proximity Sensor - PRESENCE + HEADCOUNT IN A FIXED ZONE.
 * A silk-membrane diaphragm strung with filaments that reacts to body heat and breathing, not footsteps:
 * it detects STILL and SNEAKING creatures (unlike the seismograph and the vane), but only inside a short box in front
 * of its face. Depth 1-4 blocks (use with an empty hand to cycle; shown by the RANGE state). Output is a count:
 * 4 per creature present (1 -> 4, 2 -> 8, 3 -> 12, 4+ -> 15), held while they stay and dropping the moment they leave.
 */
public class FilamentProximitySensorBlock extends AbstractFilamentDetectorBlock {
    public static final IntegerProperty RANGE = IntegerProperty.create("range", 1, 4);

    public FilamentProximitySensorBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(RANGE, 2));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(RANGE);
    }

    @Override protected int interval() { return 5; }
    @Override protected int next(int current, int sensed) { return sensed; } // presence: no decay tail

    /** The zone: 3 wide, 3 tall, RANGE deep, directly in front of the face. */
    public static AABB zone(BlockState state, BlockPos pos) {
        Direction f = state.getValue(FACING);
        int depth = state.getValue(RANGE);
        BlockPos near = pos.relative(f);
        BlockPos far = pos.relative(f, depth);
        Direction side = f.getClockWise();
        return AABB.encapsulatingFullBlocks(near.relative(side).below(), far.relative(side.getOpposite()).above());
    }

    @Override
    protected int sense(BlockState state, ServerLevel level, BlockPos pos) {
        int count = level.getEntitiesOfClass(LivingEntity.class, zone(state, pos), AbstractFilamentDetectorBlock::present).size();
        return Math.min(15, count * 4);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            level.setBlock(pos, state.cycle(RANGE), Block.UPDATE_CLIENTS);
            level.playSound(null, pos, SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.BLOCKS, 0.4F, 0.8F + 0.15F * state.cycle(RANGE).getValue(RANGE));
        }
        return InteractionResult.SUCCESS;
    }
}
