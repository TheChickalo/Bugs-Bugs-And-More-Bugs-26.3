package net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.chickalo.bugsbugsandmorebugs.BugsBugsAndMoreBugs;
import net.chickalo.bugsbugsandmorebugs.block.custom.MyrmidColonyBlocks;
import net.chickalo.bugsbugsandmorebugs.block.entity.SupplyCrateBlockEntity;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.*;
import net.chickalo.bugsbugsandmorebugs.worldgen.dimension.ModDimensions;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Generation writes an immutable chunk attachment, never live colony data.
 * Only entity-ticking chunks enter the bounded server-side queue. Missing anchor
 * or relay dependencies wait for a chunk event; unloaded chunks are not polled.
 */
public final class MyrmidNaturalActivation {
    private MyrmidNaturalActivation(){}
    private static final int CHUNKS_PER_TICK=2;

    record Work(String culture,String size,BlockPos entrance,boolean fixtures,List<Long> residents,boolean done){
        static final Codec<Work> CODEC=RecordCodecBuilder.create(i->i.group(
            Codec.STRING.fieldOf("culture").forGetter(Work::culture),
            Codec.STRING.fieldOf("size").forGetter(Work::size),
            BlockPos.CODEC.fieldOf("entrance").forGetter(Work::entrance),
            Codec.BOOL.optionalFieldOf("fixtures",false).forGetter(Work::fixtures),
            Codec.LONG.listOf().optionalFieldOf("residents",List.of()).forGetter(Work::residents),
            Codec.BOOL.optionalFieldOf("done",false).forGetter(Work::done)
        ).apply(i,Work::new));
        Work{entrance=entrance.immutable();residents=List.copyOf(residents);}
        Work progress(boolean fixtures,List<Long> residents,boolean done){return new Work(culture,size,entrance,fixtures,residents,done);}
        MyrmidNaturalLayout layout(){return MyrmidNaturalLayouts.get(culture,size);}
        MyrmidNaturalSites sites(){return MyrmidNaturalSites.get(culture,size);}
        BlockPos anchor(){
            var a=layout().markers().stream().filter(m->m.kind()==MyrmidNaturalLayout.MarkerKind.SCENTSTONE).findFirst().orElseThrow();
            return entrance.offset(a.x(),a.y(),a.z());
        }
    }
    private static final AttachmentType<Work> WORK=AttachmentRegistry.createPersistent(MyrmidContent.id("natural_settlement_work"),Work.CODEC);
    private static Work work(ChunkAccess chunk){return ((AttachmentTarget)chunk).getAttached(WORK);}
    private static void save(ChunkAccess chunk,Work w){((AttachmentTarget)chunk).setAttached(WORK,w);chunk.markUnsaved();}
    static boolean inChunk(ChunkPos chunk,BlockPos pos){return Math.floorDiv(pos.getX(),16)==chunk.x()&&Math.floorDiv(pos.getZ(),16)==chunk.z();}

    /** Called only for the chunk whose structure placement has completed. */
    static void generated(ChunkAccess chunk,String culture,String size,BlockPos entrance){
        if(work(chunk)==null)save(chunk,new Work(culture,size,entrance,false,List.of(),false));
    }

    // Durable anchor identity/tombstone. A destroyed colony is never automatically founded again.
    public static final class Ledger extends SavedData {
        private final Map<Long,String> initialized=new HashMap<>();
        private static final Codec<Ledger> CODEC=Codec.unboundedMap(Codec.STRING,Codec.STRING).xmap(map->{
            var data=new Ledger();map.forEach((k,v)->data.initialized.put(Long.parseLong(k),v));return data;
        }, data->{Map<String,String> out=new HashMap<>();data.initialized.forEach((k,v)->out.put(Long.toString(k),v));return out;});
        private static final SavedDataType<Ledger> TYPE=new SavedDataType<>(MyrmidContent.id("natural_myrmid_foundations"),Ledger::new,CODEC,null);
        static Ledger get(ServerLevel level){return level.getDataStorage().computeIfAbsent(TYPE);}
        void record(BlockPos anchor,String id){initialized.put(anchor.asLong(),id);setDirty();}
    }

