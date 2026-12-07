# Step 3 — rule 4b (all merges) and rule 5 (MicroValid ranking)

> The MicroValid scores in this file come from our Python port. For the scores of the official program (4 Dec 2026), see `../microvalid_official/`.

Base CW6R (step 2). Every way of merging its 6 services into 6, 5 or 4 services: **81 candidates**;
rule 1 removes 11 (all put Account and Balance in one service, joining the two security zones), rule 2 removes 7 (largest service 21–23 fields); **63 remain**.
Scores: MicroValid port (`sclib.py`), MEAN, services in alphabetical order; low coupling also given as the range over all service orders.
Script `step3_enumerate_rank.py`, full table `step3_candidates.json`.

## Top 12 by the main ranking
| # main | Candidate | Svcs | Low coupling (order range) | Gran. | Entity | Resp. | Sum | Sum w/o coupling (rank) | Borda (rank) |
|---|---|---|---|---|---|---|---|---|---|
| 1 | Account+PaymentMethod | Balance | Order+PointsRule | Product | 4 | 10.0 (6.5–10.0) | 3.0 | 0.0 | 8.1 | 21.1 | 11.1 (4) | 62.0 (1) |
| 2 | Account | Balance | Order+PointsRule | PaymentMethod+Product | 4 | 10.0 (6.5–10.0) | 2.9 | 0.0 | 8.1 | 21.0 | 11.0 (5) | 73.0 (3) |
| 3 | Account | Balance+PaymentMethod | Order+PointsRule | Product | 4 | 10.0 (6.5–10.0) | 2.9 | 0.0 | 8.1 | 21.0 | 11.0 (6) | 73.0 (4) |
| 4 | Account | Balance | Order+PaymentMethod+PointsRule | Product | 4 | 10.0 (6.5–10.0) | 2.5 | 0.0 | 8.1 | 20.6 | 10.6 (7) | 88.0 (13) |
| 5 | Account+PaymentMethod | Balance+PointsRule | Order | Product | 4 | 10.0 (6.5–10.0) | 3.1 | 0.0 | 6.3 | 19.4 | 9.4 (11) | 67.0 (2) |
| 6 | Account | Balance+PointsRule | Order | PaymentMethod+Product | 4 | 10.0 (6.5–10.0) | 3.0 | 0.0 | 6.3 | 19.3 | 9.3 (13) | 75.0 (5) |
| 7 | Account+PointsRule | Balance | Order | PaymentMethod+Product | 4 | 10.0 (6.5–10.0) | 3.0 | 0.0 | 6.3 | 19.3 | 9.3 (14) | 75.0 (6) |
| 8 | Account+PointsRule | Balance+PaymentMethod | Order | Product | 4 | 10.0 (6.5–10.0) | 3.0 | 0.0 | 6.3 | 19.3 | 9.3 (16) | 75.0 (7) |
| 9 | Account+PaymentMethod+PointsRule | Balance | Order | Product | 4 | 10.0 (6.5–10.0) | 2.9 | 0.0 | 6.3 | 19.2 | 9.2 (19) | 86.0 (8) |
| 10 | Account+PointsRule | Balance | Order+PaymentMethod | Product | 4 | 10.0 (6.5–10.0) | 2.9 | 0.0 | 6.3 | 19.2 | 9.2 (20) | 86.0 (9) |
| 11 | Account | Balance+PointsRule | Order+PaymentMethod | Product | 4 | 10.0 (6.5–10.0) | 2.8 | 0.0 | 6.3 | 19.1 | 9.1 (22) | 93.5 (15) |
| 12 | Account | Balance+PaymentMethod+PointsRule | Order | Product | 4 | 10.0 (6.5–10.0) | 2.7 | 0.0 | 6.3 | 19.0 | 9.0 (23) | 97.5 (18) |

## Named candidates
| Candidate | | Low coupling | Gran. | Resp. | Sum | Rank main / w/o coupling / Borda |
|---|---|---|---|---|---|---|
| MECH | Account | Balance | Order+PaymentMethod | PointsRule | Product | 3.7 (3.7–3.7) | 2.5 | 5.8 | 12.0 | 27 / 28 / 28 |
| PPT4 (implemented) | Account | Balance+PointsRule | Order+PaymentMethod | Product | 10.0 (6.5–10.0) | 2.8 | 6.3 | 19.1 | 11 / 22 / 15 |
| ALT4 | Account | Balance+PointsRule | Order | PaymentMethod+Product | 10.0 (6.5–10.0) | 3.0 | 6.3 | 19.3 | 6 / 13 / 5 |
| CW6R (base) | Account | Balance | Order | PaymentMethod | PointsRule | Product | 1.3 (1.3–1.3) | 3.5 | 5.8 | 10.6 | 41 / 18 / 24 |

## Observations
1. Main and Borda rankings have the same winner (Account+PaymentMethod | Balance | Order+PointsRule | Product, 21.1),
   but the ranking without low coupling has another winner, and the main top two differ by only 0.1 → **rule 6 applies**.
2. Every 4-service candidate in the top 12 gets low coupling 10.0 from MicroValid's "balanced" shortcut; in other
   service orders the same candidates score 6.5. The main sum is therefore partly an artefact of listing order.
3. Entity cohesion is 0 for all 63 candidates (User is always split, MicroValid scores split entities 0), so it never ranks.
4. Responsibility cohesion only rewards an even number of use cases per service. Putting PointsRule with Order gives
   counts 2/2/2/3 (score 8.1); putting it with Balance gives 2/3/1/3 (6.3). Nothing in the metric reflects which data belong together.
5. The MEDIAN variant is unusable here: when the median of a count vector is 0 the CV becomes infinite (one candidate scores ∞).
6. PPT4 (the implemented design) ranks 11th / 22nd / 15th; MECH ranks 27th; the base CW6R 41st.
