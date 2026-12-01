package net.chickalo.bugsbugsandmorebugs.block.custom;

import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Non-growing ceiling plant. Vines support further vines or a terminal bulb. The vine variant carries a BASE
 * flag so the segment actually gripping the ceiling gets a distinct attachment texture instead of every segment
 * in a chain (and every chain placed near another) reusing one identical strand texture.
 */
public class LanternPlantBlock extends Block {
    public static final BooleanProperty BASE = BooleanProperty.create("base");
    private final boolean vine;
    public LanternPlantBlock(boolean vine, Properties properties) {
        super(properties);
        this.vine=vine;
        if (vine) registerDefaultState(stateDefinition.any().setValue(BASE,true));
    }
    // Block builds its state definition in its constructor, before the vine field is initialized.
    // Use a distinct subclass so the property is registered without consulting instance fields.
    public static final class Vine extends LanternPlantBlock {
        public Vine(Properties properties) { super(true, properties); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(BASE);
        }
    }
    @Override protected boolean canSurvive(BlockState state,LevelReader level,BlockPos pos) {
        BlockPos above=pos.above();
        BlockState support=level.getBlockState(above);
        return support.is(ModBlocks.LANTERN_VINE)||support.isFaceSturdy(level,above,Direction.DOWN);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state=defaultBlockState();
        if (vine) {
            BlockPos at=context.getClickedPos();
            state=state.setValue(BASE,!context.getLevel().getBlockState(at.above()).is(ModBlocks.LANTERN_VINE));
        }
        return state.canSurvive(context.getLevel(),context.getClickedPos())?state:null;
    }
    @Override protected BlockState updateShape(BlockState state,LevelReader level,ScheduledTickAccess ticks,
            BlockPos pos,Direction direction,BlockPos neighborPos,BlockState neighborState,RandomSource random) {
        if(direction==Direction.UP){
            if(!state.canSurvive(level,pos))return Blocks.AIR.defaultBlockState();
            if(vine)return state.setValue(BASE,!neighborState.is(ModBlocks.LANTERN_VINE));
        }
        return super.updateShape(state,level,ticks,pos,direction,neighborPos,neighborState,random);
    }
}
