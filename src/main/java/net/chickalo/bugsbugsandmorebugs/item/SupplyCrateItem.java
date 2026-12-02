package net.chickalo.bugsbugsandmorebugs.item;

import java.util.Optional;
import net.chickalo.bugsbugsandmorebugs.inventory.SupplyCrateMenu;
import net.chickalo.bugsbugsandmorebugs.inventory.SupplyCrateStorage;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Supply Crates place normally, but sneak-use opens the held crate in place (no placement, no overhead clearance).
 * Unlike Shulker Boxes they cannot be nested inside other portable containers.
 */
public class SupplyCrateItem extends BlockItem {
    public SupplyCrateItem(Block block, Properties properties) { super(block, properties); }

    @Override public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null && player.isSecondaryUseActive())
            return openHeld(context.getLevel(), player, context.getHand());
        return super.useOn(context);
    }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive()) return openHeld(level, player, hand);
        return super.use(level, player, hand);
    }

    /** Always consumes the click when sneaking, so opening a held crate can never also place it. */
    private InteractionResult openHeld(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        if (stack.getCount() != 1) {
            player.sendOverlayMessage(Component.translatable("message.bugsbugsandmorebugs.supply_crate.separate"));
            return InteractionResult.FAIL;
        }
        int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
        Component title = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME) != null
                ? stack.getHoverName() : Component.translatable("container.bugsbugsandmorebugs.supply_crate");
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> SupplyCrateMenu.forHeld(id, inventory, slot, stack), title));
        server.playSound(null, player.blockPosition(), SoundEvents.BARREL_OPEN, SoundSource.PLAYERS, 0.5F,
                server.getRandom().nextFloat() * 0.1F + 0.95F);
        return InteractionResult.SUCCESS;
    }

    /** Never inside Shulker Boxes or bundles, filled or not. */
    @Override public boolean canFitInsideContainerItems() { return false; }

    @Override public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        if (!SupplyCrateStorage.hasContents(stack)) return Optional.empty();
        return Optional.of(new SupplyCrateTooltip(SupplyCrateStorage.read(stack)));
    }
}
