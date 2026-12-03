# hotel-loyalty-microservices

The `hotel-loyalty` monolith split into four Spring Boot services, following the decomposition in
*Service Cutter: Paper Review and Applicability to hotel-loyalty* (slides 9–10).
The original monolith in `../hotel-loyalty` is unchanged.

| Service | Port | Owns (database) | Why it is a separate service (coupling criterion) |
|---|---|---|---|
| `identity-service` | 8081 | `user` (uid, name, password, status, role) | Security: credentials get their own boundary; accounts and points have different lifecycles |
| `points-service` | 8082 | `points_account`, `points_transaction`, `points_rule` | Consistency constraint: balance and history always change in one local transaction |
| `catalog-service` | 8083 | `product`, `stock_reservation` | Semantic proximity: product management is its own subdomain |
| `redemption-service` | 8084 | `order`, `payment_method` | Coordinates the redemption use case and owns the saga |

Each service has its own H2 database (`<service>/data/`), its own schema and seed data, and its own Swagger UI
at `http://localhost:<port>/swagger-ui.html`. Services reference each other's data only by business key
(`uid`, `pid`, `oid`) — there are no shared tables.

## Use-case ownership (Service Cutter result)

The service boundaries and the owner of every use case follow the Service Cutter run in
`../../analysis/service-cutter/` (results/v1/RESULTS.md) (system #2 with team ownership, Girvan-Newman, 4 services, ARI 1.0 against this design;
see `RESULTS.md` section 7 and `figures/fig3_GN4_reproduces_our_4_services.jpg`).
A use case lives in the service whose data it reads or writes most; data owned elsewhere is read over REST.

| Use case | Owner | Endpoint | Reads from other services |
|---|---|---|---|
| UC1 login | identity | `POST /api/auth/login` | — |
| UC1 view account | identity | `GET /api/guest/{uid}/account` | level, balance ← points |
| UC5 step 1 verify member | identity | `GET /api/admin/members/{uid}` | level, balance ← points |
| UC4 manage points rules | points | `/api/admin/rules/**` | — |
| UC5 add points (queue) | points | `POST /api/admin/points/adjustment` | user status ← identity |
| UC3 browse points mall | catalog | `GET /api/guest/{uid}/points-mall` | balance ← points |
| UC3 confirm payment | catalog | `GET /api/guest/{uid}/confirm-payment/{pid}` | balance ← points, payment methods ← redemption |
| UC6 manage products | catalog | `/api/admin/products/**` | active orders ← redemption |
| UC2 my points and orders | redemption | `GET /api/guest/{uid}/my-points` | user ← identity, balance and history ← points |
| UC3 redeem a product | redemption | `POST /api/guest/redemptions` (saga) | product ← catalog, balance ← points |

Version 2.1 moved four endpoints to their owners: the account page and member verification from redemption-
and points-service to identity-service, and the points mall and confirm-payment pages from redemption-service
to catalog-service. redemption-service now publishes `GET /api/payment-methods` for catalog-service.

## What changed compared with the monolith

| Monolith | Microservices |
|---|---|
| `user.level`, `user.current_point` | Moved to `points_account` in points-service |
| Session login + JSP pages | `POST /api/auth/login` returns a JWT (HS256). All services validate it; REST only, no JSP |
| Login chain: status → portal → log → redirect | Same chain of responsibility; the last link returns a landing path instead of redirecting |
| `redeem()` = one `@Transactional` over 4 tables | Orchestrated **saga** in `RedemptionSaga` (see below) |
| `RewardDistributionListener` deducts stock in the same transaction | `POST /internal/products/{pid}/reserve` on catalog-service |
| `deleteProduct()` reads the order table | catalog-service calls `GET /internal/orders/active-count` on redemption-service |
| "My points" joins order + product | Order stores a `product_name` snapshot; user, balance and history are read from identity and points |
| UC5 manual points via Artemis queue | Unchanged, but the queue is now local to points-service |

Unchanged code was copied with only the package renamed: payment strategies (Strategy pattern), the order
state machine (State pattern), points rules, DTOs/VOs, `Result`, `GlobalExceptionHandler`, and their unit tests.

## The redemption saga

```
T1 create order PENDING   redemption   ── compensation: cancel order (CancelledState)
T2 reserve stock          catalog      ── compensation: release stock
T3 deduct points + record points       ── compensation: refund points (REFUND record)
T4 charge cash / voucher  gateway (stub)
T5 mark order PAID        redemption
```

If any step fails, the steps already attempted are compensated in reverse order. Every remote step is
idempotent per order id (`stock_reservation.oid`, points transactions by `related_order_id`), so a
compensation is safe even when the outcome of a step is unknown (for example after a timeout).
Service-to-service calls relay the caller's JWT (token relay), so each service still authorises the real user.

## Quick start (one command)

```bash
./start.sh          # build, start all four services, wait until ready, open http://localhost:8081/
./scripts/stop-all.sh
```

