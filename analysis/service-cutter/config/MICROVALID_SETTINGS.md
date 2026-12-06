# MicroValid settings

At first we did **not** run the original MicroValid program (github.com/michelcojocaru/MasterProject, Java).
We ported its tests to Python (`scripts/sclib.py`, function `microvalid`) from the published source, so they could be
applied to Service Cutter partitions and, later, to the implemented code. The exact commit of the MicroValid source we
read was **not recorded**.

On 4 Dec 2026 we also ran the original program (branch `master`, commit `1a0fb49`) on the 63 step-3 candidates;
see `results/v2/microvalid_official/`. Low coupling and granularity match the port for all 63 candidates. Entity cohesion
and responsibility cohesion differ, as noted in the table below.

Ported tests and how the port follows the original code:

| Report name | MicroValid test | Counted per service |
|---|---|---|
| Low coupling | DEPENDENCIES_COMPOSITION_TEST | outward dependencies (Service Cutter relations, or calls in the code) |
| Granularity | NANOENTITIES_COMPOSITION_TEST | nanoentities (model) or table columns (code), divided by the largest count |
| Entity cohesion | ENTITIES_COMPOSITION_TEST | entities (model) or tables (code), divided by the largest count; 0 if an entity is in two services (the original source has this check, but a coding error stops it from running, so the original program does not give 0) |
| Responsibility cohesion | RESPONSIBILITIES_COMPOSITION_TEST | use cases; services without a use case are left out (the original program counts them as 0; this differs for 26 of the 63 candidates) |
| Cycles (code level only) | SCC test | strongly connected components / number of services x 10 |

Each score = |CV - 1| x 10, rounded to one decimal (half-even). Kept from the original code on purpose:
- the standard deviation adds the values into a Java `int` (truncation after each addition);
- low coupling returns 10.0 directly when the counts are "balanced" (at most one service with 0, at most one change
  between neighbouring services in the list order).

Settings used:

| Setting | Value |
|---|---|
| Average | **MEAN** for every reported score. MEDIAN was also computed (`median_total` in `results/v2/step3/step3_candidates.json`) but not used, because it gives infinity when the median count is 0. |
| Service order | Alphabetical by service name (rule 5). Low coupling is also given as min-max over all service orders (`coupling_min`, `coupling_max`). |
| Ranking | Sum of the four scores; robustness checks: sum without low coupling, Borda rank-sum (see `config/RULES_v2.md`). |
| Code level (report Table 5.1, "Code level" columns) | Same port, called from `Tools/metrics/code_metrics.py`; services in the order identity, points, catalog, redemption; "exact CV" column uses a normal floating-point standard deviation. |
