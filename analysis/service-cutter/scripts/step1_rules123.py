import json, sys
import os, sys; os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'results', 'v2')); sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from sclib import *
from collections import Counter
runs=[parse_line(l) for l in open('step1/runs_raw.txt') if not l.startswith('#')]
ALG={'G':'Girvan-Newman','L':'Leung','C':'Chinese Whispers','M':'Markov (MCL)'}
out=[]; summary=[]
for scen in 'AB':
    groups={}
    for r in runs:
        if r['scen']!=scen: continue
        key=(r['alg'][0], r['alg'][1:] or None)
        groups.setdefault(key,[]).append(r)
    for (a,k),rs in groups.items():
        per=[]
        for r in rs:
            svcs=[ns for _,ns in services_from_part(r['part'])]
            ok1,why=rule1(svcs,scen); ok2,mx=rule2(svcs)
            per.append(dict(run=r['run'],n=len(svcs),maxsize=mx,r1=ok1,why=why,r2=ok2,canon=canon(r['part']),part=r['part']))
        cnt=Counter(p['canon'] for p in per); mode,modecount=cnt.most_common(1)[0]
        modal=[p for p in per if p['canon']==mode][0]
        det = a=='G'
        r3 = True if det else modecount>=8
        verdict = ('pass' if (modal['r1'] and modal['r2'] and r3) else 'fail')
        first_fail = None if verdict=='pass' else ('rule 1' if not modal['r1'] else ('rule 2' if not modal['r2'] else 'rule 3'))
        row=dict(scenario=scen, algorithm=ALG[a]+(f' k={k}' if k else ''), runs=len(per),
                 rule1_pass_runs=sum(p['r1'] for p in per), rule2_pass_runs=sum(p['r2'] for p in per),
                 distinct_results=len(cnt), modal_count=modecount, modal_services=modal['n'], modal_max_fields=modal['maxsize'],
                 modal_rule1=modal['r1'], modal_rule1_reasons=modal['why'], modal_rule2=modal['r2'], rule3=r3,
                 verdict=verdict, eliminated_by=first_fail,
                 modal_partition=[name_service(ns) for _,ns in services_from_part(modal['part'])], modal_part_string=modal['part'])
        summary.append(row)
json.dump(summary, open('step1/step1_rules123.json','w'), indent=1)
for s in summary:
    print(f"{s['scenario']} {s['algorithm']:22} runs={s['runs']:2} r1ok={s['rule1_pass_runs']:2} r2ok={s['rule2_pass_runs']:2} distinct={s['distinct_results']:2} mode={s['modal_count']:2}x n={s['modal_services']} max={s['modal_max_fields']:2} -> {s['verdict']} {s['eliminated_by'] or ''}")
    if s['modal_rule1_reasons']: print('      r1:', '; '.join(s['modal_rule1_reasons']))
    print('      modal:', ' | '.join(s['modal_partition']))
