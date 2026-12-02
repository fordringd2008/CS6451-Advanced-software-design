# Service Cutter analysis v2 — decision rules v2

Folder layout
- `input/` — the model used (ERM with 39 fields; user representations scenario A_strict and B_saga)
- `sclib.py` — shared code: rules 1–2, port of Service Cutter's ServiceCutAnalyzer + semantic-proximity scorer (verified 68/68 against the tool), port of MicroValid's four tests
- `step1/` — 68 tool runs, rules 1–3 (`STEP1_RESULTS.md`)
- `MICROVALID_CROSSCHECK.md` — how the MicroValid port compares with earlier numbers
- `load.js` — the JSON loaded into the Service Cutter editor session (for reproducibility)
- `RULES_v2.md` — the rules as executed (rule 1b added after step 1, disclosed)
- `step2/` — rule 1b repair and rule 4a mechanical merge (`STEP2_RESULTS.md`)
- `step3/` — 81 merge candidates, rules 1–2, MicroValid rankings (`STEP3_RESULTS.md`)
- `step4_5/` — rule 6 decision and comparison with the implemented services (`STEP4_5_RESULTS.md`)
