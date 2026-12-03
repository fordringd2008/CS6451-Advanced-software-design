# Architecture audit of hotel-loyalty-microservices

Date: 2 Dec 2026. Checked against the CS6451 Part 2 brief, our split rules (analysis/service-cutter/config/RULES_v2.md) and the monolith `hotel-loyalty`.

Verdict: the four services meet the brief and our rules. The tests pass and the run shows no functional difference from the monolith. Two dependency cycles remain. They do not break anything, but they lower the MicroValid SCC score and should be stated in the report.

## 1. Brief requirements

| Requirement in the brief | Status | Evidence |
|---|---|---|
| Port the monolith to an MSA using a published approach | Met | Service Cutter (Gysel et al. 2016), run in Docker; rules and steps in `analysis/service-cutter/` |
| Evaluate the result with software metrics | Met | MicroValid cross-check: `v2/MICROVALID_CROSSCHECK.md`, step 3 ranking |
| Architecture diagram and implementation excerpts | To include in report | Diagram exists (section 2 figures); code excerpts still to be chosen for the report |
| Working implementation | Met | 166 tests pass; all four services start in Docker and locally |
| GenAI prompts listed | To check in report | Section 9 of the report |
| Equal contribution | Not checked by code | Team statement in the report |

## 2. Microservice properties

| Property | Status | Notes |
|---|---|---|
| Database per service | Met | Four H2 files (`./data/<service>`); no mapper reads or writes another service's tables |
| Independent deploy | Met | One Spring Boot app per service, one container each (`docker-compose.yml`, ports 8081–8084) |
| Communication through APIs only | Met | REST calls; `/internal/**` endpoints protected by a SERVICE token |
| Security in every service | Met | JWT; `/api/admin/**` needs MANAGER, `/api/guest/**` needs GUEST, `/internal/**` needs SERVICE |
| Data consistency across services | Met | Redemption saga T1–T5 with compensations (release stock, refund points, cancel order) |
| Loose coupling | Partly met | Two cycles, see section 4 |

## 3. Conformance with our split rules

| Rule | Result |
|---|---|
| Rule 1 (hard constraints, incl. 1b repair) | Passes |
| Rule 2 (at most 19 of 39 fields per service) | Passes, largest service has 15 |
| Data ownership matches the rule-based result | Yes, except PointsRule |
| PointsRule | Kept in Points service. Rule-based result puts it with Order/PaymentMethod. Documented business decision (points rules belong with the points ledger) |
| Use-case ownership (analyzer, read 0.25 / write 1) | Matches the code, with two notes below |

Notes:
- UC2 ViewMyPoints ties between Points and Redemption (1.75 each). The code serves it from Redemption, which is one of the two tied options.
- UC5 adjust points reads "verify member" from Identity and writes in Points. The write decides ownership, so Points is correct.

Schemas match the PPT4 design: identity `user` (no level/current_point), points `points_account`, `points_transaction`, `points_rule`; catalog `product`, `stock_reservation`; redemption `payment_method`, `order` (with a product_name snapshot).

## 4. Inter-service dependencies

| From | To | Calls |
|---|---|---|
| Identity | Points | `/api/points/{uid}/account` |
| Points | Identity | `/api/users/{uid}` |
| Catalog | Points | account |
| Catalog | Redemption | `/api/payment-methods`, `/internal/orders/active-count` |
| Redemption | Identity | users |
| Redemption | Points | account, history, deduct, refund |
| Redemption | Catalog | products, reserve, release |

Cycles: Identity ↔ Points and Catalog ↔ Redemption. With 2 strongly connected components across 4 services, the estimated MicroValid SCC score is 2/4 × 10 = 5.0.

Options to remove the cycles (not implemented, team decision):
- Catalog → Redemption: let the UI fetch payment methods from Redemption directly, and move the active-order check into Redemption before a product is deleted.
- Identity → Points: let the UI fetch the account from Points instead of Identity calling it.

## 5. Run results (verify-all.command, 2 Dec 2026)

| Step | Result |
|---|---|
| Monolith `mvnw clean test` | 103 tests, 0 failures, 0 errors |
| Microservices `mvnw clean verify` | 166 tests (identity 29, points 29, catalog 39, redemption 69), 0 failures, BUILD SUCCESS |
| Start-up | monolith :8080 and services :8081–8084 all HTTP 200 |
| Black-box parity (`scripts/parity_check.py`) | 72/72 steps give the same status and body, 0 differ |

Logs: `Tools/verify/logs/`. Test-by-test mapping: `Tools/verify/COMPARISON.md`.

## 6. Functional differences from the monolith

No feature is missing. The differences below are intended and do not change what the user sees or the final data:
1. Page flow: the monolith's JSP redirects become 401/403/400 JSON responses plus a redirect in the UI.
2. Redemption runs as a saga instead of one local transaction. A failure in a later step is undone by compensation, so the end state matches the monolith's rollback. Between steps, other users can briefly see reserved stock or a PENDING order.
3. `UserMapper.insert` was not carried over because no feature in the monolith calls it.

## 7. To do for the report

- State the PointsRule deviation and the two cycles (with the SCC score) in sections 2.3.3 and 6.
- Add the architecture diagram and two or three code excerpts (for example the saga and the internal-token filter).
- List the GenAI prompts in section 9.
