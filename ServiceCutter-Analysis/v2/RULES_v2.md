# Decision rules v2 (+ rule 1b added after step 1)

Rule 0 — Input: scenario B (saga: BalanceAndLedger and OrderAggregate as separate aggregates; credentialsZone and pointsZone).
Scenario A is run as a control only.
Rule 1 — Hard constraints (per run): every aggregate inside one service; no service holds fields of two separated zones.
**Rule 1b — Repair (ADDED AFTER STEP 1, disclosed):** if a base result fails rule 1 because of at most ONE field, move that
field into the service that holds the rest of its zone (or aggregate). Then re-check rules 1–3. Applied to every algorithm.
Rule 2 — Largest service ≤ 19 of 39 fields.
Rule 3 — Deterministic (GN k = 3..6, each k a candidate) or modal result in ≥ 8 of 10 runs.
Rule 4a — Mechanical merge: a service with no use case that writes any of its fields AND no field in an aggregate or zone
is merged into the service with the highest affinity; affinity = Service Cutter's own relation score between the two
services (sum of prioritised Semantic Proximity scores, as in ServiceCutAnalyzer); fallback reported alongside =
use-case co-access (Σ over use cases |S∩uc|·|T∩uc|) + ERM relations. The merge must keep rules 1–2; else next-best target.
Repeat until no service qualifies.
Rule 4b — Enumerate every merge of the base into 6, 5 or 4 services (1 + 15 + 65 = 81), filter rules 1–2.
Rule 5 — MicroValid (MEAN): low coupling + granularity + entity cohesion + responsibility cohesion, services listed in a
fixed order (alphabetical by service name); supplementary: low-coupling min–max over all service orders.
Robustness: (i) sum without low coupling, (ii) Borda rank-sum over the four metrics.
"Strong support" = same winner in all three rankings; else "weak support".
Rule 6 — If the top two differ by < 1.0 in the main sum, or swap places in a robustness ranking, decide by
(a) data used in the same saga step stays together, then (b) data owned by the same team stays together.
