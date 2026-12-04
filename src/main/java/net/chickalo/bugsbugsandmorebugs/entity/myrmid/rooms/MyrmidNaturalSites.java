package net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;

/** Natural-only relay and resident coordinates, validated against the shipped baked layout. */
public record MyrmidNaturalSites(List<BlockPos> relays, List<BlockPos> workers) {
    private static final Map<String,MyrmidNaturalSites> CACHE=new ConcurrentHashMap<>();
    public MyrmidNaturalSites {
        relays=List.copyOf(relays);workers=List.copyOf(workers);
    }
    public static MyrmidNaturalSites get(String culture,String size) {
        if(!MyrmidNaturalLayout.CULTURES.contains(culture)||!MyrmidNaturalLayout.SIZES.contains(size))
            throw new IllegalArgumentException("Unknown settlement variant");
        return CACHE.computeIfAbsent(culture+"_"+size,MyrmidNaturalSites::load);
    }
    private static MyrmidNaturalSites load(String name) {
        try(var in=MyrmidNaturalSites.class.getResourceAsStream("/data/bugsbugsandmorebugs/myrmid_natural/"+name+".json")){
            if(in==null)throw new IllegalStateException("Missing natural sites "+name);
            var root=JsonParser.parseReader(new InputStreamReader(in,StandardCharsets.UTF_8)).getAsJsonObject();
            return new MyrmidNaturalSites(read(root.getAsJsonArray("relays")),read(root.getAsJsonArray("workers")));
        }catch(Exception e){throw new IllegalStateException("Invalid natural sites "+name,e);}
    }
    private static List<BlockPos> read(JsonArray a){
        List<BlockPos> out=new ArrayList<>();
        for(var value:a){var v=value.getAsJsonArray();out.add(new BlockPos(v.get(0).getAsInt(),v.get(1).getAsInt(),v.get(2).getAsInt()));}
        return out;
    }
}
