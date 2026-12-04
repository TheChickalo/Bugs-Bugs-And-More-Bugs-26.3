package net.chickalo.bugsbugsandmorebugs.block.entity;

import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.Set;

/** Block entity types for the Elsewhere portal (kept separate from ModBlockEntities). */
public final class ElsewherePortalBlockEntities {
    public static final BlockEntityType<ElsewherePortalBlockEntity> ELSEWHERE_PORTAL = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, "elsewhere_portal"),
            new BlockEntityType<>(ElsewherePortalBlockEntity::new, Set.of(ModBlocks.ELSEWHERE_PORTAL)));

    private ElsewherePortalBlockEntities() {}

    /** Forces class initialisation from the mod initializer. */
    public static void register() {}
}
