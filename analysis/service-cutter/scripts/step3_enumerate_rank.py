import sys, json, itertools
import os, sys; os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'results', 'v2')); sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from sclib import *
R2 = json.load(open('step2/step2_results.json'))
base = R2['base']; names = sorted(base)
def set_partitions(items):
    if not items: yield []; return
    first, rest = items[0], items[1:]
    for p in set_partitions(rest):
        for i in range(len(p)): yield p[:i] + [[first] + p[i]] + p[i+1:]
        yield [[first]] + p
rows = []
for p in set_partitions(names):
    if len(p) < 4: continue
    svc = {'+'.join(sorted(g)): sum((base[n] for n in sorted(g)), []) for g in p}
    order = sorted(svc)                       # rule 5: fixed alphabetical order
    svcs = [svc[n] for n in order]
    ok1, why = rule1(svcs, 'B'); ok2, mx = rule2(svcs)
    row = dict(name=' | '.join(order), n=len(order), rule1=ok1, rule2=ok2, max_fields=mx)
    if ok1 and ok2:
        resp = responsibility(svcs, 'B'); rels = relations(svcs, 'B', resp)
        m = microvalid(svcs, rels, resp, 'MEAN')
        cs = [m['coupling']]
        for perm in itertools.permutations(range(len(svcs))):
            cs.append(microvalid(svcs, rels, resp, 'MEAN', order=list(perm))['coupling'])
        md = microvalid(svcs, rels, resp, 'MEDIAN')
        row.update(coupling=m['coupling'], granularity=m['granularity'], entity=m['entity'], responsibility=m['responsibility'],
                   total=round(m['coupling'] + m['granularity'] + m['entity'] + m['responsibility'], 1),
                   total_no_coupling=round(m['granularity'] + m['entity'] + m['responsibility'], 1),
                   coupling_min=min(cs), coupling_max=max(cs), outward=m['outward'],
                   median_total=round(md['coupling'] + md['granularity'] + md['entity'] + md['responsibility'], 1),
                   uc_owner={uc: order[i] for uc, i in resp.items()},
                   redeem_services=len({order[i] for i, ns in enumerate(svcs) if set(ns) & (set(next(u for u in UR['B']['useCases'] if u['name']=='UC3c Redeem')['nanoentitiesWritten']))}),
                   addpoints_services=len({order[i] for i, ns in enumerate(svcs) if set(ns) & set(next(u for u in UR['B']['useCases'] if u['name']=='UC5 AddPointsManually')['nanoentitiesWritten'])}))
    rows.append(row)
valid = [r for r in rows if r['rule1'] and r['rule2']]
# Borda: rank per metric (higher better, average ranks for ties), sum of ranks (lower better)
def ranks(key):
    vals = sorted(valid, key=lambda r: -r[key]); out = {}
    for v in set(r[key] for r in valid):
        pos = [i + 1 for i, r in enumerate(vals) if r[key] == v]; 
        for r in valid:
            if r[key] == v: out[r['name']] = sum(pos) / len(pos)
    return out
rk = {k: ranks(k) for k in ('coupling', 'granularity', 'entity', 'responsibility')}
for r in valid: r['borda'] = sum(rk[k][r['name']] for k in rk)
json.dump(dict(base=R2['base'], all=rows), open('step3/step3_candidates.json', 'w'), indent=1)
print('candidates', len(rows), 'pass rules 1-2:', len(valid), ' fail r1:', sum(not r['rule1'] for r in rows), ' fail r2:', sum(r['rule1'] and not r['rule2'] for r in rows))
def show(title, key, rev):
    print('\n==', title)
    for i, r in enumerate(sorted(valid, key=lambda r: (r[key] if not rev else -r[key]))[:8], 1):
        print(f"{i:2}. {r['name']:62} n={r['n']} C={r['coupling']:4} [{r['coupling_min']}-{r['coupling_max']}] G={r['granularity']:3} E={r['entity']:3} R={r['responsibility']:3} sum={r['total']:4} noC={r['total_no_coupling']:4} borda={r['borda']:5}")
show('main: total', 'total', True); show('robust i: total without coupling', 'total_no_coupling', True); show('robust ii: Borda (low=best)', 'borda', False)
for tag, nm in [('MECH', 'Account | Balance | Order+PaymentMethod | PointsRule | Product'), ('PPT4', 'Account | Balance+PointsRule | Order+PaymentMethod | Product'), ('ALT4', 'Account | Balance+PointsRule | Order | PaymentMethod+Product'), ('CW6R', 'Account | Balance | Order | PaymentMethod | PointsRule | Product')]:
    r = next(x for x in rows if x['name'] == nm)
    pos = lambda key, rev: sorted(valid, key=lambda x: (-x[key] if rev else x[key])).index(r) + 1 if r in valid else None
    print(f"{tag}: {nm}  valid={r in valid}  rank main={pos('total',True)} noC={pos('total_no_coupling',True)} borda={pos('borda',False)}  " + (f"C={r['coupling']} [{r['coupling_min']}-{r['coupling_max']}] G={r['granularity']} E={r['entity']} R={r['responsibility']} sum={r['total']} redeem_svcs={r['redeem_services']} add_svcs={r['addpoints_services']}" if r in valid else str(r)))
