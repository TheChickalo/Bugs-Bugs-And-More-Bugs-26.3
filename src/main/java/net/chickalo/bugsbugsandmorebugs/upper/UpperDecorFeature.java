package net.chickalo.bugsbugsandmorebugs.upper;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.chickalo.bugsbugsandmorebugs.block.ModBlocks;
import net.chickalo.bugsbugsandmorebugs.block.custom.CaveHangingBlock;
import net.chickalo.bugsbugsandmorebugs.block.custom.CaveSpeleothemBlock;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.Fluids;

/** Decoration-only: never excavates, never crosses the generating chunk or the Sundering Horizon. */
public record UpperDecorFeature(String kind) implements Feature {
    public static final MapCodec<UpperDecorFeature> CODEC=RecordCodecBuilder.mapCodec(i->i.group(Codec.STRING.fieldOf("kind").forGetter(UpperDecorFeature::kind)).apply(i,UpperDecorFeature::new));
    @Override public MapCodec<UpperDecorFeature> codec(){return CODEC;}
    private static boolean rock(BlockState s){return s.is(ModBlocks.RHYOLITE)||s.is(ModBlocks.SCHIST)||s.is(ModBlocks.LIMESTONE)||s.is(ModBlocks.WEATHERED_LIMESTONE)||s.is(ModBlocks.AMPHIBOLITE)||s.is(ModBlocks.CHERT)||s.is(ModBlocks.DACITE)||s.is(ModBlocks.SERPENTINITE);}
    private static boolean valid(WorldGenLevel l,BlockPos p,BlockPos o){return p.getY()>=-57&&p.getY()<40&&(p.getX()>>4)==(o.getX()>>4)&&(p.getZ()>>4)==(o.getZ()>>4)&&l.getHeight(Heightmap.Types.WORLD_SURFACE_WG,p.getX(),p.getZ())-p.getY()>=12&&l.getBiome(p).equals(l.getBiome(o));}
    private static boolean air(WorldGenLevel l,BlockPos p){return l.getBlockState(p).isAir()&&l.getFluidState(p).isEmpty();}
    private static boolean water(WorldGenLevel l,BlockPos p){return l.getBlockState(p).is(Blocks.WATER)&&l.getFluidState(p).isSource();}
    private static boolean put(WorldGenLevel l,BlockPos p,BlockPos o,BlockState s){if(!valid(l,p,o)||!s.canSurvive(l,p))return false;return l.setBlock(p,s,2);}
    private static BlockState b(String n){return UpperEnvironment.block(n).defaultBlockState();}
    @Override public boolean place(WorldGenLevel l,ChunkGenerator g,RandomSource r,BlockPos o){
        if(kind.equals("fossils"))return fossils(l,r,o);
        if(kind.equals("geode"))return geode(l,r,o);
        boolean changed=false;
        for(int dy=-8;dy<=8;dy++){
            BlockPos p=o.above(dy); if(!valid(l,p,o))continue;
            if(kind.equals("wet")){
                if(water(l,p)&&rock(l.getBlockState(p.below()))&&valid(l,p.below(),o)){
                    if(r.nextInt(3)==0)changed|=l.setBlock(p.below(),b("cream_mineral_sediment"),2);
                    String reed=r.nextBoolean()?"cave_reed":"tall_cave_reed";
                    BlockState state=b(reed).setValue(UpperDecor.WATER,true);
                    if(reed.equals("tall_cave_reed")&&valid(l,p.above(),o)&&(air(l,p.above())||water(l,p.above()))){
                        changed|=put(l,p,o,state.setValue(UpperDecor.Reed.PART,0));
                        if(l.getBlockState(p).is(state.getBlock()))changed|=put(l,p.above(),o,state.setValue(UpperDecor.Reed.PART,1).setValue(UpperDecor.WATER,water(l,p.above())));
                    }else changed|=put(l,p,o,b("cave_reed").setValue(UpperDecor.WATER,true));
                    break;
                }
                if((air(l,p)||water(l,p))&&rock(l.getBlockState(p.above()))&&r.nextInt(3)==0){
                    changed|=put(l,p,o,b("submerged_roots").setValue(UpperDecor.WATER,water(l,p)).setValue(CaveHangingBlock.BASE,true).setValue(CaveHangingBlock.TIP,true));break;
                }
                if(air(l,p)&&water(l,p.below())){String[] n={"cave_lotus","cream_cave_lotus","pale_blue_cave_lotus"};changed|=put(l,p,o,b(n[r.nextInt(3)]).setValue(UpperDecor.Lotus.STAGE,UpperDecor.Lotus.Stage.OPEN));break;}
                if(air(l,p)&&rock(l.getBlockState(p.below()))&&r.nextInt(4)==0){changed|=put(l,p,o,b("exposed_submerged_roots"));break;}
                continue;
            }
            if(!air(l,p))continue;
            if(kind.equals("mineral")||kind.equals("thermal")||kind.equals("ordinary")){
                if(r.nextInt(kind.equals("ordinary")?8:2)==0){
                    Direction[] dirs=Direction.values();Direction d=dirs[r.nextInt(dirs.length)];
                    if(valid(l,p.relative(d.getOpposite()),o)&&rock(l.getBlockState(p.relative(d.getOpposite())))){
                        String[] n={"pale_mineral_crust","green_mineral_crust","rust_mineral_crust"};
                        changed|=put(l,p,o,b(n[r.nextInt(3)]).setValue(UpperDecor.Crust.FACING,d));if(changed)break;
                    }
                }
                if(rock(l.getBlockState(p.below()))&&valid(l,p.below(),o)){
                    if(kind.equals("thermal")){
                        String[] n={"cream_mineral_sediment","ochre_mineral_sediment","rust_mineral_sediment"};
                        changed|=l.setBlock(p.below(),b(r.nextInt(6)==0?"geothermal_vent":n[r.nextInt(3)]),2);
                    }else if(l.getBlockState(p.below()).is(ModBlocks.SCHIST))changed|=put(l,p,o,b("schist_fragments"));
                    else if(l.getBlockState(p.below()).is(ModBlocks.RHYOLITE)&&r.nextInt(4)==0)changed|=l.setBlock(p.below(),b("amber_bearing_rhyolite"),2);
                    if(changed)break;
                }
                if(kind.equals("ordinary")&&rock(l.getBlockState(p.above()))&&r.nextInt(8)==0){changed|=put(l,p,o,b("amber_nodule").setValue(UpperDecor.Crust.FACING,Direction.DOWN).setValue(UpperDecor.Nodule.NODULES,1+r.nextInt(3)));if(changed)break;}
            }else if(kind.equals("spires")){
                boolean up=rock(l.getBlockState(p.below()));boolean down=rock(l.getBlockState(p.above()));if(!up&&!down)continue;
                int sign=up?1:-1,len=0,max=1+r.nextInt(4);while(len<max&&valid(l,p.above(sign*len),o)&&air(l,p.above(sign*len)))len++;
                for(int i=0;i<len;i++){int segment=i==len-1?0:i==0?3:i==len-2?1:2;changed|=put(l,p.above(sign*i),o,b("schist_spire").setValue(CaveSpeleothemBlock.UP,up).setValue(CaveSpeleothemBlock.SEGMENT,segment));}if(changed)break;
            }else if(kind.equals("fungus")&&rock(l.getBlockState(p.below()))){
                if(r.nextInt(10)==0&&largeFungus(l,p,o,r))return true;
                changed|=put(l,p,o,b(r.nextBoolean()?"pale_fungus":"pale_fungus_cluster"));if(changed)break;
            }
        }return changed;
    }
    private boolean largeFungus(WorldGenLevel l,BlockPos p,BlockPos o,RandomSource r){
        int h=2+r.nextInt(2);java.util.Map<BlockPos,BlockState> plan=new java.util.LinkedHashMap<>();
        for(int i=0;i<h;i++)plan.put(p.above(i),b("pale_fungus_stem"));
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)plan.put(p.offset(x,h,z),b("pale_fungus_cap"));
        for(BlockPos q:plan.keySet())if(!valid(l,q,o)||!air(l,q))return false;
        plan.forEach((q,s)->l.setBlock(q,s,2));return true;
    }
    private boolean fossils(WorldGenLevel level, RandomSource random, BlockPos origin) {
        for (int dy = -8; dy <= 8; dy++) {
            BlockPos center = origin.above(dy);
            if (!valid(level, center, origin) || fossilHost(level.getBlockState(center)) == null
                    || !exposed(level, center, origin)) continue;
            boolean changed = false;
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    BlockPos pos = center.offset(x, 0, z);
                    if (!valid(level, pos, origin)) continue;
                    String host = fossilHost(level.getBlockState(pos));
                    if (host == null || !random.nextBoolean() || !exposed(level, pos, origin)) continue;
                    if (level.setBlock(pos, b(host), Block.UPDATE_CLIENTS)
                            && level.getBlockEntity(pos) instanceof BrushableBlockEntity excavation) {
                        excavation.setLootTable(UpperEnvironment.FOSSIL_LOOT, random.nextLong());
                        excavation.setChanged();
                        changed = true;
                    }
                }
            }
            if (changed) return true;
        }
        return false;
    }

    private static String fossilHost(BlockState state) {
        if (state.is(ModBlocks.RHYOLITE)) return "fossil_bearing_rhyolite";
        if (state.is(ModBlocks.SCHIST)) return "fossil_bearing_schist";
        if (state.is(UpperEnvironment.block("cream_mineral_sediment"))) return "fossil_bearing_sediment";
        return null;
    }

    private static boolean exposed(WorldGenLevel level, BlockPos pos, BlockPos origin) {
        for (Direction direction : Direction.values()) {
            BlockPos face = pos.relative(direction);
            if ((face.getX() >> 4) == (origin.getX() >> 4) && (face.getZ() >> 4) == (origin.getZ() >> 4)
                    && air(level, face)) return true;
        }
        return false;
    }

    /** Small contained geode; preflight requires all cells be ordinary rock, avoiding ores, water and other features. */
    private boolean geode(WorldGenLevel l,RandomSource r,BlockPos o){
        java.util.Map<BlockPos,BlockState> plan=new java.util.LinkedHashMap<>();
        int rad=3;for(int x=-rad;x<=rad;x++)for(int y=-rad;y<=rad;y++)for(int z=-rad;z<=rad;z++){
            int d=x*x+y*y+z*z;if(d>rad*rad)continue;BlockPos q=o.offset(x,y,z);if(!valid(l,q,o)||!rock(l.getBlockState(q))||!l.getFluidState(q).isEmpty())return false;
            plan.put(q,d<=3?Blocks.CAVE_AIR.defaultBlockState():d<=6&&r.nextInt(3)==0?b("myrmid_geode_crystal_"+r.nextInt(3)):b("myrmid_geode_lining"));
        }plan.forEach((p,s)->l.setBlock(p,s,2));return !plan.isEmpty();
    }
}
