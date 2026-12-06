# Service Cutter and MicroValid: inputs, settings, results

Everything we gave Service Cutter, the settings we used, what it returned, and the scripts that turn those results into
the numbers in our CS6451 Part 2 report. Code version the report describes: branch `develop`, commit `d075276`
(2 Dec 2026 23:53 GMT, "update service cutter log and strategy log"); this folder was added on top of it.

## Tools and versions

| Tool | Version | Notes |
|---|---|---|
| Service Cutter | upstream github.com/ServiceCutter/ServiceCutter, project version 0.0.1-SNAPSHOT; Docker images `ghcr.io/servicecutter/engine`, `ghcr.io/servicecutter/editor` (tag latest, pulled 2 Dec 2026), `postgres:9.4` | Run under emulation on Apple Silicon, editor on port 8090 (`Tools/ServiceCutter-tool/`). Image digests were **not recorded**. |
| MicroValid | Python port in `scripts/sclib.py` of github.com/michelcojocaru/MasterProject | Checked against the original Java program on 4 Dec 2026 (commit `1a0fb49`), see `results/v2/microvalid_official/`. The source commit the port was based on was **not recorded**. See `config/MICROVALID_SETTINGS.md`. |
| Python | 3.10.12 | Scripts use only the standard library. |

All tool runs were made on 2 December 2026. Two rounds:
- **v1** (systems #1 `HotelLoyaltyMonolith` and #2 `HotelLoyaltyMonolith_withOwners`): first attempt, priorities varied by hand and by search. Used in the report only as Figure 2.1 ("not used as evidence").
- **v2** (systems #3 `HL_v2_ScenarioA_strict`, #4 `HL_v2_ScenarioB_saga`): default priorities and fixed decision rules. This is the evidence in Section 2.3.

## How to re-create the numbers

From this folder:

```bash
python3 scripts/verify_analyzer_68.py      # our analyser port vs the tool: 68/68 runs identical
python3 scripts/step1_rules123.py          # rules 1-3 on the 68 runs  -> results/v2/step1/step1_rules123.json
python3 scripts/step2_repair_and_merge.py  # rule 1b, rule 4a, 102.9 / 64.3  -> results/v2/step2/step2_results.json
python3 scripts/step3_enumerate_rank.py    # 81 merges, rules 1-2, MicroValid  -> results/v2/step3/step3_candidates.json
```

Each script overwrites its output file; on 3 Dec 2026 a re-run produced byte-identical files (no `git diff`).
The check with the official MicroValid program (4 Dec 2026) is in `results/v2/microvalid_official/`; its README says how to re-run it.
To repeat the tool runs themselves: start `Tools/ServiceCutter-tool/start-service-cutter.command`, import
`models/v2/1_erm.json` and one of the `2_userReps_*.json` files, keep the default priorities and run each algorithm
as listed in `config/PRIORITIES_AND_PARAMETERS.md`. Leung, Chinese Whispers and MCL are randomised, so single runs can differ from ours.

Code-level metrics (report Tables 5.1 "Code level", 5.2) are made outside this folder by `Tools/metrics/code_metrics.py`
(it imports `scripts/sclib.py`), and test results (Table 5.3) by `Tools/verify/verify-all.command`.

## Files

### models/

| File | Content | Tool | Date | Used for in the report |
|---|---|---|---|---|
| `models/v2/1_erm.json` | Entity model: 6 entities, 39 nanoentities (incl. FK fields such as Order.uid), 5 relations | Service Cutter import (system #3, #4) | 2 Dec 2026 | §2.3.1 "6 entities with 39 nanoentities", rule 2 limit 19 of 39 |
| `models/v2/2_userReps_A_strict.json` | Scenario A: 9 use cases, 1 aggregate (whole redemption), 2 security access groups, 2 shared owner groups, compatibilities | Service Cutter import (system #3) | 2 Dec 2026 | §2.3.1 scenario A (control) |
| `models/v2/2_userReps_B_saga.json` | Scenario B: 9 use cases, 2 aggregates (balance+ledger, order), 2 separated security zones, 2 security access groups, 2 shared owner groups, compatibilities | Service Cutter import (system #4) | 2 Dec 2026 | §2.3.1 scenario B, all of §2.3.2 |
| `models/v2/load.js` | The same three JSON documents as loaded into the editor session (`window.ERM`, `UR_A`, `UR_B`) | Browser session | 2 Dec 2026 | none (record of what was imported) |
| `models/v1/hotel_loyalty_1_model.json` | First entity model: 6 entities, 36 nanoentities, 5 relations | Service Cutter import (system #1, #2) | 2 Dec 2026 | Figure 2.1 |
| `models/v1/hotel_loyalty_2_user_representations.json` | First user representations: 11 use cases, 5 aggregates, 3 security access groups, 2 separated zones, compatibilities | Service Cutter import (system #1) | 2 Dec 2026 | none directly (v1 notes only) |
| `models/v1/hotel_loyalty_2_user_representations_with_owners.json` | As above plus 4 shared owner groups (one per team) | Service Cutter import (system #2) | 2 Dec 2026 | Figure 2.1, §6.2 "by tuning them we made Girvan-Newman return exactly our design" |
| Predefined services | **Not used** in any version (no `predefinedServices` in any file) | | | |
| Exported JSON of each tool run | **Not found**. The v2 results were read from the editor's REST responses and stored in compact form in `results/v2/step1/runs_raw.txt` instead. | | | |

### config/

| File | Content | Tool | Date | Used for in the report |
|---|---|---|---|---|
| `config/PRIORITIES_AND_PARAMETERS.md` | Priorities per system (v2: all default; v1: three profiles plus the tuned profile), algorithm parameters, number of runs | Service Cutter | 2 Dec 2026 | §2.3.2 "default priorities", Figure 2.1 caption "Shared Owner XL and three criteria set to IGNORE" |
| `config/RULES_v2.md` | Decision rules 0-6 as executed, rule 1b marked as added after step 1 | our rules | 2 Dec 2026 | Table 2.1 |
| `config/MICROVALID_SETTINGS.md` | Which MicroValid tests were ported, MEAN vs MEDIAN, service order | MicroValid port | 2-3 Dec 2026 | §5.1, Table 5.1, §6.2 |

### results/

| File | Content | Tool | Date | Used for in the report |
|---|---|---|---|---|
| `results/v2/step1/runs_raw.txt` | All 68 tool runs: one line per run with the partition (39 labels), use-case responsibility and relations as returned by the tool | Service Cutter | 2 Dec 2026 | §2.3.2 first paragraph; §6.1 "matched the tool in all 68 runs" |
| `results/v2/step1/step1_rules123.json` | Rules 1-3 applied to every algorithm and scenario | `scripts/step1_rules123.py` | 2 Dec 2026, re-run 3 Dec | §2.3.2 "Girvan-Newman (k = 3 to 6) kept one service of 23 to 29 fields", "Leung returned five different cuts in ten runs", "Chinese Whispers ... 8 of 10 runs", MCL "split the balance from its ledger"; §6.2 |
| `results/v2/step1/STEP1_RESULTS.md` | Readable summary of step 1 | | 2 Dec 2026 | same as above |
| `results/v2/step1/exploratory_security_constraint.txt` | Security Constraint XL/XXL check (40 runs) | Service Cutter | 2 Dec 2026 | §2.3.2 "Raising the Security Constraint to XL or XXL did not move it"; §6.2 |
| `results/v2/step2/step2_results.json` | Rule 1b repair of the Chinese Whispers result and rule 4a merge with affinities | `scripts/step2_repair_and_merge.py` | 2 Dec 2026, re-run 3 Dec | §2.3.2 "relation score 102.9 against 64.3 for Product" (stored as 102.86 and 64.29) |
| `results/v2/step2/STEP2_RESULTS.md` | Readable summary of step 2 | | 2 Dec 2026 | same |
| `results/v2/step3/step3_candidates.json` | All 81 merge candidates with rule 1-2 results and MicroValid scores (MEAN, MEDIAN, min-max coupling, Borda) | `scripts/step3_enumerate_rank.py` | 2 Dec 2026, re-run 3 Dec | §2.3.2 "Of all 81 possible merges, 63 pass rules 1 and 2", "four best MicroValid sums lie within 0.5"; Table 5.1 "Model level" (implemented design PPT4: 10.0, range 6.5-10.0; 2.8; 0.0; 6.3); §6.2 "6.5 to 10.0" |
| `results/v2/step3/STEP3_RESULTS.md` | Readable summary of step 3 | | 2 Dec 2026 | same |
| `results/v2/step4_5/STEP4_5_RESULTS.md` | Rule 6 decision and comparison with the implemented services | by hand from step 3 | 2 Dec 2026 | §2.3.2 last sentence (selected candidate), Table 2.2, §2.3.3 |
| `results/v2/MICROVALID_CROSSCHECK.md` | Why our port's scores differ from numbers we had before (duplicate-entity rule, balanced shortcut), and how they compare with the official program | MicroValid port; official MicroValid | 2 Dec 2026; official-program section added 6 Dec | §6.2 MicroValid paragraph; §5.1 |
| `results/v2/README_v2_original.md` | The original index of the v2 folder (paths refer to the old layout `ServiceCutter-Analysis/v2/`) | | 2 Dec 2026 | none |
| `results/v1/RESULTS.md` | v1 notes: inputs, priority profiles, runs R1-R7 with Rand index, priority search (sections 7.1-7.4) | Service Cutter | 2 Dec 2026 | Figure 2.1; §6.2 "by tuning them" |
| `results/v1/service_cutter_results.json` | Full nanoentity lists of v1 runs R1-R7 | Service Cutter | 2 Dec 2026 | none directly |
| v1 priority search log (about 1,500 runs) | **Not found** (ran in the browser, not saved) | | | Figure 2.1 is the only kept result |
| `results/v2/microvalid_official/` | Input, script and output of the official MicroValid program (commit `1a0fb49`) for the 63 step-3 candidates, and a CSV that compares them with the port | official MicroValid | 4 Dec 2026 | §2.3.2 last paragraph, §5.1 |

### scripts/

| File | Content | Tool | Used for in the report |
|---|---|---|---|
| `scripts/sclib.py` | Loads the v2 model; rules 1-2; port of Service Cutter's ServiceCutAnalyzer (use-case responsibility: read 0.25, write 1) and SemanticProximityCriterionScorer; `proximity()` = relation score between two services; port of the MicroValid tests | Python 3 | all §2.3.2 and Table 5.1 numbers |
| `scripts/verify_analyzer_68.py` | Recomputes responsibility and relations for the 68 runs and compares with the tool's output | Python 3 | §6.1 "matched the tool in all 68 runs" |
| `scripts/step1_rules123.py` | Step 1 | Python 3 | see results/v2/step1 |
| `scripts/step2_repair_and_merge.py` | Step 2, including the affinity table | Python 3 | see results/v2/step2 |
| `scripts/step3_enumerate_rank.py` | Step 3, enumeration of merges and MicroValid ranking | Python 3 | see results/v2/step3 |

**How 102.9 and 64.3 were computed.** They are not printed by the Service Cutter editor, because the repaired 6-service
cut (after rule 1b) was never a tool result. `step2_repair_and_merge.py` calls `sclib.proximity(PaymentMethod, target, 'B')`,
which repeats the tool's ServiceCutAnalyzer.getProximityScoreFor: for every pair of nanoentities (one in each service) it
adds the Semantic Proximity score (use cases writing both +10, reading both +3, one written and one read +3, ERM relation
+1; then scaled so that the pair score at the top-10% position becomes 10, capped at 10) multiplied by the priority M = 3. Sum for
PaymentMethod-Order = 102.86, PaymentMethod-Product = 64.29. That the port matches the tool is shown by `verify_analyzer_68.py`.

### screenshots/

| File | Content | Tool | Date | Used for in the report |
|---|---|---|---|---|
| `screenshots/v1/fig3_GN4_reproduces_our_4_services.jpg` | Girvan-Newman, 4 services, tuned priorities, system #2 | Service Cutter editor | 2 Dec 2026 | **Figure 2.1** |
| `screenshots/v1/fig3b_tuned_priorities_panel.png` | Same run with the priority panel visible (copy of `Tools/ServiceCutter-tool/Service_Cutter_Parameters.png`) | Service Cutter editor | 2 Dec 2026 | Figure 2.1 caption (priorities) |
| `screenshots/v1/fig1_GN4_default_priorities.jpg` | v1 run R2 (Girvan-Newman, default, 4) | Service Cutter editor | 2 Dec 2026 | none |
| `screenshots/v1/fig2_GN5_aggregates_first.jpg` | v1 run R5 (Girvan-Newman, aggregates-first, 5) | Service Cutter editor | 2 Dec 2026 | none |
| `screenshots/v2/fig4_CW_scenarioB_default_graph.png` | Chinese Whispers, scenario B, default priorities (modal result) | Service Cutter editor | 2 Dec 2026 | proposed replacement for Figure 2.1, not yet in the report |
| `screenshots/v2/fig4_CW_scenarioB_default_fullpage.jpg` | Same, whole page with priorities | Service Cutter editor | 2 Dec 2026 | same |
| `screenshots/v2/README.md` | Notes on the two v2 screenshots | | 2 Dec 2026 | |
| MicroValid screenshots | **None**: the port has no screen, and the official program was called through its REST API (see `results/v2/microvalid_official/`) | | | |

## Open points (not guessed)

- Docker image digests of the Service Cutter version used were not recorded.
- The MicroValid source commit the port was based on was not recorded.
- The v1 priority search (about 1,500 runs) and nine of the ten v1 Leung runs were not saved; v1 numbers in `results/v1/RESULTS.md` cannot be fully re-created from files.
- The individual XXL Chinese Whispers partitions of the exploratory check were not saved, only the summary.
- `results/v2/step4_5/STEP4_5_RESULTS.md` was written by hand from the step 3 table; it has no script.
- No passwords, tokens or personal data are in this folder. The word "password" appears only as the field name `User.password`.
