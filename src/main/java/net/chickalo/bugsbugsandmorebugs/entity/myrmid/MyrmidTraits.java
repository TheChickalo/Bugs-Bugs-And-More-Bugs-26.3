package net.chickalo.bugsbugsandmorebugs.entity.myrmid;

import java.util.List;
import java.util.Random;
import java.util.UUID;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim.MyrmidPersonality;
import net.chickalo.bugsbugsandmorebugs.item.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Independent, immutable individual traits, reproducible from the saved entity UUID. */
public record MyrmidTraits(int friendliness, int sociability, int diligence, int curiosity,
                           int courage, int generosity, int bargaining, int favorite, int disliked, int patience) {
    public static MyrmidTraits from(UUID id) {
        Random r = new Random(id.getMostSignificantBits() ^ Long.rotateLeft(id.getLeastSignificantBits(), 23));
        int f = roll(r), s = roll(r), d = roll(r), q = roll(r), c = roll(r), g = roll(r), b = roll(r);
        int favorite = r.nextInt(6), disliked = (favorite + 1 + r.nextInt(5)) % 6;
        return new MyrmidTraits(f, s, d, q, c, g, b, favorite, disliked, roll(r));
    }
    private static int roll(Random r) { return 10 + r.nextInt(81); }

    private static List<Item> gifts() {
        return List.of(Items.HONEY_BOTTLE, Items.HONEYCOMB, Items.BROWN_MUSHROOM,
            Items.RED_MUSHROOM, ModItems.PERSIMMON_FRUIT, ModItems.COOKED_RICE);
    }
    public boolean acceptsGiftType(ItemStack stack) { return !stack.isEmpty() && (gifts().contains(stack.getItem()) || stack.is(net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidContent.HONEYDEW)); }
    /** -1 disliked, 0 ordinary, 2 favorite; unsupported items cannot be gifts. */
    public int preference(ItemStack stack) {
        if (stack.is(net.chickalo.bugsbugsandmorebugs.entity.aphid.AphidContent.HONEYDEW)) return 0;
        int i = gifts().indexOf(stack.getItem());
        return i < 0 || i == disliked ? -1 : i == favorite ? 2 : 0;
    }
    /** Laziness is the inverse of diligence, not a second conflicting trait. */
    public int laziness() { return 100 - diligence; }
    public int breakDurationTicks() { return 20 + laziness() * 3; }
    public int breakIntervalTicks() { return 80 + diligence * 9; }
    public float personalSpace() { return 1.25F + (100 - sociability) / 100F * 1.05F; }
    public int socialCooldown() { return 180 + (100 - sociability) * 5; }
    public MyrmidPersonality animation() {
        return new MyrmidPersonality(
            0.65F + friendliness * 0.007F, 0.8F + diligence * 0.004F,
            0.55F + curiosity * 0.01F, 0.85F + diligence * 0.003F,
            0.7F + (100 - courage) * 0.006F, 0.65F + curiosity * 0.007F,
            (100 - courage) * 0.004F, (friendliness - 50) * 0.05F, personalSpace());
    }
}
