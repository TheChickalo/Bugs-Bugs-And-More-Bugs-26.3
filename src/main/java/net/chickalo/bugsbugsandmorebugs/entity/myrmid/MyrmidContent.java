package net.chickalo.bugsbugsandmorebugs.entity.myrmid;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.MyrmidBroodEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.*;

public final class MyrmidContent {
    private MyrmidContent() {}
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, path);
    }
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("myrmid_worker"));
    public static final EntityType<MyrmidWorkerEntity> WORKER = Registry.register(BuiltInRegistries.ENTITY_TYPE,
        id("myrmid_worker"), EntityType.Builder.of(MyrmidWorkerEntity::new, MobCategory.CREATURE)
            .sized(0.75F, 1.55F).eyeHeight(1.35F).build(KEY));
    public static final ResourceKey<EntityType<?>> BROOD_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("myrmid_brood"));
    public static final EntityType<MyrmidBroodEntity> BROOD = Registry.register(BuiltInRegistries.ENTITY_TYPE,
        id("myrmid_brood"), EntityType.Builder.of(MyrmidBroodEntity::new, MobCategory.MISC)
            .sized(0.38F, 0.28F).eyeHeight(0.14F).build(BROOD_KEY));
    public static final ResourceKey<Item> EGG_KEY = ResourceKey.create(Registries.ITEM, id("myrmid_worker_spawn_egg"));
    public static final Item SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, id("myrmid_worker_spawn_egg"),
        new SpawnEggItem(new Item.Properties().setId(EGG_KEY).spawnEgg(WORKER)));
    public static void register() {
        FabricDefaultAttributeRegistry.register(WORKER, MyrmidWorkerEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(BROOD, MyrmidBroodEntity.createAttributes());
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(out -> out.accept(SPAWN_EGG));
        // Natural spawns are intentionally deferred to colony generation.
    }
}
