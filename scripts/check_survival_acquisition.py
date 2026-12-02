"""Round 6D static audit: how every registered block/item can be obtained in survival.
Usage: python3 scripts/check_survival_acquisition.py [repo] [--json]
Lines ending without any source ('-') or showing only 'settlement' need a decision."""
import json,os,re,glob,sys
R=sys.argv[1] if len(sys.argv) > 1 else '.'; NS='bugsbugsandmorebugs'
J=os.path.join(R,'src/main/java/net/chickalo/bugsbugsandmorebugs')
src={p:open(p,encoding='utf-8').read() for p in glob.glob(J+'/**/*.java',recursive=True)}
blocks=set(); items=set(); noitem=set(); const={}
for p,s in src.items():
    for m in re.finditer(r'(?:public static final [\w.<>]+ (\w+)\s*=\s*(?:\([\w.]+\)\s*)?)?register(Block|OreBlock|MineralBlock|BlockWithoutBlockItem|Item)\(\s*"([a-z0-9_]+)"',s):
        kind,i=m.group(2),m.group(3)
        if kind=='Item': items.add(i)
        else:
            blocks.add(i)
            if kind=='BlockWithoutBlockItem': noitem.add(i)
            else: items.add(i)
        if m.group(1): const[m.group(1)]=i
    for m in re.finditer(r'(\w+)\s*=\s*Registry\.register\(BuiltInRegistries\.(ITEM|BLOCK),\s*\w*\.?id\("([a-z0-9_]+)"\)',s):
        (items if m.group(2)=='ITEM' else blocks).add(m.group(3)); const[m.group(1)]=m.group(3)
def ids(t): return set(re.findall(NS+r':([a-z0-9_]+)',t))
def files(*pats):
    out=[]
    for p in pats: out+=glob.glob(os.path.join(R,p),recursive=True)
    return out
recipe={}
for f in files('src/main/generated/data/%s/recipe/*.json'%NS,'src/main/resources/data/%s/recipe/*.json'%NS):
    d=json.load(open(f,encoding='utf-8')); r=d.get('result',{}); rid=r.get('id') if isinstance(r,dict) else r
    if rid and rid.startswith(NS+':'): recipe.setdefault(rid.split(':')[1],set()).add(d['type'].split(':')[1])
lootfiles={os.path.basename(f)[:-5]:open(f,encoding='utf-8').read() for f in files('src/main/generated/data/%s/loot_table/blocks/*.json'%NS,'src/main/resources/data/%s/loot_table/blocks/*.json'%NS)}
dropped_by_other={}
for b,t in lootfiles.items():
    for i in ids(t):
        if i!=b: dropped_by_other.setdefault(i,set()).add(b)
ent=set()
for f in files('src/main/resources/data/%s/loot_table/entities/*.json'%NS): ent|=ids(open(f).read())
wg=set()
for f in files('src/main/generated/data/%s/worldgen/**/*.json'%NS,'src/main/resources/data/%s/worldgen/**/*.json'%NS): wg|=ids(open(f).read())
for p,s in src.items():
    if '/worldgen/' in p:
        for c in re.findall(r'ModBlocks\.([A-Z0-9_]+)',s):
            if c in const: wg.add(const[c])
settle=set()
for f in files('src/main/resources/data/%s/myrmid_*/**/*.json'%NS): settle|=ids(open(f).read())
for p,s in src.items():
    if '/rooms/' in p:
        for c in re.findall(r'ModBlocks\.([A-Z0-9_]+)',s):
            if c in const: settle.add(const[c])
transform=set()
for p,s in src.items():
    if re.search(r'Strippable|Tilling|registerTilling|PaddyTilling',p+s):
        for m in re.finditer(r'(?:registerTilling|put|register\w*)\([^;]*?ModBlocks\.([A-Z0-9_]+)\s*\)',s):
            if m.group(1) in const: transform.add(const[m.group(1)])
for p,s in src.items():
    if p.endswith('ModStrippableBlocks.java') or p.endswith('ModPaddyTilling.java') or p.endswith('ModBlocks.java'):
        for m in re.finditer(r'(?:StrippableBlockRegistry\.register|registerTilling|BlockTransformerHelper\.\w+)\(\s*ModBlocks\.[A-Z0-9_]+\s*,\s*ModBlocks\.([A-Z0-9_]+)',s):
            if m.group(1) in const: transform.add(const[m.group(1)])
out={}
for i in sorted(items|blocks):
    s=[]
    if i in recipe: s.append('recipe('+'/'.join(sorted(recipe[i]))+')')
    if i in wg: s.append('worldgen')
    if i in dropped_by_other: s.append('drop_from('+','.join(sorted(dropped_by_other[i]))[:40]+')')
    if i in ent: s.append('mob_drop')
    if i in transform: s.append('tool_transform')
    if i in settle: s.append('settlement')
    out[i]={'block':i in blocks,'noitem':i in noitem,'sources':s,'loot':i in lootfiles}
# json report: pass --json to write survival_audit.json
if '--json' in sys.argv: json.dump(out,open('survival_audit.json','w'),indent=1)
for i,v in out.items():
    print('%-40s %s %s %s'%(i,'B' if v['block'] else 'I',' '.join(v['sources']) or '-', '' if (not v['block'] or v['loot'] or v['noitem']) else 'NO-LOOT'))
