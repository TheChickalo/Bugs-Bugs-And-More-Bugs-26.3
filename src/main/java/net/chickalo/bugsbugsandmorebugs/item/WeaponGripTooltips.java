package net.chickalo.bugsbugsandmorebugs.item;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public final class WeaponGripTooltips {
    private WeaponGripTooltips() {}
    public static void register() {
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            var kind = WeaponGrip.kind(stack);
            if (kind == WeaponGrip.Kind.NONE) return;
            lines.add(Component.translatable("tooltip.bugsbugsandmorebugs.grip." + kind.animationName)
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("tooltip.bugsbugsandmorebugs.grip.switch")
                    .withStyle(ChatFormatting.DARK_GRAY));
        });
    }
}