On macOS you can also double-click `start.command` / `stop.command` in Finder.
`http://localhost:8081/` is a small browser UI served by identity-service: sign in on the guest portal
(points mall, redeem, my orders and points history) or the admin portal (products, manual points
adjustment, points rules, users). The page calls points/catalog/redemption directly with the JWT; those
services allow that origin through CORS (`loyalty.cors.allowed-origins`, default `http://localhost:8081`).

## Build and run

Requirements: JDK 21+ and network access to Maven Central for the first build.

```bash
# build and test all four services
./mvnw clean verify

# start all four in the background (logs in ./logs)
./scripts/run-all.sh

# end-to-end walkthrough with curl
./scripts/demo.sh

# stop them
./scripts/stop-all.sh
```

Note for zsh users: do not paste a command with a trailing `# comment` on the same line; zsh passes
`#` to Maven as an argument ("Unknown lifecycle phase #") unless `setopt interactive_comments` is on.

Or run one service while developing: `./mvnw -pl points-service spring-boot:run`.

Demo accounts (same as the monolith): `guest / guest123`, `admin / admin123` (log in with `"portal":"admin"`).
Databases are recreated from `schema.sql` / `data.sql` on every start, as in the monolith.

### Try a compensation

Stopping a service is **not** enough to see a compensation: the saga reads the points balance while validating,
before T1, so with points-service down the request fails fast with 502 and no order is created.
A compensation needs a step to fail *after* validation passed. The simplest real case is a concurrent
double spend (the guest starts with 5000 points; P-004 costs 3000):

```bash
G=$(curl -s -X POST localhost:8081/api/auth/login -H 'Content-Type: application/json' \
      -d '{"uid":"guest","password":"guest123"}' | grep -o '"accessToken":"[^"]*"' | cut -d'"' -f4)
r() { curl -s -X POST localhost:8084/api/guest/redemptions -H "Authorization: Bearer $G" \
      -H 'Content-Type: application/json' -d '{"uid":"guest","pid":"P-004","pmid":"PM-1","pointsUsed":3000}'; echo; }
r & r & wait
```

Both requests pass validation; one succeeds and the other fails at T3 (`409 insufficient points`). In
"my points" that second order is **Cancelled**, the balance is 2000 (one deduction only), and
`GET /api/products/P-004` shows `remainingStock` 49: the second reservation was released.
The log of redemption-service shows `redemption saga failed for order ... compensating`.

## Service-to-service security

Public `/api/**` calls between services relay the caller's JWT, so the callee still authorises the real user.
Saga steps and cross-service queries live under `/internal/**` (reserve/release stock, deduct/refund points,
active-order count) and accept **only a service token**: the calling service signs its own short-lived JWT with
role `SERVICE` (`ServiceTokenProvider`). An end user's token gets 403 there — otherwise a guest could refund the
points of a paid order or reserve stock for made-up orders, which the monolith never exposed.

## Tests

```bash
./mvnw clean verify               # 166 unit, slice and integration tests across the four services
```

The monolith's test suite was ported service by service: mapper slice tests on in-memory H2, the payment
strategies and order state machine, product management, the UC5 queue consumer plus an end-to-end test over
the embedded Artemis queue, guest API composition, and the security tests (login chain, portals, RBAC,
ownership, `/internal/**` service-only, CORS). The saga has its own tests for every compensation path.

**Behavioural parity with the monolith.** `scripts/parity_check.py` sends the same 72 requests (all business
scenarios of the monolith's tests) to the monolith on :8080 and to the microservices, and compares
code, message and data of every response:

```bash
(cd ../hotel-loyalty && ./mvnw spring-boot:run)   # monolith, fresh seed data
./start.sh --no-open                               # microservices, fresh seed data
python3 scripts/parity_check.py                    # expects "72/72 steps behave the same"
```

## Known limitations (kept simple on purpose for the course project)

- **No API gateway**: each service is called on its own port. Identity issues the token; the others validate it.
- **Synchronous orchestration**: the saga calls services over REST. If a compensation call itself fails, it is
  logged as `COMPENSATION FAILED` for manual follow-up; a production system would retry from a durable saga log
  or a transactional outbox.
- **Shared JWT secret** in `application.yaml` for the demo; override with `LOYALTY_JWT_SECRET`.
- `/internal/**` endpoints accept only a short-lived SERVICE token that each calling service signs with the
  shared demo secret; a production setup would use real service identities (for example mTLS or OAuth client
  credentials).
- The payment gateway is still the stub that always accepts, so there is no cash refund step.

## Run in Docker

```bash
./docker-start.command      # or double-click it: builds 4 images, starts 4 containers, opens http://localhost:8081/
./docker-stop.command       # stop; data stays in the Docker volumes
docker compose down -v      # stop and reset all four databases
docker compose logs -f points-service   # logs of one service
```

One multi-stage `Dockerfile` builds the Maven reactor once and makes four JRE images (`hotel-loyalty-identity|points|catalog|redemption`).
`docker-compose.yml` publishes the same ports as the local run (8081-8084), gives each service its own H2 volume, and sets
`IDENTITY_URL`, `POINTS_URL`, `CATALOG_URL`, `REDEMPTION_URL` to the container names so service-to-service calls stay inside the compose network.
