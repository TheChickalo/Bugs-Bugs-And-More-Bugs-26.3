package net.chickalo.bugsbugsandmorebugs.block.entity;

import java.util.Set;
import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {
    private ModBlockEntities() {}

    public static final BlockEntityType<SupplyCrateBlockEntity> SUPPLY_CRATE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(BugsBugsAndMoreBugs.MOD_ID, "supply_crate"),
            new BlockEntityType<>(SupplyCrateBlockEntity::new, Set.of(ModBlocks.SUPPLY_CRATE)));

    /** Forces class loading after blocks are registered. */
    public static void register() {
        BugsBugsAndMoreBugs.LOGGER.info("Registering block entities for " + BugsBugsAndMoreBugs.MOD_ID);
    }
}
