# Step 2 — rule 1b (repair) and rule 4a (mechanical merge), scenario B

## Rule 1b (added after step 1)
| Base (modal result) | Fields that must move to pass rule 1 | Eligible (≤ 1 field)? |
|---|---|---|
| Girvan-Newman k=3 | User.current_point, User.level (points zone) | no (2) |
| Leung | User.current_point, User.level | no (2) |
| **Chinese Whispers** | **User.level** | **yes (1)** |
| Markov (MCL) | User.current_point, User.level + BalanceAndLedger split | no (3) |
(GN k=4..6 pass rule 1 and fail rule 2, which rule 1b cannot repair.)

Repair: `User.level` moves from the account service into the service holding `User.current_point` (balance + ledger).
After the move: rule 1 pass, rule 2 pass (max 8 fields), rule 3 inherited (modal result 8/10).

**Base CW6R (6 services):** Account {uid, name, password, status, role, register_time} (6) · Balance {level, current_point,
PointsTransaction ×5} (7) · PointsRule (8) · PaymentMethod (3) · Order (8) · Product (7).

## Rule 4a
Trigger = no use case writes the service AND it holds no aggregate/zone field.

| Service | Writing use cases | Aggregate/zone field | Triggered? |
|---|---|---|---|
| Account | none | yes (credentialsZone) | no — protected |
| Balance | UC3c, UC5 | yes | no |
| PointsRule | UC4 | no | no |
| **PaymentMethod** | **none** | **no** | **yes** |
| Order | UC3c | yes | no |
| Product | UC3c, UC6 | no | no |

Affinity of PaymentMethod to every other service:

| Target | Tool relation score (primary) | Co-access + ERM relations (fallback) |
|---|---|---|
| **Order** | **102.9** | 9 |
| Product | 64.3 | **14** |
| Balance | 38.6 | 8 |
| Account | 12.9 | 3 |
| PointsRule | 0 | 0 |

The two definitions disagree: the tool's own score (which also counts the Order→PaymentMethod relation and the
write-read pairs of UC3c) picks **Order**; plain co-access picks Product. By rule 4a the primary definition decides.
Merge into Order keeps rules 1–2. No further service triggers.

**MECH (5 services):** Account · Balance · PointsRule · Product · Order+PaymentMethod (11).
