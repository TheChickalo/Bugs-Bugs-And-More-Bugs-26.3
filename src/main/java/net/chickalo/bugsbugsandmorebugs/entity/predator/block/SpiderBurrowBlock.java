package net.chickalo.bugsbugsandmorebugs.entity.predator.block;

import net.chickalo.bugsbugsandmorebugs.entity.predator.AbstractPredator;
import net.chickalo.bugsbugsandmorebugs.entity.predator.BurrowSpiderEntity;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorBlocks;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorContent;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorItems;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Silk-lined burrow. OCCUPIED burrows have a closed lid with a dark gap; abandoned burrows are open,
 * dusty and keep accumulating silk on random ticks (renewable Reinforced Silk). SILK 0-3 is the lining.
 * Shears (or Pedipalp Shears) harvest the lining; doing that on an occupied burrow wakes the owner.
 */
public class SpiderBurrowBlock extends BaseEntityBlock implements PredatorLairBlockEntity.LairBlock {
    public static final BooleanProperty OCCUPIED = BooleanProperty.create("occupied");
    public static final IntegerProperty SILK = IntegerProperty.create("silk", 0, 3);

    public SpiderBurrowBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(OCCUPIED, false).setValue(SILK, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(OCCUPIED, SILK); }

    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PredatorLairBlockEntity(pos, state); }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, PredatorBlocks.LAIR_BLOCK_ENTITY, PredatorLairBlockEntity::serverTick);
    }

    @Override protected boolean isRandomlyTicking(BlockState state) { return state.getValue(SILK) < 3; }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // Occupied: the owner relines it (1/10). Abandoned: drifting silk from cave spiderlings (1/16).
        int chance = state.getValue(OCCUPIED) ? 10 : 16;
        if (random.nextInt(chance) == 0) level.setBlock(pos, state.setValue(SILK, state.getValue(SILK) + 1), 3);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(PredatorTags.SILK_HARVESTING_TOOLS)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        int silk = state.getValue(SILK);
        if (silk == 0) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            int count = silk >= 3 ? 2 : 1;
            popResource(server, pos.above(), new ItemStack(PredatorItems.REINFORCED_SILK, count));
            if (stack.is(PredatorItems.PEDIPALP_SHEARS) && server.getRandom().nextBoolean()) {
                popResource(server, pos.above(), new ItemStack(PredatorItems.SILK_MEMBRANE));
            }
            server.setBlock(pos, state.setValue(SILK, 0), 3);
            server.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 1.0F, 1.2F);
            stack.hurtAndBreak(1, player, hand);
            if (state.getValue(OCCUPIED)) {
                server.getEntitiesOfClass(BurrowSpiderEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(2))
                    .forEach(spider -> spider.onBurrowDisturbed(player));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(OCCUPIED) && random.nextInt(24) == 0) {
            level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.6, pos.getY() + 1.02,
                pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.6, 0, 0.01, 0);
        }
    }

    // ------------------------------------------------------------------ lair contract
    @Override public boolean isOccupied(BlockState state) { return state.getValue(OCCUPIED); }
    @Override public EntityType<? extends AbstractPredator> occupantType() { return PredatorContent.BURROW_SPIDER; }

    @Override
    public void onOccupantArrived(ServerLevel level, BlockPos pos, AbstractPredator predator) {
        if (predator instanceof BurrowSpiderEntity spider) spider.claimBurrow(level, pos);
    }

    @Override public void release(ServerLevel level, BlockPos pos) { abandon(level, pos); }

    @Override
    public void occupy(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.getBlock() instanceof SpiderBurrowBlock && !s.getValue(OCCUPIED)) level.setBlock(pos, s.setValue(OCCUPIED, true), 3);
    }

    public static void abandon(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof SpiderBurrowBlock && state.getValue(OCCUPIED)) level.setBlock(pos, state.setValue(OCCUPIED, false), 3);
        if (level.getBlockEntity(pos) instanceof PredatorLairBlockEntity lair) lair.setOccupant(null);
    }
}