    private static final class Queue {
        final LinkedHashSet<ChunkPos> ready=new LinkedHashSet<>();
        final Map<BlockPos,Set<ChunkPos>> waiting=new HashMap<>();
        final Map<ChunkPos,BlockPos> dependency=new HashMap<>();
        void remove(ChunkPos chunk){
            ready.remove(chunk);BlockPos anchor=dependency.remove(chunk);
            if(anchor!=null){var set=waiting.get(anchor);if(set!=null){set.remove(chunk);if(set.isEmpty())waiting.remove(anchor);}}
        }
        void waitFor(ChunkPos chunk,BlockPos anchor){
            remove(chunk);dependency.put(chunk,anchor);waiting.computeIfAbsent(anchor,k->new HashSet<>()).add(chunk);
        }
        void wake(BlockPos anchor){
            var set=waiting.remove(anchor);if(set!=null)for(var p:set){dependency.remove(p);ready.add(p);}
        }
    }
    private static final Map<ServerLevel,Queue> QUEUES=new WeakHashMap<>();
    private static boolean elsewhere(ServerLevel level){return level.dimension().equals(ModDimensions.ELSEWHEREDIM_LEVEL_KEY);}
    public static void register(){
        ServerChunkEvents.CHUNK_LOAD.register((level,chunk,newlyGenerated)->enqueue(level,chunk));
        ServerChunkEvents.CHUNK_UNLOAD.register((level,chunk)->{var q=QUEUES.get(level);if(q!=null)q.remove(chunk.getPos());});
        ServerChunkEvents.FULL_CHUNK_STATUS_CHANGE.register((level,chunk,oldStatus,newStatus)->{
            if(newStatus.isOrAfter(FullChunkStatus.ENTITY_TICKING))enqueue(level,chunk);
            else {var q=QUEUES.get(level);if(q!=null)q.remove(chunk.getPos());}
        });
        ServerTickEvents.END_LEVEL_TICK.register(MyrmidNaturalActivation::tick);
    }
    private static void enqueue(ServerLevel level,LevelChunk chunk){
        if(!elsewhere(level))return;
        Work w=work(chunk);
        if(w==null||w.done())return;
        if(chunk.getFullStatus().isOrAfter(FullChunkStatus.ENTITY_TICKING)){
            var q=QUEUES.computeIfAbsent(level,k->new Queue());q.ready.add(chunk.getPos());
        }
    }
    private static void tick(ServerLevel level){
        Queue q=QUEUES.get(level);
        if(q==null)return;
        for(int i=0;i<CHUNKS_PER_TICK&&!q.ready.isEmpty();i++){
            var it=q.ready.iterator();ChunkPos p=it.next();it.remove();
            LevelChunk chunk=level.getChunkSource().getChunkNow(p.x(),p.z());
            if(chunk==null||!chunk.getFullStatus().isOrAfter(FullChunkStatus.ENTITY_TICKING)){q.remove(p);continue;}
            Work w=work(chunk);if(w==null||w.done()){q.remove(p);continue;}
            process(level,chunk,w,q);
        }
    }
    /** Prevent a right-click from founding a generated anchor with the wrong palette or before activation. */
    public static boolean pendingAnchor(ServerLevel level,BlockPos pos){
        if(!elsewhere(level))return false;
        LevelChunk chunk=level.getChunkSource().getChunkNow(Math.floorDiv(pos.getX(),16),Math.floorDiv(pos.getZ(),16));
        Work w=chunk==null?null:work(chunk);
        return w!=null&&!w.done()&&w.anchor().equals(pos)&&Ledger.get(level).initialized.get(pos.asLong())==null;
    }
    private static void process(ServerLevel level,LevelChunk chunk,Work w,Queue q){
        BlockPos anchor=w.anchor();ChunkPos cp=chunk.getPos();
        var data=MyrmidColonyData.get(level);var ledger=Ledger.get(level);
        String id=ledger.initialized.get(anchor.asLong());
        if(id==null&&inChunk(cp,anchor)){
            var state=chunk.getBlockState(anchor);
            if(!(state.getBlock() instanceof MyrmidColonyBlocks.Scentstone stone)
                    ||!MyrmidColonyBlocks.Scentstone.habitable(level,anchor)){
                ledger.record(anchor,"");id="";
            }else{
                var colony=data.establish(level,anchor,MyrmidNaturalLayout.CULTURES.indexOf(w.culture()));
                id=colony.id();ledger.record(anchor,id);stone.activate(level,anchor);
                BugsBugsAndMoreBugs.LOGGER.debug("Natural Myrmid settlement founded: {} {} at {}",w.culture(),w.size(),anchor);
            }
            q.wake(anchor);
        }
        if(id==null){q.waitFor(cp,anchor);return;}
        var colony=data.byId(id);
        if(colony==null){save(chunk,w.progress(true,w.residents(),true));q.remove(cp);return;}
        var net=MyrmidNetwork.get(level);
        if(!w.fixtures()){
            boolean nodeChanged=false;
            for(var m:w.layout().markers()){
                BlockPos pos=w.entrance().offset(m.x(),m.y(),m.z());
                if(!inChunk(cp,pos))continue;
                switch(m.kind()){
                    case SCENTNODE -> {nodeChanged|=registerNode(level,net,colony,pos);}
                    case SUPPLY_CRATE -> {
                        if(level.getBlockEntity(pos) instanceof SupplyCrateBlockEntity crate){
                            crate.assignColony(colony.id());
                            MyrmidSettlements.seedNewCrate(level,pos,w.culture());
                        }
                    }
                    default -> {}
                }
            }
            for(BlockPos r:w.sites().relays()){
                BlockPos pos=w.entrance().offset(r);
                if(inChunk(cp,pos))nodeChanged|=registerNode(level,net,colony,pos);
            }
            w=w.progress(true,w.residents(),false);save(chunk,w);
            if(nodeChanged){
                // Refresh only existing loaded node blocks; never load distant terrain.
                for(BlockPos pos:net.nodesOf(colony.id())){
                    if(!level.isLoaded(pos))continue;
                    var state=level.getBlockState(pos);var status=net.stateOf(pos);
                    if(state.getBlock() instanceof MyrmidColonyBlocks.Scentnode&&status!=null
                        &&state.getValue(MyrmidColonyBlocks.Scentnode.STATE)!=status)
                        level.setBlock(pos,state.setValue(MyrmidColonyBlocks.Scentnode.STATE,status),Block.UPDATE_CLIENTS);
                }
                q.wake(anchor);
            }
        }
        List<Long> completed=new ArrayList<>(w.residents());boolean pending=false;
        for(BlockPos r:w.sites().workers()){
            BlockPos pos=w.entrance().offset(r);
            if(!inChunk(cp,pos)||completed.contains(pos.asLong()))continue;
            if(!net.inTerritory(colony,pos)){pending=true;continue;}
            // Entity-ticking status, local block checks and stable identity. A destroyed/blocked
            // resident site is consumed, not retried indefinitely or moved into ungenerated terrain.
            UUID uuid=UUID.nameUUIDFromBytes((colony.id()+"/natural/"+pos.asLong()).getBytes(StandardCharsets.UTF_8));
            if(level.getEntity(uuid)==null&&chunk.getBlockState(pos).isAir()&&chunk.getBlockState(pos.above()).isAir()
                    &&chunk.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP)){
                var entity=new MyrmidWorkerEntity(MyrmidContent.WORKER,level);
                entity.setUUID(uuid);entity.setPersistenceRequired();
                entity.snapTo(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,0,0);
                entity.assignNaturalColony(level,colony);
                if(!level.addFreshEntity(entity)){
                    BugsBugsAndMoreBugs.LOGGER.warn("Failed natural Myrmid resident at {}",pos);
                }
            }
            completed.add(pos.asLong());
        }
        save(chunk,w.progress(true,completed,!pending));
        if(pending)q.waitFor(cp,anchor);else q.remove(cp);
    }
    private static boolean registerNode(ServerLevel level,MyrmidNetwork network,MyrmidColonyData.Colony colony,BlockPos pos){
        var state=level.getBlockState(pos);
        if(!(state.getBlock() instanceof MyrmidColonyBlocks.Scentnode))return false;
        return network.registerNaturalNode(colony,pos);
    }
}
