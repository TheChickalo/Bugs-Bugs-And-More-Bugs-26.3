import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms.MyrmidNaturalLayout;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.rooms.MyrmidNaturalLayout.Run;

/** Standalone test, with no Minecraft or Gradle dependencies. */
public final class NaturalLayoutTest {
    record Cell(int x, int y, int z) {}
    static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
    public static void main(String[] args) throws Exception {
        var palette = List.of("minecraft:air", "bugsbugsandmorebugs:scentstone[state=active]",
                "bugsbugsandmorebugs:scentnode[state=active]", "bugsbugsandmorebugs:supply_crate[facing=north]");
        var rows = List.of(new Run(-60, -17, -35, 72, 0), new Run(0, 0, 0, 1, 1),
                new Run(-30, 16, -16, 1, 2), new Run(5, 25, 31, 1, 3));
        verify("synthetic", palette, rows, true);
        var plan = new MyrmidNaturalLayout(palette, rows);
        check(plan.placementState(1).endsWith("state=inactive]"), "inactive anchor");
        check(plan.placementState(2).endsWith("state=unregistered]"), "unregistered node");
        check(plan.placementState(3).equals(palette.get(3)), "preserve crate orientation");
        try {
            new MyrmidNaturalLayout(palette, List.of(new Run(0,0,0,1,1),new Run(0,0,0,1,0)));
            throw new AssertionError("accepted duplicate cells");
        } catch (IllegalArgumentException expected) { }
        var counts = new HashMap<String,Integer>();
        for (int i=0;i<1000;i++) counts.merge(MyrmidNaturalLayout.sizeForRoll(i),1,Integer::sum);
        check(counts.equals(Map.of("small",650,"established",270,"large",75,"grand",5)), "size weights");
        for (String culture:MyrmidNaturalLayout.CULTURES) {
            counts.clear();
            for(int i=0;i<10;i++) counts.merge(MyrmidNaturalLayout.cultureForRoll(culture,i),1,Integer::sum);
            check(counts.size()==4 && counts.get(culture)==7 && counts.values().stream().mapToInt(Integer::intValue).sum()==10,
                    "culture weights");
        }
        for(String file:args) {
            var lines=Files.readAllLines(Path.of(file));
            int count=Integer.parseInt(lines.getFirst());
            var bakedPalette=List.copyOf(lines.subList(1,1+count));
            var bakedRows=new ArrayList<Run>();
            for(String line:lines.subList(1+count,lines.size())) {
                String[] r=line.split(",");
                bakedRows.add(new Run(Integer.parseInt(r[0]),Integer.parseInt(r[1]),Integer.parseInt(r[2]),
                        Integer.parseInt(r[3]),Integer.parseInt(r[4])));
            }
            verify(Path.of(file).getFileName().toString(),bakedPalette,bakedRows,false);
        }
        System.out.println("Natural layout tests passed");
    }
    static void verify(String name,List<String> palette,List<Run> rows,boolean exhaustive) {
        var plan=new MyrmidNaturalLayout(palette,rows);
        var original=new HashMap<Cell,Integer>();
        for(Run r:rows) for(int x=r.x();x<=r.lastX();x++)
            check(original.put(new Cell(x,r.y(),r.z()),r.paletteIndex())==null,name+" overlapping source");
        check(original.size()==plan.blockCount(),name+" block count");
        var b=plan.bounds();
        int entranceY=MyrmidNaturalLayout.MIN_SETTLEMENT_Y-b.minY();
        check(plan.fitsHeight(entranceY,-128,640),name+" boundary fit");
        check(!plan.fitsHeight(entranceY-1,-128,640),name+" horizon breach");
        check(!plan.fitsHeight(640-b.maxY(),-128,640),name+" upper breach");
        var random=new Random(913792);
        int trials=exhaustive?256:8;
        for(int i=0;i<trials;i++) {
            int ex=exhaustive?i%16-32:random.nextInt(500)-250;
            int ez=exhaustive?i/16-32:random.nextInt(500)-250;
            var actual=new HashMap<Cell,Integer>();
            for(int cz=Math.floorDiv(ez+b.minZ(),16);cz<=Math.floorDiv(ez+b.maxZ(),16);cz++) {
                for(int cx=Math.floorDiv(ex+b.minX(),16);cx<=Math.floorDiv(ex+b.maxX(),16);cx++) {
                    for(Run r:plan.runsForChunk(cx,cz,ex,entranceY,ez)) {
                        check(Math.floorDiv(r.x(),16)==cx && Math.floorDiv(r.lastX(),16)==cx
                                && Math.floorDiv(r.z(),16)==cz,name+" out-of-chunk write");
                        for(int x=r.x();x<=r.lastX();x++)
                            check(actual.put(new Cell(x-ex,r.y()-entranceY,r.z()-ez),r.paletteIndex())==null,
                                    name+" duplicated placement");
                    }
                }
            }
            check(original.equals(actual),name+" clipped reconstruction mismatch at "+ex+","+ez);
        }
        System.out.println(name+": "+plan.blockCount()+" blocks, "+trials+" offsets");
    }
}
