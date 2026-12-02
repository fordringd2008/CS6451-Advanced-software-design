# Service Cutter run on the hotel-loyalty monolith — working notes

Run date: 2 Dec 2026. Tool: Service Cutter (Docker images, editor at http://localhost:8090, see `Tools/ServiceCutter-tool`).
System imported as `#1 HotelLoyaltyMonolith`. These are data notes for the report, not report text.

## 1. Inputs (folder `input/`)

| File | Content | Source in the monolith |
|---|---|---|
| `hotel_loyalty_1_model.json` | ERM: 6 entities, 36 nanoentities, 5 relations | `schema.sql` (business columns only; surrogate `id` and `gmt_*` left out; FK columns expressed as relations) |
| `hotel_loyalty_2_user_representations.json` | 11 use cases, 5 aggregates, 3 security access groups, 2 separated security zones, 6 compatibility characteristics | Read/write sets taken from `GuestPointsServiceImpl`, `PointsAdjustmentServiceImpl`, `PointsAdjustmentConsumer`, `ProductManagementServiceImpl`, `RewardDistributionListener`, `AppUserDetailsService` |

Use cases (read → write):
- UC1_login (latency-critical), UC1_viewAccount — User only
- UC2_viewMyPointsAndOrders — reads User, Order, Product.name, PointsTransaction
- UC3_browsePointsMall (latency-critical), UC3_confirmPayment — read User.currentPoint, Product, PaymentMethod
- UC3_redeemProduct (latency-critical) — writes Order, User.currentPoint, PointsTransaction, Product.remainingStock (the monolith's single `@Transactional redeem()`)
- UC4_managePointsRules — PointsRule
- UC5_verifyMember, UC5_adjustPoints — User.status/currentPoint, writes PointsTransaction
- UC6_createOrUpdateProduct, UC6_deleteProduct — Product; delete reads Order.status

Aggregates (Consistency Constraint): UserAccount {uid, name, password, status, role, registerTime}, PointsBalance {User.level, User.currentPoint, PointsTransaction.*}, Order, Product, PointsRule.

## 2. Priority profiles

| Profile | Changes from the tool default (cohesiveness/constraints = M, compatibility = XS) |
|---|---|
| Default | none |
| Aggregates-first | Consistency Constraint XXL, Security Constraint XL, Security Contextuality L, Semantic Proximity S, Latency XS |
| No semantic proximity | Consistency Constraint XXL, Security Constraint XL, Security Contextuality L, Semantic Proximity IGNORE, Latency IGNORE |

## 3. Results

Abbreviations: U User, O Order, T PointsTransaction, Pr Product, PM PaymentMethod, R PointsRule. An entity without brackets is complete.
Rand index = share of nanoentity pairs (630 pairs) on which the tool cut and our implemented 4-service design agree (same service / different service).

| Run | Algorithm, profile, n | Services found | Rand index vs our design |
|---|---|---|---|
| R1 | Girvan-Newman, default, 3 | {O, T, Pr, U, PM.pmid} {R} {PM.name, PM.description} | 0.500 |
| R2 | Girvan-Newman, default, 4 | as R1, but Pr.totalStock split off alone | 0.521 |
| R3 | Girvan-Newman, default, 6 | {O, T, U, PM.pmid} {R} {PM rest} and Product split into 3 pieces | 0.687 |
| R4 | Girvan-Newman, aggregates-first, 4 | {O, T, U} {Pr} {R} {PM} | 0.724 |
| R5 | Girvan-Newman, aggregates-first, 5 | {O, T, U.currentPoint/level/name/registerTime} {U.uid/password/role/status} {Pr} {R} {PM} | **0.787** |
| R6 | Girvan-Newman, no semantic proximity, 4 | {O, T, U balance part} {U credentials} {Pr, R} {PM} | 0.698 |
| R7 | Leung, default, best of 10 runs | {O, T, PM, U balance part} {U credentials} {Pr} {R} | 0.778 |

Leung is randomised: 10 runs with default priorities gave 9 different cuts (2 to 4 services). Girvan-Newman is deterministic.

Use-case responsibility in R5: Service A (Order + points) owns UC1_viewAccount, UC2, UC3_redeemProduct, UC5; Service B (credentials) owns UC1_login; Service E (Product) owns UC3_browsePointsMall, UC3_confirmPayment, UC6; Service C (rules) owns UC4.

Figures: `figures/fig1_GN4_default_priorities.jpg` (R2), `figures/fig2_GN5_aggregates_first.jpg` (R5). Full nanoentity lists: `service_cutter_results.json`.

## 4. Comparison with the implemented microservices

Our design: Identity {User uid, name, password, status, role, registerTime} · Points {User.level, User.currentPoint, PointsTransaction, PointsRule} · Catalog {Product} · Redemption {Order, PaymentMethod}.

| Our service | Closest tool result (R5) | Match |
|---|---|---|
| Catalog | {Product} | Same |
| Identity | {uid, password, role, status} | Same idea (credentials split from balance); tool keeps name and registerTime with the balance |
| Points + Redemption | one service {Order, PointsTransaction, balance} | **Different** — the tool keeps orders and points together |
| PointsRule inside Points | separate {PointsRule} | Different — no use case links rules to balances |
| PaymentMethod inside Redemption | separate {PaymentMethod} | Different — only UC3_confirmPayment reads it |

## 5. Observations (facts from the runs)

1. With the tool's default priorities the cut is one large service plus fragments (R1–R2, Rand ≈ 0.5). The large service is held together by UC3_redeemProduct, which writes four entities in one use case, and by the relations Order→User/Product and PointsTransaction→User/Order.
2. The split of `user` into credentials and balance — the main attribute-level decision in our design — appears only when Security Constraint/Contextuality are raised or Semantic Proximity is lowered (R5, R6, R7). Under default priorities it never appears.
3. No run separated Order from PointsTransaction/balance. Our Points vs Redemption boundary is therefore not produced by the tool; it follows from our decision to accept eventual consistency (saga) for redemption.
4. Results depend strongly on the priorities and on the chosen number of services (Girvan-Newman) or on the random seed (Leung).
5. Our design never corresponded exactly to any tool output; the closest (R5, 0.787) differs in where PointsRule and PaymentMethod go and in the Order/points boundary.

## 6. How to reproduce

1. Start the tool: `Tools/ServiceCutter-tool/start-service-cutter.command`, open http://localhost:8090, sign in with the tool's demo account.
2. System Specification → Upload File → `input/hotel_loyalty_1_model.json`; then Upload User Representations → `input/hotel_loyalty_2_user_representations.json`.
3. Service Cuts → set the priorities from section 2, choose the algorithm and number of services, press Recalculate.

## 7. Reverse-engineering the priorities that give our 4 services

Goal: find Service Cutter priorities (Girvan-Newman, 4 services) whose cut equals the implemented design.
Score: adjusted Rand index (ARI) against our design; ARI = 1 means identical, ARI ≈ 0 means no better than chance.
(Plain Rand index was dropped for the search because it rewards cutting into many tiny services.)

### 7.1 With the original inputs (system #1): not reachable
Automatic coordinate search over 12 criteria × 7 levels (IGNORE…XXL), 6 start points, about 1,500 tool runs.
Best 4-service cut: {Order, PointsTransaction, User.level/currentPoint} {User credentials} {PointsRule, Product} {PaymentMethod}, ARI 0.378.
- Identity is reproduced exactly.
- Order and PointsTransaction/balance are never separated; PointsRule is never placed with the balance.
- Reason: nothing in the original inputs links PointsRule to the balance (no use case uses both), and Order/PointsTransaction are linked by the redeem use case, the UC2 view and the PointsTransaction→Order relation.

### 7.2 With team ownership added (system #2): exact match
Input change: `hotel_loyalty_2_user_representations_with_owners.json` = the original file plus four Shared Owner groups (CC-3):
identityTeam {User uid, name, password, status, role, registerTime}; loyaltyPointsTeam {User.level, User.currentPoint, PointsTransaction.*, PointsRule.*}; catalogTeam {Product.*}; redemptionTeam {Order.*, PaymentMethod.*}.

Priorities that reproduce the 4 services exactly (ARI 1.000, Girvan-Newman, 4 services):

| Criterion | Priority |
|---|---|
| Identity & Lifecycle Commonality | M |
| Semantic Proximity | IGNORE |
| Shared Owner | XL |
| Latency | IGNORE |
| Security Contextuality | IGNORE |
| All 6 compatibility criteria | XS (tool default) |
| Consistency Constraint | M |
| Predefined Service Constraint | M |
| Security Constraint | M |

Result: Service A {Order, PaymentMethod} = Redemption · Service B {User uid, name, password, status, role, registerTime} = Identity · Service C {PointsRule, PointsTransaction, User.level, User.currentPoint} = Points · Service D {Product} = Catalog.
Use-case responsibility: A owns UC2_viewMyPointsAndOrders, UC3_redeemProduct; B owns UC1_login, UC1_viewAccount, UC5_verifyMember; C owns UC4_managePointsRules, UC5_adjustPoints; D owns UC3_browsePointsMall, UC3_confirmPayment, UC6.
Figure: `figures/fig3_GN4_reproduces_our_4_services.jpg`.

### 7.3 Sensitivity of the exact match (system #2, one criterion changed at a time)
- Any non-zero Semantic Proximity (even XS) → ARI 0.45; any non-zero Latency → 0.39; any non-zero Security Contextuality → 0.31.
- Each compatibility criterion at XS, S or M, and Predefined Service Constraint → still 1.00.
- Shared Owner groups alone (Identity IGNORE) → 36 one-field services; the same priorities on system #1 (no owner groups) → 5 services, ARI 0.551.

### 7.4 What this shows (facts)
- The implemented cut can be produced by Service Cutter only after adding the team split as Shared Owner groups and switching off the three use-case-driven criteria (Semantic Proximity, Latency, Security Contextuality).
- With use-case information switched on, the tool always joins Order with the points data, because UC3_redeemProduct writes both.
