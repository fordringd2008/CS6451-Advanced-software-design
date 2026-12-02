# Step 1 — four algorithms, scenarios A and B, rules 1–3

Run: 2 Dec 2026, Service Cutter (Docker, localhost:8090), systems #3 `HL_v2_ScenarioA_strict` and #4 `HL_v2_ScenarioB_saga`
imported from `input/` (no import warnings). Default editor priorities: cohesiveness and constraint criteria M (3),
compatibility criteria XS (0.5). Default algorithm parameters (leungM 0.1, leungDelta 0.55, mclExpansion 2, mclPower 2, cwNodeWeighting 0).
68 runs: per scenario GN k=3,4,5,6 (deterministic) + Leung, Chinese Whispers, MCL ×10.
Raw results: `runs_raw.txt` (one line per run: field→service labels, use-case responsibility, relations as returned by the tool).
Script: `step1_rules123.py` → `step1_rules123.json`.

Check of our relation code: `sclib.py` re-computes use-case responsibility and service relations exactly as
Service Cutter's ServiceCutAnalyzer does. For all 68 runs it reproduces the tool's own output with 0 differences.

## Scenario B (used for selection)

| Algorithm | Runs passing rule 1 | Runs passing rule 2 | Distinct results / modal count | Modal result | Verdict |
|---|---|---|---|---|---|
| Girvan-Newman k=3 | 0/1 | 0/1 | 1 / 1 | 3 services, max 29 | **fail rule 1**: credentials and points zone in one service |
| Girvan-Newman k=4 | 1/1 | 0/1 | 1 / 1 | 4 services, max 26 | **fail rule 2** |
| Girvan-Newman k=5 | 1/1 | 0/1 | 1 / 1 | 5 services, max 23 | **fail rule 2** |
| Girvan-Newman k=6 | 1/1 | 0/1 | 1 / 1 | tool returned 5 services, max 23 | **fail rule 2** |
| Leung | 3/10 | 0/10 | 5 / 3 | 2 services, max 31 | **fail rule 1** (and rules 2, 3) |
| Chinese Whispers | **0/10** | 10/10 | 2 / **8** | 6 services, max 8 | **fail rule 1**: `User.level` (pointsZone) sits with `User.password/role/status` (credentialsZone) |
| Markov (MCL) | 0/10 | 10/10 | 1 / 10 | 5 services, max 13 | **fail rule 1**: BalanceAndLedger split; whole User in one service |

Chinese Whispers modal result (8/10 runs, runs 1–5, 8–10):
Order | PointsRule | PointsTransaction + User.current_point | PaymentMethod | User (uid, name, password, status, role, register_time, **level**) | Product.
The other 2 runs: the same, but Order is merged with PointsTransaction + User.current_point.

**No algorithm passes rules 1–3 in scenario B.** The only violation in the CW result is one field, `User.level`.
Because rule 4 only merges services, no merge of the CW result can move `User.level` away from the credentials,
so the CW result cannot be repaired by rule 4 either.

## Scenario A (control only)

| Algorithm | Rule 1 runs | Rule 2 runs | Distinct / modal | Verdict |
|---|---|---|---|---|
| GN k=3,4,5,6 | pass | fail (max 29, 26, 23, 20) | deterministic | fail rule 2 |
| Leung | 7/10 | 2/10 | 7 / 3 | fail rule 2 (modal: 2 services, max 31) |
| Chinese Whispers | 10/10 | 5/10 | 4 / 5 | fail rule 3 (modal only 5/10) |
| MCL | 0/10 | 0/10 | 1 / 10 | fail rule 1 (RedeemTransaction split) |

(Scenario A has no separated security zones, so rule 1 there only checks its RedeemTransaction aggregate.)

## Exploratory check (not part of rules v2)
Raising Security Constraint to XL or XXL (scenario B, 40 runs of CW and MCL) never moves `User.level` out of the
credentials service: see `exploratory_security_constraint.txt`. The pull comes from Identity & Lifecycle Commonality
(level is a User field) and from the use cases that read level together with status/name (UC1b, UC5).
