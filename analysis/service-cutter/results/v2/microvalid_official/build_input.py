"""Builds input_candidates.json for the official MicroValid run.

It takes the 63 candidates of step 3 that pass rules 1 and 2 (scenario B), and for each one computes the use-case
owners and the relations between services with the analyser port in scripts/sclib.py (the same inputs our port uses).
Run from analysis/service-cutter:  python3 results/v2/microvalid_official/build_input.py
"""
import json, os, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "..", "scripts"))
from sclib import NE, UCS, responsibility, relations

rows = json.load(open(os.path.join(HERE, "..", "step3", "step3_candidates.json")))
rows = rows["all"] if isinstance(rows, dict) else rows
base = json.load(open(os.path.join(HERE, "..", "step2", "step2_results.json")))["base"]
idx = {n: i for i, n in enumerate(NE)}
dirs = {"OUTGOING": "O", "INCOMING": "I", "BIDIRECTIONAL": "B"}
C = []
for r in rows:
    if not (r.get("rule1") and r.get("rule2")):
        continue
    groups = r["name"].split(" | ")
    svcs = [sum((base[n] for n in g.split("+")), []) for g in groups]
    resp = responsibility(svcs, "B")
    rels = relations(svcs, "B", resp)
    C.append({"name": r["name"],
              "svc": [[idx[n] for n in s] for s in svcs],
              "resp": [resp.get(uc) for uc in UCS],
              "rel": [[a, b, dirs[d], [idx[n] for n in sh]] for a, b, d, sh in rels]})
json.dump({"NE": NE, "UCS": UCS, "C": C}, open(os.path.join(HERE, "input_candidates.json"), "w"), separators=(",", ":"))
print(len(C), "candidates written")
