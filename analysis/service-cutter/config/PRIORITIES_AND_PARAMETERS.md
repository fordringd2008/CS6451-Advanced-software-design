# Service Cutter priorities and algorithm parameters

All runs: Service Cutter in Docker on the team's Mac (editor at http://localhost:8090), 2 December 2026.
Priority scale used by the tool: IGNORE 0, XS 0.5, S 1, M 3, L 5, XL 8, XXL 13.
Tool default ("all default" below): cohesiveness and constraint criteria = M, compatibility criteria = XS.

## Priorities

### Rules v2 analysis (the one the report uses as evidence, Section 2.3.2)

| System | Priorities |
|---|---|
| #3 `HL_v2_ScenarioA_strict` (control) | All default |
| #4 `HL_v2_ScenarioB_saga` | All default |
| #4, exploratory check only (not part of the rules) | Security Constraint raised to XL, then to XXL; everything else default |

Default values in full:

| Group | Criterion | Priority |
|---|---|---|
| Cohesiveness | Identity & Lifecycle Commonality | M |
| Cohesiveness | Semantic Proximity | M |
| Cohesiveness | Shared Owner | M |
| Cohesiveness | Latency | M |
| Cohesiveness | Security Contextuality | M |
| Compatibility | Structural Volatility | XS |
| Compatibility | Consistency Criticality | XS |
| Compatibility | Availability Criticality | XS |
| Compatibility | Content Volatility | XS |
| Compatibility | Storage Similarity | XS |
| Compatibility | Security Criticality | XS |
| Constraints | Consistency Constraint | M |
| Constraints | Predefined Service Constraint | M |
| Constraints | Security Constraint | M |

### First attempt (v1, systems #1 and #2; report Figure 2.1, "not used as evidence")

| Profile | Changes from default |
|---|---|
| Default | none |
| Aggregates-first | Consistency Constraint XXL, Security Constraint XL, Security Contextuality L, Semantic Proximity S, Latency XS |
| No semantic proximity | Consistency Constraint XXL, Security Constraint XL, Security Contextuality L, Semantic Proximity IGNORE, Latency IGNORE |
| Tuned to our design (system #2 only, Figure 2.1) | Semantic Proximity IGNORE, Latency IGNORE, Security Contextuality IGNORE, Shared Owner XL; all others default (see `screenshots/v1/fig3b_tuned_priorities_panel.png`) |

The tuned profile was found by an automatic coordinate search (about 1,500 tool runs, 12 criteria x 7 levels, 6 start points).
The search script and its per-run log were **not found** (the search ran in the browser session and was not saved).

## Algorithms and parameters

| Algorithm | Parameters | Runs (rules v2) |
|---|---|---|
| Girvan-Newman | numberOfClusters k = 3, 4, 5, 6 | 1 per k and scenario (deterministic) |
| Leung | leungM 0.1, leungDelta 0.55 (tool default) | 10 per scenario |
| Chinese Whispers | cwNodeWeighting 0 (tool default) | 10 per scenario |
| Markov (MCL) | mclExpansionOperations 2, mclPowerCoefficient 2 (tool default) | 10 per scenario |

Total: 2 scenarios x (4 + 10 + 10 + 10) = 68 runs. Every run's result is in `results/v2/step1/runs_raw.txt`.
Exploratory Security Constraint check: Chinese Whispers and MCL, 10 runs each at XL and at XXL (40 runs), see
`results/v2/step1/exploratory_security_constraint.txt`. The individual XXL Chinese Whispers partitions were **not saved**
(only the summary line "6 further distinct partitions, all with fields 0-6 in one service").

Per-run results summarised:

| Scenario B | Distinct results in 10 runs | Modal result |
|---|---|---|
| Leung | 5 | 2 services (3 of 10 runs) |
| Chinese Whispers | 2 | 6 services (8 of 10 runs) |
| Markov (MCL) | 1 | 5 services (10 of 10 runs) |

v1 runs: Girvan-Newman k = 3, 4, 6 (default), k = 4, 5 (aggregates-first), k = 4 (no semantic proximity); Leung 10 runs,
default priorities, 9 different cuts. Only the best Leung cut (R7) was recorded; the other 9 v1 Leung results were **not saved**.
