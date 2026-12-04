package net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Dedicated entrance gallery modules. Geometry is shared with the offline connectivity tests. */
final class MyrmidEntrance {
    record Cell(BlockPos relative,BlockState state) {}
    private static final Map<String,List<Cell>> CACHE=new ConcurrentHashMap<>();
    static int start(String mode){return switch(mode){case "surface"->-7;case "cave"->-4;default->-3;};}
    static void place(WorldGenLevel level,BoundingBox chunk,BlockPos origin,String culture,String mode){
        if(!mode.equals("surface")&&!mode.equals("cave"))throw new IllegalArgumentException("Unknown entrance mode");
        for(Cell cell:CACHE.computeIfAbsent(culture+"_"+mode,MyrmidEntrance::load)){
            BlockPos pos=origin.offset(cell.relative());
            if(chunk.isInside(pos))level.setBlock(pos,cell.state(),Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);
        }
    }
    private static List<Cell> load(String name){
        try(var in=MyrmidEntrance.class.getResourceAsStream("/data/bugsbugsandmorebugs/myrmid_entrance/"+name+".json")){
            if(in==null)throw new IllegalStateException("Missing entrance gallery "+name);
            var json=JsonParser.parseReader(new InputStreamReader(in,StandardCharsets.UTF_8)).getAsJsonObject();
            List<BlockState> palette=new ArrayList<>();
            for(var state:json.getAsJsonArray("palette")){
                BlockState block=MyrmidRoomTemplates.parseState(state.getAsString());
                if(block==null)throw new IllegalStateException("Unknown entrance material "+state);
                palette.add(block);
            }
            List<Cell> cells=new ArrayList<>();
            for(var row:json.getAsJsonArray("cells")){
                var v=row.getAsJsonArray();
                cells.add(new Cell(new BlockPos(v.get(0).getAsInt(),v.get(1).getAsInt(),v.get(2).getAsInt()),palette.get(v.get(3).getAsInt())));
            }
            return List.copyOf(cells);
        }catch(Exception e){throw new IllegalStateException("Could not load entrance "+name,e);}
    }
}
