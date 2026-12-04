package net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** Native saved piece. Only the requested chunk is touched; no live colony state during generation. */
public final class MyrmidSettlementPiece extends StructurePiece {
    private static final int FLAGS=Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final Map<String,BlockState[]> PALETTES=new ConcurrentHashMap<>();
    private final String culture,size,entranceMode;
    private final BlockPos entrance;
    public String culture(){return culture;}
    public String size(){return size;}
    public BlockPos entrance(){return entrance;}
    public MyrmidNaturalLayout layout(){return MyrmidNaturalLayouts.get(culture,size);}

    public MyrmidSettlementPiece(String culture,String size,BlockPos entrance,String mode){
        super(MyrmidSettlementStructure.PIECE,0,bounds(culture,size,entrance,mode));
        this.culture=culture;this.size=size;this.entrance=entrance.immutable();this.entranceMode=mode;
    }
    public MyrmidSettlementPiece(StructurePieceSerializationContext context,CompoundTag tag){
        super(MyrmidSettlementStructure.PIECE,tag);
        culture=tag.getStringOr("Culture","umber");
        size=tag.getStringOr("Size","small");
        entranceMode=tag.getStringOr("EntranceMode","legacy");
        entrance=new BlockPos(tag.getIntOr("EntranceX",0),tag.getIntOr("EntranceY",0),tag.getIntOr("EntranceZ",0));
    }
    private static BoundingBox bounds(String culture,String size,BlockPos e,String mode){
        var b=MyrmidNaturalLayouts.get(culture,size).bounds();
        return new BoundingBox(e.getX()+Math.min(-2,b.minX()),e.getY()+Math.min(-1,b.minY()),
            e.getZ()+Math.min(MyrmidEntrance.start(mode),b.minZ()),e.getX()+Math.max(2,b.maxX()),
            e.getY()+Math.max(3,b.maxY()),e.getZ()+Math.max(0,b.maxZ()));
    }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context,CompoundTag tag){
        tag.putString("Culture",culture);tag.putString("Size",size);tag.putString("EntranceMode",entranceMode);
        tag.putInt("EntranceX",entrance.getX());tag.putInt("EntranceY",entrance.getY());tag.putInt("EntranceZ",entrance.getZ());
    }
    private BlockState[] states(){
        return PALETTES.computeIfAbsent(culture+"_"+size,k->{
            var plan=layout();var out=new BlockState[plan.palette().size()];
            for(int i=0;i<out.length;i++){
                out[i]=MyrmidRoomTemplates.parseState(plan.placementState(i));
                if(out[i]==null) throw new IllegalStateException("Unknown settlement palette: "+plan.placementState(i));
            }
            return out;
        });
    }
    @Override public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
            RandomSource random,BoundingBox chunkBB,ChunkPos chunkPos,BlockPos referencePos){
        var plan=layout();
        if(!plan.fitsHeight(entrance.getY(),level.getMinY(),level.getMaxY()+1))return;
        var palette=states();
        var rows=plan.runsForChunk(chunkPos.x(),chunkPos.z(),entrance.getX(),entrance.getY(),entrance.getZ());
        BlockPos.MutableBlockPos cursor=new BlockPos.MutableBlockPos();
        // Place support and architecture first. Hanging chains are vertical and stay within one chunk.
        for(var r:rows){
            BlockState s=palette[r.paletteIndex()];
            if(MyrmidHangingPlacement.isHanging(s))continue;
            for(int x=r.x();x<=r.lastX();x++){
                cursor.set(x,r.y(),r.z());
                if(chunkBB.isInside(cursor))level.setBlock(cursor,s,FLAGS);
            }
        }
        for(int i=rows.size()-1;i>=0;i--){
            var r=rows.get(i);BlockState s=palette[r.paletteIndex()];
            if(!MyrmidHangingPlacement.isHanging(s))continue;
            for(int x=r.x();x<=r.lastX();x++){
                cursor.set(x,r.y(),r.z());
                if(chunkBB.isInside(cursor))level.setBlock(cursor,s,FLAGS);
            }
        }
        // Add only prevalidated natural relay sites, leaving the original manual fixtures untouched.
        var sites=MyrmidNaturalSites.get(culture,size);
        BlockState relay=MyrmidRoomTemplates.parseState("bugsbugsandmorebugs:scentnode[state=unregistered]");
        for(BlockPos relative:sites.relays()){
            BlockPos pos=entrance.offset(relative);
            if(chunkBB.isInside(pos))level.setBlock(pos,relay,FLAGS);
        }
        if(!entranceMode.equals("legacy"))MyrmidEntrance.place(level,chunkBB,entrance,culture,entranceMode);
        else {
        // Old saved pieces retain their original entrance geometry.
        BlockState floor=MyrmidRoomTemplates.parseState(switch(culture){
            case "red_clay"->"bugsbugsandmorebugs:polished_rhyolite";
            case "ochre"->"bugsbugsandmorebugs:polished_limestone";
            case "ash"->"bugsbugsandmorebugs:polished_schist";
            default->"bugsbugsandmorebugs:packed_nest_earth";
        });
        for(int x=-1;x<=1;x++)for(int z=-3;z<=0;z++)for(int y=-1;y<=2;y++){
            cursor.set(entrance.getX()+x,entrance.getY()+y,entrance.getZ()+z);
            if(chunkBB.isInside(cursor))level.setBlock(cursor,y==-1?floor:Blocks.AIR.defaultBlockState(),FLAGS);
        }
        }
        // Store persistent work only in chunks containing initialization markers or residents.
        boolean relevant=plan.markers().stream().anyMatch(m->MyrmidNaturalActivation.inChunk(chunkPos,entrance.offset(m.x(),m.y(),m.z())))
            || sites.relays().stream().anyMatch(pos->MyrmidNaturalActivation.inChunk(chunkPos,entrance.offset(pos)))
            || sites.workers().stream().anyMatch(pos->MyrmidNaturalActivation.inChunk(chunkPos,entrance.offset(pos)));
        if(relevant)MyrmidNaturalActivation.generated(level.getChunk(chunkPos.x(),chunkPos.z()),culture,size,entrance);
    }
}
