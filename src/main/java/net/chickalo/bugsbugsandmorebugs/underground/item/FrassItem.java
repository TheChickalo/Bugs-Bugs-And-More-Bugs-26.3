package net.chickalo.bugsbugsandmorebugs.underground.item;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Frass as a direct fertilizer: half as strong as Bone Meal (50% chance per use to apply one bone-meal growth
 * step). Composting is handled by the item's compostable component; crafting into Bone Meal is a recipe.
 */
public class FrassItem extends Item {
    public FrassItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BonemealableBlock plant) || !plant.isValidBonemealTarget(level, pos, state, BonemealSource.INTERACTION)) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            if (server.getRandom().nextBoolean() && plant.isBonemealSuccess(server, server.getRandom(), pos, state, BonemealSource.INTERACTION)) {
                plant.performBonemeal(server, server.getRandom(), pos, state, BonemealSource.INTERACTION);
            }
            server.levelEvent(1505, pos, 15);
            context.getItemInHand().consume(1, context.getPlayer());
        }
        return InteractionResult.SUCCESS;
    }
}
