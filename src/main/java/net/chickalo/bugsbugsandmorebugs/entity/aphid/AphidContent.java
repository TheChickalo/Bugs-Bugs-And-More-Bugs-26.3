package net.chickalo.bugsbugsandmorebugs.entity.aphid;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;

public final class AphidContent {
    private AphidContent() {}
    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, path); }
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("aphid"));
    public static final EntityType<AphidEntity> APHID = Registry.register(BuiltInRegistries.ENTITY_TYPE,
        id("aphid"), EntityType.Builder.of(AphidEntity::new, MobCategory.CREATURE)
            .sized(0.5F, 0.45F).eyeHeight(0.3F).clientTrackingRange(8).build(KEY));
    public static final ResourceKey<Item> EGG_KEY = ResourceKey.create(Registries.ITEM, id("aphid_spawn_egg"));
    public static final Item SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, id("aphid_spawn_egg"),
        new SpawnEggItem(new Item.Properties().setId(EGG_KEY).spawnEgg(APHID)));
    public static final ResourceKey<Item> HONEYDEW_KEY = ResourceKey.create(Registries.ITEM, id("honeydew"));
    public static final Item HONEYDEW = Registry.register(BuiltInRegistries.ITEM, id("honeydew"),
        new Item(new Item.Properties().setId(HONEYDEW_KEY)));
    public static void register() {
        FabricDefaultAttributeRegistry.register(APHID, AphidEntity.createAttributes());
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(out -> out.accept(SPAWN_EGG));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(out -> out.accept(HONEYDEW));
    }
}
