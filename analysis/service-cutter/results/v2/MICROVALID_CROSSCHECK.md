# MicroValid port: cross-check with the numbers reported earlier

Source: MicroValid (Cojocaru et al., 2019), github.com/michelcojocaru/MasterProject, classes
CouplingChecker, GranularityChecker, CohesionChecker, MathOperations, Operations. `sclib.microvalid()` ports the four tests
used in rule 5, including the original code's behaviour:
- low coupling = DEPENDENCIES_COMPOSITION_TEST on outward dependency counts; **returns 10.0 directly when the counts are
  "balanced"** (at most one service with 0 outward and at most one change between *neighbouring* services in the input order);
- granularity = NANOENTITIES_COMPOSITION_TEST; entity cohesion = ENTITIES_COMPOSITION_TEST; responsibility cohesion =
  RESPONSIBILITIES_COMPOSITION_TEST; each = |CV − 1| × 10 on normalised counts;
- the std-dev sums values into a Java `int` (truncation), scores are rounded to one decimal.

| Candidate | Source | Low coupling | Granularity | Entity cohesion | Responsibility cohesion |
|---|---|---|---|---|---|
| CW6 | earlier numbers | 0.2 | 3.5 | 2.2 | 3.6 |
| CW6 | this port (MEAN) | 0.2 | 3.5 | **0.0** (2.2 without duplicate rule) | **5.8** |
| PPT4 | earlier numbers | 10.0 | 2.8 | 2.6 | 6.3 |
| PPT4 | this port (MEAN) | 10.0 | 2.8 | **0.0** (2.6 without duplicate rule) | 6.3 |

Three differences from the earlier numbers:
1. **Entity cohesion:** MicroValid sets the score to 0 when an entity appears in more than one service. Every candidate that
   splits `User` (which rule 1 requires in scenario B) therefore scores 0. The earlier 2.2 / 2.6 skipped that rule.
2. **Responsibility cohesion of CW6:** 3.6 is obtained only if the service without any use case (PaymentMethod) is counted
   as 0. Service Cutter's output lists only services that own a use case, and MicroValid iterates that list, so the
   faithful value is 5.8.
3. **Low coupling 10.0 of PPT4 is the "balanced" shortcut**, not a computed CV: outward counts [1, 3, 3, 3]. With the same
   counts in another service order, e.g. [3, 1, 3, 3], the shortcut does not fire and the score is 6.5.
   The score therefore depends on the order in which services are listed.
