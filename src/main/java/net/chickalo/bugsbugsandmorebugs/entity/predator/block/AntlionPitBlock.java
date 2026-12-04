package net.chickalo.bugsbugsandmorebugs.entity.predator.block;

import net.chickalo.bugsbugsandmorebugs.entity.predator.AbstractPredator;
import net.chickalo.bugsbugsandmorebugs.entity.predator.AntlionLarvaEntity;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorBlocks;
import net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Conical sediment pit, 3x3: a deep CENTER (4 px) ringed by EDGE blocks (10 px). Loose sediment on
 * the edge gently slides walkers toward the centre (sneaking or jumping escapes it easily). An occupied
 * centre hides an antlion larva; tells are trickling sand, mandible tips at the bottom and flicked sand.
 * Myrmids path around pits (registered as DANGER_OTHER in PredatorContent).
 */
public class AntlionPitBlock extends BaseEntityBlock implements PredatorLairBlockEntity.LairBlock {
    public enum Part implements StringRepresentable {
        CENTER("center"), EDGE("edge");
        private final String name;
        Part(String name) { this.name = name; }
        @Override public String getSerializedName() { return name; }
    }

    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    public static final BooleanProperty OCCUPIED = BooleanProperty.create("occupied");
    private static final VoxelShape CENTER_SHAPE = Block.box(0, 0, 0, 16, 4, 16);
    private static final VoxelShape EDGE_SHAPE = Block.box(0, 0, 0, 16, 10, 16);
    private static final double SLIDE = 0.025;

    public AntlionPitBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PART, Part.EDGE).setValue(OCCUPIED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(PART, OCCUPIED); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(PART) == Part.CENTER ? CENTER_SHAPE : EDGE_SHAPE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == Part.CENTER ? new PredatorLairBlockEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || state.getValue(PART) != Part.CENTER ? null
            : createTickerHelper(type, PredatorBlocks.LAIR_BLOCK_ENTITY, PredatorLairBlockEntity::serverTick);
    }

    public static @Nullable BlockPos findCenter(BlockGetter level, BlockPos pos) {
        BlockState self = level.getBlockState(pos);
        if (self.getBlock() instanceof AntlionPitBlock && self.getValue(PART) == Part.CENTER) return pos;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            BlockPos p = pos.offset(dx, 0, dz);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof AntlionPitBlock && s.getValue(PART) == Part.CENTER) return p;
        }
        return null;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
        if (entity instanceof AntlionLarvaEntity || entity.isSpectator()) return;
        if (state.getValue(PART) == Part.EDGE) {
            if (!(entity instanceof LivingEntity || entity instanceof ItemEntity)) return;
            if (entity instanceof Player p && (p.isShiftKeyDown() || p.getAbilities().flying)) return;
            if (!entity.onGround()) return;
            BlockPos center = findCenter(level, pos);
            if (center == null) return;
            Vec3 pull = Vec3.atBottomCenterOf(center).subtract(entity.position()).multiply(1, 0, 1);
            if (pull.lengthSqr() < 0.04) return;
            entity.setDeltaMovement(entity.getDeltaMovement().add(pull.normalize().scale(SLIDE)));
        } else if (level instanceof ServerLevel server && entity instanceof LivingEntity living && state.getValue(OCCUPIED)) {
            for (AntlionLarvaEntity larva : server.getEntitiesOfClass(AntlionLarvaEntity.class, new AABB(pos).inflate(1.5))) {
                larva.onPreyInPit(living);
            }
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(PART) != Part.EDGE || random.nextInt(10) != 0) return;
        BlockPos center = findCenter(level, pos);
        if (center == null || !level.getBlockState(center).getValue(OCCUPIED)) return;
        // trickling sediment toward the occupied centre
        Vec3 from = Vec3.atBottomCenterOf(pos).add(0, 0.65, 0);
        Vec3 dir = Vec3.atBottomCenterOf(center).subtract(Vec3.atBottomCenterOf(pos)).scale(0.06);
        level.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, state), from.x + (random.nextDouble() - 0.5) * 0.5, from.y,
            from.z + (random.nextDouble() - 0.5) * 0.5, dir.x, 0, dir.z);
    }

    @Override public boolean isOccupied(BlockState state) { return state.getValue(PART) == Part.CENTER && state.getValue(OCCUPIED); }
    @Override public EntityType<? extends AbstractPredator> occupantType() { return PredatorContent.ANTLION_LARVA; }

    @Override
    public void onOccupantArrived(ServerLevel level, BlockPos pos, AbstractPredator predator) {
        if (predator instanceof AntlionLarvaEntity larva) larva.settleInPit(level, pos);
    }

    @Override
    public void release(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.getBlock() instanceof AntlionPitBlock && s.getValue(OCCUPIED)) level.setBlock(pos, s.setValue(OCCUPIED, false), 3);
        if (level.getBlockEntity(pos) instanceof PredatorLairBlockEntity lair) lair.setOccupant(null);
    }

    @Override
    public void occupy(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.getBlock() instanceof AntlionPitBlock && s.getValue(PART) == Part.CENTER && !s.getValue(OCCUPIED)) level.setBlock(pos, s.setValue(OCCUPIED, true), 3);
    }

    /** Digs a 3x3 pit centred on {@code center} (the floor block). Only replaces sediment with air above. */
    public static boolean dig(ServerLevel level, BlockPos center, boolean occupied) {
        int sediment = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            BlockPos p = center.offset(dx, 0, dz);
            if (level.getBlockState(p).is(net.chickalo.bugsbugsandmorebugs.entity.predator.PredatorTags.ANTLION_SEDIMENT)
                && level.getBlockState(p.above()).isAir()) sediment++;
        }
        if (sediment < 9 || !net.chickalo.bugsbugsandmorebugs.entity.predator.lair.PredatorLairs.aboveHorizon(center)) return false;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            BlockPos p = center.offset(dx, 0, dz);
            boolean c = dx == 0 && dz == 0;
            level.setBlock(p, PredatorBlocks.ANTLION_PIT.defaultBlockState().setValue(PART, c ? Part.CENTER : Part.EDGE)
                .setValue(OCCUPIED, c && occupied), 3);
        }
        return true;
    }
}
