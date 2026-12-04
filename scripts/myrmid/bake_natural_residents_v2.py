#!/usr/bin/env python3
"""Bake resident sites from actual room geometry and shared entrance modules.
No Minecraft world reads; run offline whenever settlement geometry changes.
"""
import json
from pathlib import Path
from collections import Counter
from blocks import collision, base_id
from recognize import World, Analyzer, recognize_all, fixture_type
from settlement import reachable
from network import covers

ROOT=Path(__file__).resolve().parents[2]/"src/main/resources/data/bugsbugsandmorebugs"
AIR="minecraft:air"
NODE="bugsbugsandmorebugs:scentnode[state=unregistered]"
TARGET={"small":8,"established":14,"large":22,"grand":30}
FAILURES=[]

def read(name):
    return json.loads((ROOT/name).read_text())

def distance(a,b):
    return sum((x-y)**2 for x,y in zip(a,b))

def world_for(data,sites,mode,relays=True):
    w=World()
    for y,z,x,n,i in data["runs"]:
        for xx in range(x,x+n):
            w.blocks[xx,y,z]=data["palette"][i]
    if relays:
        for p in sites["relays"]:
            w.blocks[tuple(p)]=NODE
    module=read(f"myrmid_entrance/{data['culture']}_{mode}.json")
    for x,y,z,i in module["cells"]:
        w.blocks[x,y,z]=module["palette"][i]
    return w,(0,0,module["start"])

def bake(name):
    data=read(f"myrmid_settlement/{name}.json")
    sites=read(f"myrmid_natural/{name}.json")
    worlds=[world_for(data,sites,m) for m in ("surface","cave")]
    w,start=worlds[0]
    anchors=[p for p,s in w.blocks.items() if base_id(s)=="bugsbugsandmorebugs:scentstone"]
    assert len(anchors)==1,name
    anchor=anchors[0]
    nodes=[p for p,s in w.blocks.items() if base_id(s)=="bugsbugsandmorebugs:scentnode"]
    connected=[anchor];pending=set(nodes)
    for a in connected:
        for p in sorted(pending):
            if covers(a,p):pending.remove(p);connected.append(p)
    assert not pending,(name,pending)
    fixtures=[p for p,s in w.blocks.items() if fixture_type(s)]
    assert all(any(covers(e,p) for e in connected) for p in fixtures),name
    reach=None
    for world,start in worlds:
        assert Analyzer(world).walkable(start),(name,start)
        r=reachable(world,start)
        rooms,status=recognize_all(world,fixtures)
        missing=[room["type"] for room in rooms if not any(tuple(p) in r for p in room["interactions"])]
        if len(rooms)!=len(data["rooms"]) or missing:
            base,base_start=world_for(data,sites,"surface" if start[2]==-7 else "cave",False)
            base_reach=reachable(base,base_start)
            base_rooms,_=recognize_all(base,fixtures)
            base_missing=[room["type"] for room in base_rooms if not any(tuple(p) in base_reach for p in room["interactions"])]
            print("CONNECTIVITY_FAILURE",name,start,len(rooms),len(data["rooms"]),missing,"without added relays",base_missing,flush=True)
            FAILURES.append((name,start,missing))
        reach=r if reach is None else reach&r
    def valid(p):
        x,y,z=p
        floor=w.blocks.get((x,y-1,z))
        if floor is None or collision(floor)!=1:return False
        b=base_id(floor)
        if fixture_type(floor) or any(t in b for t in ("stairs","slab","scentnode","honeydew_trough","leaves")):return False
        return all(world.blocks.get(p)==AIR and world.blocks.get((x,y+1,z))==AIR for world,_ in worlds) and any(covers(e,p) for e in connected)
    candidates=sorted(p for p in reach if valid(p))
    selected=[]
    def add_near(target,minimum=4,max_distance=36):
        eligible=[p for p in candidates if distance(p,target)<=max_distance and all(distance(p,q)>=minimum for q in selected)]
        if eligible:selected.append(min(eligible,key=lambda p:(distance(p,target),p)))
    for _ in range(2):add_near(anchor,9,64)
    beds=sorted(p for p in fixtures if fixture_type(w.blocks[p])=="sleeping_quarters")
    for p in beds:
        if len(selected)>=TARGET[data["size"]]:break
        add_near(p,4,25)
    while len(selected)<TARGET[data["size"]]:
        eligible=[p for p in candidates if all(distance(p,q)>=4 for q in selected)]
        if not eligible:break
        # Prefer fixtures and spread across the populated portion of the settlement.
        selected.append(min(eligible,key=lambda p:(min(distance(p,f) for f in fixtures),-min((distance(p,q) for q in selected),default=0),p)))
    if len(selected)!=TARGET[data["size"]]:FAILURES.append((name,"resident count",len(selected),len(candidates)))
    print("NATURAL_SITES "+name+" "+json.dumps(selected,separators=(",",":")),flush=True)
    return selected

if __name__=="__main__":
    for name in read("myrmid_settlement/index.json")["settlements"]:
        try:bake(name)
        except AssertionError as e:
            print("BAKE_FAILURE",name,str(e),flush=True);FAILURES.append((name,str(e)))
    if FAILURES:raise SystemExit(f"{len(FAILURES)} validation failures")
