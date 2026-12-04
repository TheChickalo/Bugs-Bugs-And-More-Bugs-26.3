package net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.MyrmidContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.core.Holder;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/** A single shared structure set selects a layout, not sixteen competing structure sets. */
public final class MyrmidSettlementStructure extends Structure {
    public static final MapCodec<MyrmidSettlementStructure> CODEC = simpleCodec(MyrmidSettlementStructure::new);
    public static final StructureType<MyrmidSettlementStructure> TYPE = Registry.register(
        BuiltInRegistries.STRUCTURE_TYPE, MyrmidContent.id("myrmid_settlement"), () -> CODEC);
    public static final StructurePieceType PIECE = Registry.register(
        BuiltInRegistries.STRUCTURE_PIECE, MyrmidContent.id("myrmid_settlement"), MyrmidSettlementPiece::new);

    public MyrmidSettlementStructure(StructureSettings settings) { super(settings); }
    public static void register() { } // class initialization registers codecs before data loading
    @Override public StructureType<?> type() { return TYPE; }

    private static Holder<Biome> biome(GenerationContext c, int x, int y, int z) {
        return c.biomeResolver().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z));
    }

    private static NoiseColumn column(GenerationContext c, int x, int z) {
        return c.chunkGenerator().getBaseColumn(x, z, c.heightAccessor(), c.randomState());
    }

    private static String biomeId(GenerationContext c,int x,int y,int z) {
        return biome(c,x,y,z).unwrapKey().map(k->k.identifier().toString()).orElse("");
    }

    /** Use a named cave habitat first; the surface region is the fallback, not the default culture. */
    private static int preferredCulture(String surface,String underground) {
        var cave = MyrmidArchitecture.paletteForBiome(underground);
        if (cave.isPresent()) return cave.getAsInt();
        switch (underground) {
            case "bugsbugsandmorebugs:schist_caverns" -> { return 3; }
            case "bugsbugsandmorebugs:ember_hollows" -> { return 1; }
            case "bugsbugsandmorebugs:drowned_roots" -> { return 0; }
        }
        return MyrmidArchitecture.paletteForBiome(surface).orElse(0);
    }

    /** Conservative main-land surface; do not select isolated sky islands or underwater sites. */
    private static int ground(GenerationContext c, NoiseColumn column) {
        int top = Math.min(180, c.heightAccessor().getMaxY() - 4);
        // A solid column at the height cap is a mountain, not a surface opening below it.
        if (!column.getBlock(top).isAir()) return Integer.MIN_VALUE;
        for (int y = top; y >= 64; --y) {
            var floor = column.getBlock(y);
            if (floor.isAir() || !floor.getFluidState().isEmpty()) continue;
            if (!column.getBlock(y+1).isAir() || !column.getBlock(y+2).isAir()) continue;
            int solid = 0;
            for (int d=0; d<10; d++) {
                var s=column.getBlock(y-d);
                if (!s.isAir() && s.getFluidState().isEmpty()) solid++;
            }
            if (solid >= 8) return y+1;
        }
        return Integer.MIN_VALUE;
    }

    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int cx = c.chunkPos().getMinBlockX()+8, cz = c.chunkPos().getMinBlockZ()+8;
        // Cheap biome gate before any terrain probes, and only native Elsewhere land biomes are in the tag.
        if (!c.couldValidBiomeExistInTerrainColumn(cx, cz)) return Optional.empty();
        int centreY = ground(c, column(c,cx,cz));
        if (centreY == Integer.MIN_VALUE || !c.validBiome().test(biome(c,cx,centreY,cz))) return Optional.empty();
        String surface = biomeId(c,cx,centreY,cz);
        String geology = biomeId(c,cx,centreY-32,cz);
        int preferred = preferredCulture(surface,geology);
        int roll=c.random().nextInt(20);
        // 85% preferred; each of the three other cultures gets 5%.
        String culture = MyrmidNaturalLayout.cultureForRoll(MyrmidArchitecture.forPalette(preferred),
                roll<17?0:7+(roll-17));
        String size = MyrmidNaturalLayout.sizeForRoll(c.random().nextInt(1000));
        var layout = MyrmidNaturalLayouts.get(culture,size);
        var b = layout.bounds();
        // Origin of the structure start is its centre, not the entrance (vanilla reference radius is eight chunks).
        int ex = cx-Math.floorDiv(b.minX()+b.maxX(),2);
        int ez = cz-Math.floorDiv(Math.min(-3,b.minZ())+b.maxZ(),2);
        int ey = ground(c,column(c,ex,ez-3));
        if (ey == Integer.MIN_VALUE || !layout.fitsHeight(ey,c.heightAccessor().getMinY(),c.heightAccessor().getMaxY()+1)
                || !c.validBiome().test(biome(c,ex,ey,ez))) return Optional.empty();
        // Small fixed number of generator-side probes. No world/chunk reads.
        for (int dx : new int[]{-1,1}) {
            int y = ground(c,column(c,ex+dx,ez-4));
            if (y == Integer.MIN_VALUE || Math.abs(y-ey)>1) return Optional.empty();
        }
        int inside = ground(c,column(c,ex,ez+2));
        if (inside == Integer.MIN_VALUE || Math.abs(inside-ey)>3) return Optional.empty();
        // Check the real founding biome, not only the representative sample at the structure start.
        var anchor = layout.markers().stream()
            .filter(m->m.kind()==MyrmidNaturalLayout.MarkerKind.SCENTSTONE).findFirst().orElseThrow();
        var founding = biome(c,ex+anchor.x(),ey+anchor.y(),ez+anchor.z());
        if (founding.is(net.chickalo.bugsbugsandmorebugs.block.custom.MyrmidColonyBlocks.Scentstone.UNINHABITABLE))
            return Optional.empty();
        int localPreferred = preferredCulture(biomeId(c,ex,ey,ez),
                founding.unwrapKey().map(k->k.identifier().toString()).orElse(""));
        // Permit occasional cultural enclaves, but strongly reject a mismatched actual founding site.
        if (!culture.equals(MyrmidArchitecture.forPalette(localPreferred)) && c.random().nextInt(5)!=0)
            return Optional.empty();
        // Sample the anchor and peripheral room markers for land coverage and underground material.
        var markers = layout.markers();
        java.util.List<MyrmidNaturalLayout.Marker> probes = new java.util.ArrayList<>();
        markers.stream().filter(m->m.kind()==MyrmidNaturalLayout.MarkerKind.SCENTSTONE).findFirst().ifPresent(probes::add);
        for (int dx : new int[]{-1,1}) for (int dz : new int[]{-1,1}) {
            markers.stream().max(java.util.Comparator.comparingInt(m->dx*m.x()+dz*m.z())).ifPresent(probes::add);
        }
        for (var m : new java.util.LinkedHashSet<>(probes)) {
            int x=ex+m.x(), z=ez+m.z(), y=ey+m.y();
            var col=column(c,x,z);
            int surfaceY=ground(c,col);
            if (surfaceY == Integer.MIN_VALUE || surfaceY < y+5 || !c.validBiome().test(biome(c,x,surfaceY,z)))
                return Optional.empty();
            int solid=0;
            for (int d=-2;d<=5;d++) {
                var state=col.getBlock(y+d);
                if (!state.getFluidState().isEmpty()) return Optional.empty();
                if (!state.isAir()) solid++;
            }
            if(solid<5) return Optional.empty();
        }
        BlockPos entrance = new BlockPos(ex,ey,ez);
        var piece = new MyrmidSettlementPiece(culture,size,entrance);
        var box=piece.getBoundingBox();
        if (Math.abs(Math.floorDiv(box.minX(),16)-c.chunkPos().x())>8
                || Math.abs(Math.floorDiv(box.maxX(),16)-c.chunkPos().x())>8
                || Math.abs(Math.floorDiv(box.minZ(),16)-c.chunkPos().z())>8
                || Math.abs(Math.floorDiv(box.maxZ(),16)-c.chunkPos().z())>8) return Optional.empty();
        return Optional.of(new GenerationStub(entrance, builder -> builder.addPiece(piece)));
    }
}
