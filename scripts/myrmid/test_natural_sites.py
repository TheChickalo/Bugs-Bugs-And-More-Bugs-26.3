#!/usr/bin/env python3
"""Natural overlay validation against the actual 16 baked layouts, not regenerated examples."""
import json
from pathlib import Path
from collections import Counter
from blocks import collision
from recognize import World, Analyzer, recognize_all, fixture_type
from settlement import reachable
from network import covers

ROOT=Path(__file__).resolve().parents[2]/"src/main/resources/data/bugsbugsandmorebugs"
AIR="minecraft:air"
NODE="bugsbugsandmorebugs:scentnode[state=unregistered]"
DIRS=((1,0),(-1,0),(0,1),(0,-1))
SIZES={"small":5,"established":9,"large":14,"grand":20}

def read(name):
    return json.loads((ROOT/name).read_text())

for name in read("myrmid_settlement/index.json")["settlements"]:
    data=read(f"myrmid_settlement/{name}.json")
    sites=read(f"myrmid_natural/{name}.json")
    w=World()
    for y,z,x,n,i in data["runs"]:
        for xx in range(x,x+n):
            w.blocks[xx,y,z]=data["palette"][i]
    anchors=[p for p,s in w.blocks.items() if s.startswith("bugsbugsandmorebugs:scentstone")]
    assert len(anchors)==1,name
    anchor=anchors[0]
    nodes=[p for p,s in w.blocks.items() if s.startswith("bugsbugsandmorebugs:scentnode")]
    workers=list(map(tuple,sites["workers"]))
    relays=list(map(tuple,sites["relays"]))
    assert len(workers)==len(set(workers))==SIZES[data["size"]],name
    assert len(relays)==len(set(relays)) and not set(workers)&set(relays),name
    for x,y,z in relays+workers:
        assert w.blocks.get((x,y,z))==AIR and w.blocks.get((x,y+1,z))==AIR,name
        assert collision(w.blocks.get((x,y-1,z)))>=1,name
    for p in relays:
        w.blocks[p]=NODE
    nodes+=relays
    connected=[anchor]
    pending=set(nodes)
    for a in connected:
        for p in sorted(pending):
            if covers(a,p):
                pending.remove(p);connected.append(p)
    assert not pending,(name,pending)
    fixtures=[p for p,s in w.blocks.items() if fixture_type(s)]
    assert all(any(covers(e,p) for e in connected) for p in fixtures+workers),name
    floor={"umber":"packed_nest_earth","red_clay":"polished_rhyolite",
           "ochre":"polished_limestone","ash":"polished_schist"}[data["culture"]]
    for x in range(-1,2):
        for z in range(-3,1):
            for y in range(-1,3):
                w.blocks[x,y,z]="bugsbugsandmorebugs:"+floor if y==-1 else AIR
    a=Analyzer(w)
    assert a.walkable((0,0,-3)),name
    reach=reachable(w,(0,0,-3))
    rooms,status=recognize_all(w,fixtures)
    missing=[r["type"] for r in rooms if not any(tuple(p) in reach for p in r["interactions"])]
    assert len(rooms)==len(data["rooms"]) and not missing,(name,len(rooms),len(data["rooms"]),missing,Counter(status.values()))
    assert all(p in reach for p in workers),(name,"unreachable worker site")
    print(f"{name}: {len(rooms)} connected rooms, {len(nodes)} connected nodes, {len(workers)} resident sites")
print("All 16 natural settlement overlays passed")
