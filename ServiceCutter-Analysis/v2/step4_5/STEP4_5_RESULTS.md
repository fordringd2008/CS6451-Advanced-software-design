# Steps 4–5 — rule 6 and comparison with the implemented code

## Rule 6
Tie set = candidates within 1.0 of the best main score:

| Candidate | Sum | Where PaymentMethod sits | 6(a) same saga step together? |
|---|---|---|---|
| Account+PaymentMethod | Balance | Order+PointsRule | Product | 21.1 | Account+PaymentMethod | no |
| Account | Balance | Order+PointsRule | PaymentMethod+Product | 21.0 | PaymentMethod+Product | no |
| Account | Balance+PaymentMethod | Order+PointsRule | Product | 21.0 | Balance+PaymentMethod | no |
| Account | Balance | Order+PaymentMethod+PointsRule | Product | 20.6 | Order+PaymentMethod+PointsRule | yes |

Saga steps (RedemptionSaga): validation (product, payment method, points account) → T1 create order → T2 reserve stock →
T3 deduct points + ledger → T4 charge cash/voucher by payment method → T5 mark order paid. PaymentMethod is read in the
validation and T4 steps, which the orchestrator runs together with the order steps (T1, T5), so 6(a) keeps PaymentMethod with Order.
Only one candidate in the tie set does that. 6(b) (same owner group together) changes nothing: the input's owner groups are
productManager (Product) and ruleManager (PointsRule), and no candidate in the tie set splits either.

**Selected by rules v2 + 1b: Account | Balance | Order+PaymentMethod+PointsRule | Product** (sum 20.6; low coupling 10.0, range 6.5–10.0;
granularity 2.5; entity 0; responsibility 8.1). Rank 4 main.

## Comparison with the implemented microservices (PPT4)

| | Selected (rules) | Implemented (PPT4) |
|---|---|---|
| Identity / Account | uid, name, password, status, role, register_time | same |
| Points / Balance | level, current_point, PointsTransaction | same **+ PointsRule** |
| Catalog / Product | Product | same |
| Redemption / Order | Order, PaymentMethod **+ PointsRule** | Order, PaymentMethod |
| UC4 manage rules owned by | Order service | Points service |
| Rules 1–2 | pass | pass |
| MicroValid sum (main / w/o coupling / Borda rank) | 20.6 (4 / 7 / 13) | 19.1 (11 / 22 / 15) |
| Redemption saga crosses | 3 services | 3 services |
| Manual points adjustment (UC5) | 1 service | 1 service |

The two differ in **one placement only: PointsRule**. The rules put it with Order because that evens out the number
of use cases per service (responsibility cohesion 8.1 vs 6.3). Nothing in the input links PointsRule to any other data:
no use case reads rules together with balances or orders, and the ruleManager owner group contains PointsRule alone.
So neither the tool nor the metrics have information about where PointsRule belongs; the placement is decided by a
counting effect, not by a design reason.

## What this means
- The rules (with the disclosed repair 1b) reproduce 3 of the 4 implemented services exactly and the 4th up to one entity.
- They do not reproduce PPT4. Keeping PPT4 requires a stated deviation for PointsRule (rules decide the balance of use
  cases; the team decides that the points team owns the earning rules). That ownership fact is not in the input; adding it
  now would be a post-hoc change and must be reported as such.
- MicroValid is a weak judge here: one metric is always 0, one depends on service order, the median variant breaks, and
  the main differences come from even use-case counts.
