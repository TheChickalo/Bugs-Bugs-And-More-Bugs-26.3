"""Re-finish the shipped templates without changing their chamber geometry or fixture positions.
Run after room/settlement generation when editing baked assets directly. Also usable as an audit.
"""
from collections import Counter, defaultdict
import json
from pathlib import Path
from finish import AIR, CHAIN, LANTERNS, LANTERN_BULB, LANTERN_VINE, base, complete_hanging
from blocks import props, collision

ROOT = Path(__file__).resolve().parents[2] / 'src/main/resources/data/bugsbugsandmorebugs'


def room_decode(doc):
    return {(x, y, z): doc['legend'][c] for y, layer in enumerate(doc['layers_bottom_up'])
            for z, row in enumerate(layer) for x, c in enumerate(row) if c != ' '}


def room_encode(doc, cells):
    reverse = {v: k for k, v in doc['legend'].items() if k != ' '}
    pool = iter('ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789#$&*+=<>?/!%~@^_-|:;,.()[]{}')
    for state in sorted(set(cells.values()) - set(reverse)):
        c = next(c for c in pool if c not in doc['legend'])
        doc['legend'][c] = state
        reverse[state] = c
    doc['layers_bottom_up'] = [[''.join(reverse[cells[x,y,z]] if (x,y,z) in cells else ' '
                                       for x in range(len(row))) for z, row in enumerate(layer)]
                               for y, layer in enumerate(doc['layers_bottom_up'])]


def settlement_decode(doc):
    return {(x, y, z): doc['palette'][i] for y, z, x0, n, i in doc['runs'] for x in range(x0, x0+n)}


def settlement_encode(doc, cells):
    pal = list(doc['palette'])
    idx = {s:i for i,s in enumerate(pal)}
    rows = defaultdict(list)
    for (x,y,z), s in cells.items():
        if s not in idx:
            idx[s] = len(pal)
            pal.append(s)
        rows[y,z].append((x,idx[s]))
    runs = []
    for (y,z), points in sorted(rows.items()):
        points.sort()
        start = last = points[0][0]
        cur = points[0][1]
        for x,i in points[1:]:
            if x == last+1 and i == cur:
                last = x
                continue
            runs.append([y,z,start,last-start+1,cur])
            start = last = x
            cur = i
        runs.append([y,z,start,last-start+1,cur])
    doc['palette'], doc['runs'] = pal, runs


def audit(before, after):
    assert before.keys() == after.keys(), 'changed structural bounds'
    changed = 0
    for p, st in after.items():
        old = before[p]
        if old != st:
            assert base(old) in CHAIN | LANTERNS | {AIR}, (p,old,st)
            assert base(st) in CHAIN | LANTERNS, (p,old,st)
            assert collision(old) == collision(st) == 0, (p,old,st)
            changed += 1
            if old == AIR:
                assert all(after.get((p[0],p[1]-j,p[2])) == AIR or base(after.get((p[0],p[1]-j,p[2]))) in CHAIN | LANTERNS for j in (1,2)), p
        b = base(st)
        x,y,z = p
        if b in CHAIN:
            pr = props(st)
            assert pr['base'] == str(base(after.get((x,y+1,z))) != b).lower(), (p,st)
            assert pr['tip'] == str(base(after.get((x,y-1,z))) != b).lower(), (p,st)
        elif b == LANTERN_VINE:
            assert props(st)['base'] == str(base(after.get((x,y+1,z))) != LANTERN_VINE).lower(), (p,st)
    return changed


def main():
    totals = Counter()
    for folder, indexkey, decode, encode, compact in [
        ('myrmid_room_template','templates',room_decode,room_encode,False),
        ('myrmid_settlement','settlements',settlement_decode,settlement_encode,True)]:
        directory = ROOT / folder
        names = json.loads((directory/'index.json').read_text())[indexkey]
        for name in names:
            path = directory / (name+'.json')
            doc = json.loads(path.read_text())
            before = decode(doc)
            after = dict(before)
            complete_hanging(after)
            changed = audit(before,after)
            # Idempotence: a repeat pass must not grow again or change flags.
            twice = dict(after)
            complete_hanging(twice)
            assert twice == after, name
            if changed:
                encode(doc,after)
                assert decode(doc) == after, name
                path.write_text(json.dumps(doc, separators=(',',':')) if compact else json.dumps(doc,indent=1), encoding='utf-8')
            totals[folder+'_checked'] += 1
            totals[folder+'_changed'] += bool(changed)
            totals['changed_cells'] += changed
            totals['lantern_vines'] += sum(base(st) == LANTERN_VINE for st in after.values())
    print(dict(totals))

if __name__ == '__main__':
    main()
