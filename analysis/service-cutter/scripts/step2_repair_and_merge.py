import sys, json, itertools
import os, sys; os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'results', 'v2')); sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from sclib import *
S = json.load(open('step1/step1_rules123.json'))
UB = UR['B']
zones = {z['name']: set(z['nanoentities']) for z in UB['separatedSecurityZones']}
aggs = {a['name']: set(a['nanoentities']) for a in UB['aggregates']}

def min_moves(svcs):
    """fields that must move to satisfy rule 1 (zone conflicts: smaller side; split aggregates: fields outside the main home)"""
    moves = []
    for ns in svcs:
        sides = [(zn, zones[zn] & set(ns)) for zn in zones]
        sides = [(zn, f) for zn, f in sides if f]
        if len(sides) > 1:
            zn, f = min(sides, key=lambda x: len(x[1])); moves.append((sorted(f), zn))
    for an, f in aggs.items():
        homes = Counter(i for i, ns in enumerate(svcs) for n in ns if n in f)
        if len(homes) > 1:
            main = homes.most_common(1)[0][0]
            moves.append((sorted(n for n in f if n not in svcs[main]), an))
    return moves

report = {"rule1b": [], "base": None, "rule4a": []}
base = None
for s in S:
    if s['scenario'] != 'B' or s['modal_rule1']: continue
    svcs = [ns for _, ns in services_from_part(s['modal_part_string'])]
    mv = min_moves(svcs); nfields = sum(len(f) for f, _ in mv)
    entry = dict(algorithm=s['algorithm'], fields_to_move=nfields, moves=mv, eligible=nfields <= 1)
    if nfields <= 1:
        (field,), group = mv[0][0], mv[0][1]
        target_set = zones.get(group) or aggs.get(group)
        new = [list(ns) for ns in svcs]
        src = next(i for i, ns in enumerate(new) if field in ns); new[src].remove(field)
        tgt = max(range(len(new)), key=lambda i: len(set(new[i]) & (target_set - {field})))
        new[tgt].append(field)
        ok1, why = rule1(new, 'B'); ok2, mx = rule2(new)
        entry.update(moved=field, from_service=name_service(svcs[src]), to_service=name_service(new[tgt]),
                     after_rule1=ok1, after_rule2=ok2, after_max=mx, rule3_modal_count=s['modal_count'])
        if ok1 and ok2 and s['modal_count'] >= 8 and base is None:
            base = dict(algorithm=s['algorithm'] + ' + rule 1b', services=new)
    report['rule1b'].append(entry)

# ---- readable short names for the base services
def short(ns):
    e = Counter(ENTITY_OF[n] for n in ns)
    if set(ns) == {n for n in NE if n.startswith('User.') and n.split('.')[1] in ('uid','name','password','status','role','register_time')}: return 'Account'
    if 'PointsTransaction' in e: return 'Balance'
    return {'PointsRule':'PointsRule','PaymentMethod':'PaymentMethod','Order':'Order','Product':'Product'}[e.most_common(1)[0][0]]
base['names'] = [short(ns) for ns in base['services']]
report['base'] = {n: sorted(ns, key=NE.index) for n, ns in zip(base['names'], base['services'])}
report['base_algorithm'] = base['algorithm']

# ---- rule 4a
ucs = UB['useCases']
def writers(ns): return [u['name'] for u in ucs if set(u['nanoentitiesWritten']) & set(ns)]
def protected(ns): return any(set(ns) & z for z in zones.values()) or any(set(ns) & a for a in aggs.values())
def coaccess(sa, sb):
    t = 0
    for u in ucs:
        acc = set(u['nanoentitiesRead']) | set(u['nanoentitiesWritten'])
        t += len(acc & set(sa)) * len(acc & set(sb))
    ea = {ENTITY_OF[n] for n in sa}; eb = {ENTITY_OF[n] for n in sb}
    t += sum(1 for r in ERM['relations'] if (r['origin'] in ea and r['destination'] in eb) or (r['origin'] in eb and r['destination'] in ea))
    return t
cur = dict(zip(base['names'], [list(x) for x in base['services']]))
while True:
    cand = [n for n, ns in cur.items() if not writers(ns) and not protected(ns)]
    status = {n: dict(writers=writers(ns), protected=protected(ns)) for n, ns in cur.items()}
    if not cand:
        report['rule4a'].append(dict(step='stop', status=status)); break
    s = sorted(cand)[0]
    aff = {t: dict(tool_relation_score=round(proximity(cur[s], cur[t], 'B'), 2), coaccess=coaccess(cur[s], cur[t])) for t in cur if t != s}
    order = sorted(aff, key=lambda t: -aff[t]['tool_relation_score'])
    order_fb = sorted(aff, key=lambda t: -aff[t]['coaccess'])
    chosen = None
    for t in order:
        trial = {k: v for k, v in cur.items() if k not in (s, t)}; trial[t + '+' + s] = cur[t] + cur[s]
        if rule1(list(trial.values()), 'B')[0] and rule2(list(trial.values()))[0]:
            chosen = t; cur = trial; break
    report['rule4a'].append(dict(step='merge', service=s, status=status, affinity=aff,
                                 target_by_tool_score=order[0], target_by_coaccess=order_fb[0], merged_into=chosen))
report['MECH'] = {n: sorted(ns, key=NE.index) for n, ns in cur.items()}
json.dump(report, open('step2/step2_results.json', 'w'), indent=1)
print(json.dumps(report['rule1b'], indent=1)[:2500])
print('BASE', report['base_algorithm']); [print('  ', k, len(v)) for k, v in report['base'].items()]
for r in report['rule4a']: print(json.dumps(r, indent=1))
print('MECH', {k: len(v) for k, v in report['MECH'].items()})
