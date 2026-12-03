"""Checks the Python port of Service Cutter's ServiceCutAnalyzer (sclib.py) against the tool's own output.

For every run in results/v2/step1/runs_raw.txt (68 runs, copied from the Service Cutter editor on 2 Dec 2026)
it recomputes, from the partition alone,
  - the use-case responsibility (which service owns each of the 9 use cases), and
  - the service relations (pairs of services, direction, number of shared nanoentities),
and compares them with the values the tool returned for that run.

Run from analysis/service-cutter:  python3 scripts/verify_analyzer_68.py
"""
import os, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from sclib import parse_line, services_from_part, responsibility, relations, UCS  # noqa: E402

RAW = os.path.join(os.path.dirname(HERE), "results", "v2", "step1", "runs_raw.txt")
DIR = {"OUTGOING": "O", "INCOMING": "I", "BIDIRECTIONAL": "B"}

ok = bad = 0
for line in open(RAW):
    if line.startswith("#") or not line.strip():
        continue
    r = parse_line(line)
    svcs = services_from_part(r["part"])
    labels = [lab for lab, _ in svcs]
    nes = [ns for _, ns in svcs]
    resp = responsibility(nes, r["scen"])
    resp_str = "".join(labels[resp[u]] if resp[u] is not None else "-" for u in UCS)
    rels = relations(nes, r["scen"], resp)
    rel_str = ",".join(f"{labels[a]}{labels[b]}{DIR[d]}{len(shared)}" for a, b, d, shared in rels) or "-"
    same = resp_str == r["resp"] and sorted(rel_str.split(",")) == sorted(r["rel"].split(","))
    if same:
        ok += 1
    else:
        bad += 1
        print(f"DIFF {r['scen']} {r['alg']} run {r['run']}: resp {resp_str} vs {r['resp']}; rel {rel_str} vs {r['rel']}")
print(f"{ok}/{ok + bad} runs reproduce the tool's responsibility and relations exactly")
sys.exit(1 if bad else 0)
