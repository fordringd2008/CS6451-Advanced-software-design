# Monolith vs microservices: test and feature comparison

Run: 2 Dec 2026 18:40 GMT, `Tools/verify/verify-all.command`, Java 21.0.13. Raw logs and surefire XML are in `Tools/verify/logs/`.

## 1. Result

| Check | Monolith | Microservices |
|---|---|---|
| Unit, slice and integration tests | 103 run, 0 failed | 166 run, 0 failed (identity 29, points 29, catalog 39, redemption 69) |
| Build | BUILD SUCCESS | BUILD SUCCESS (all 4 modules) |
| Start-up | :8080 /login returns 200 | :8081 to :8084 all return 200 |
| Black-box parity (`scripts/parity_check.py`) | same 72 requests | **72/72 same status and body, 0 differ** |

## 2. Test-by-test mapping (all 103 monolith tests)

### 2.1 Same test name in the microservices (72 tests)
These classes moved unchanged, or almost unchanged, to the service that owns the data:

| Monolith class (tests) | Microservice class |
|---|---|
| OrderContextTest (18), PaymentStrategyFactoryTest (4), PointsOnlyStrategyTest (5), PointsPlusCashStrategyTest (6), PointsPlusVoucherStrategyTest (6), OrderMapperTest (5), DateTimeDisplayFormatterTest (2) | redemption-service, same names |
| ProductMapperTest (6), ProductManagementServiceImplTest (6) | catalog-service, same names (+2 and +1 extra tests) |
| PointsAdjustmentConsumerTest (4), PointsAdjustmentMessagingTest (2 of 3) | points-service, same names |
| UserMapperTest (2 of 4), SecurityIntegrationTest (4 of 10) | identity-service UserMapperTest / IdentitySecurityIntegrationTest |
| GuestPointsServiceImplTest (1 of 6), HotelLoyaltyApplicationTests (1) | redemption GuestPointsServiceImplTest; one context test per service |

### 2.2 Renamed or split tests (31 tests)
Why they changed: the monolith returns JSP pages and redirects, while the services return JSON and HTTP status codes (the UI does the redirect). The monolith's single local transaction is now a saga across 3 services.

| Monolith test | Microservice counterpart | Same behaviour? |
|---|---|---|
| GuestJspControllerTest.testAccount_whenOwnerMatches | identity AccountApiSecurityTest.testGuestAccount_whenOwner_shouldReturnData | yes (JSON instead of view) |
| GuestJspControllerTest.testAccount_whenUidMismatch | identity AccountApiSecurityTest.testGuestAccount_whenOtherGuestManagerOrAnonymous_shouldBeRejected | yes, 403 |
| GuestJspControllerTest.testPointsMall_whenOwnerMatches | catalog GuestCatalogApiSecurityTest.testPointsMall_whenOwner_shouldReturnData | yes |
| GuestJspControllerTest.testPointsMall_whenUidMismatch | catalog GuestCatalogApiSecurityTest.testGuestPages_whenOtherGuest_shouldBeForbidden | yes, 403 |
| GuestJspControllerTest.testMyPoints_whenOwnerMatches | redemption RedemptionSecurityTest.testMyPoints_whenOwnerMatches_shouldReturnData | yes |
| GuestJspControllerTest.testRedeem_whenFormValidationFails | redemption RedemptionSecurityTest.testRedeem_whenFormValidationFails_shouldBe400 | yes; 400 + message, UI stays on mall |
| GuestJspControllerTest.testRedeem_whenBusinessError | redemption RedemptionSagaValidationTest (4 tests) | yes; 400 + message |
| GuestJspControllerTest.testRedeem_whenSuccessful | redemption GuestPointsServiceImplTest.testRedeem_shouldDelegateToSaga + RedemptionSagaTest.testRedeem_whenAllStepsSucceed | yes; UI goes to My Points |
| UserMapperTest.testSelectByUid_whenUserExists | identity UserMapperTest.testSelectByUid_whenUserExists_shouldReturnWithHashedPassword | yes |
| UserMapperTest.testInsert_shouldPersistUser | none: `UserMapper.insert` has no caller in the monolith (no use case registers users), so identity-service dropped it | not a feature |
| PointsAdjustmentMessagingTest.testOnPointsDeducted_whenEventPublished_shouldDeductStock | catalog StockServiceImplTest.testReserve_whenInStock_shouldDeductAndRecordReservation + RedemptionSagaTest.testRedeem_whenAllStepsSucceed | yes; the event listener became a saga step |
| RewardDistributionListenerTest.testOnPointsDeducted_shouldDeductStock | catalog StockServiceImplTest.testReserve_whenInStock_shouldDeductAndRecordReservation | yes |
| RewardDistributionListenerTest.testOnPointsDeducted_whenStockSoldOut_shouldThrow | catalog StockServiceImplTest.testReserve_whenSoldOut_shouldThrowConflict | yes |
| SecurityIntegrationTest.testAccess_whenManagerToAdmin_shouldRenderPage | identity IdentitySecurityIntegrationTest.testAccess_whenManagerToAdmin_shouldSucceed; catalog CatalogSecurityTest.testAccess_whenManagerToAdminApi_shouldSucceed | yes |
| SecurityIntegrationTest.testAccess_whenGuestToAdmin_shouldForbidden | identity ...testAccess_whenGuestToAdmin_shouldBeForbidden; catalog ..._shouldBe403; points PointsSecurityTest.testAdminApis_whenGuest_shouldBeForbidden | yes, 403 |
| SecurityIntegrationTest.testAccess_whenUnauthenticatedToAdmin_shouldRedirectToAdminLogin | identity/catalog testAccess_whenUnauthenticated_shouldBe401 | 401 + UI redirect to admin login |
| SecurityIntegrationTest.testAccess_whenUnauthenticatedToGuest_shouldRedirectToLogin | redemption RedemptionSecurityTest.testGuestApi_whenManagerOrAnonymous_shouldBeRejected; identity ..._shouldBe401 | 401 + UI redirect to login |
| SecurityIntegrationTest.testLogin_whenGuestOnGuestPortal_shouldRedirectToMyPoints | identity ...testLogin_whenGuestOnGuestPortal_shouldLandOnMyPoints | yes |
| SecurityIntegrationTest.testLogin_whenManagerOnAdminPortal_shouldRedirectToAdminProducts | identity ...testLogin_whenManagerOnAdminPortal_shouldLandOnAdminProducts | yes |
| GuestPointsServiceImplIntegrationTest.testRedeem_whenPurePoints_shouldCompleteFullChain | RedemptionSagaTest.testRedeem_whenAllStepsSucceed + points PointsAccountServiceImplTest.testDeduct_whenBalanceEnough + catalog StockServiceImplTest.testReserve_whenInStock; end to end: parity step POST /api/guest/redemptions | yes |
| ...IntegrationTest.testRedeem_whenVoucherPayment_shouldRecordPointsTransaction | points PointsAccountServiceImplTest.testDeduct_whenBalanceEnough_shouldUpdateBalanceAndRecordRedeem + PointsPlusVoucherStrategyTest | yes |
| ...IntegrationTest.testRedeem_whenInsufficientBalance_shouldThrowAndNotDeduct | points PointsAccountServiceImplTest.testDeduct_whenInsufficientBalance_shouldThrowConflict + RedemptionSagaTest.testRedeem_whenPointsDeductFails_shouldRefundReleaseAndCancel | yes; stock is released by compensation |
| ...IntegrationTest.testRedeem_whenUserNotExists_shouldThrow | RedemptionSagaValidationTest.testRedeem_whenUserHasNoPointsAccount_shouldThrowBeforeAnyStep | yes |
| ...IntegrationTest.testRedeem_whenProductSoldOut_shouldThrow | RedemptionSagaValidationTest.testRedeem_whenProductOutOfStock_shouldThrowBeforeAnyStep | yes |
| ...IntegrationTest.testRedeem_whenPaymentMethodNotExists_shouldThrow | RedemptionSagaValidationTest.testRedeem_whenPaymentMethodNotFound_shouldThrowBeforeAnyStep | yes |
| ...IntegrationTest.testRedeem_whenProductNotExists_shouldThrow | RedemptionSagaValidationTest.testRedeem_whenProductNotFound_shouldThrowBeforeAnyStep | yes |
| GuestPointsServiceImplTest.testGetPointsMall_whenUserExists | catalog GuestCatalogServiceImplTest.testGetPointsMall_shouldReturnLocalProductsAndRemoteBalance | yes (moved to Catalog per fig3) |
| GuestPointsServiceImplTest.testGetPointsMall_whenUserNotFound | catalog GuestCatalogServiceImplTest.testGetPointsMall_whenNoPointsAccount_shouldThrow | yes |
| GuestPointsServiceImplTest.testGetConfirmPayment_whenProductNotFound | catalog GuestCatalogServiceImplTest.testGetConfirmPayment_whenProductNotFound_shouldThrowWithoutRemoteCalls | yes |
| GuestPointsServiceImplTest.testRedeem_whenProductOutOfStock | RedemptionSagaValidationTest.testRedeem_whenProductOutOfStock_shouldThrowBeforeAnyStep | yes |
| GuestPointsServiceImplTest.testRedeem_whenPaymentMethodNotFound | RedemptionSagaValidationTest.testRedeem_whenPaymentMethodNotFound_shouldThrowBeforeAnyStep | yes |

### 2.3 New in the microservices only (no monolith twin)
Saga compensation (RedemptionSagaTest 4), idempotent reserve/release/deduct/refund (StockServiceImplTest, PointsAccountServiceImplTest, StockReservationMapperTest), SERVICE-token protection of `/internal/**`, CORS, downstream-failure returns 502, fig3 ownership (moved pages return 404 in redemption-service, member verification in identity-service).

## 3. Feature-by-feature (parity_check.py, same request sent to :8080 and to the owning service)

| Use case | Steps | Result |
|---|---|---|
| UC1 login (guest/manager, wrong portal, wrong password, disabled) + view account | in 72 | all same |
| UC2 my points | in 72 | all same |
| UC3 browse points mall, confirm payment, redeem (pure points, voucher, cash; sold out, no stock, bad payment) | in 72 | all same |
| UC4 manage points rules (list, get, create, invalid type/period/ratio, update missing) | in 72 | all same |
| UC5 verify member + manual points adjustment (unknown user, 0, negative, valid) | in 72 | all same |
| UC6 manage products (list, get, create, validation, update, delete, missing) | in 72 | all same |
| Role and ownership rules (guest to admin, other guest, anonymous) | in 72 | all same |

Total: **72/72 requests give the same HTTP status and the same response body** (after ignoring generated ids and timestamps). Full list: `logs/3-parity.log`.

## 4. Known, intended differences
1. Page flow: JSP redirects in the monolith become 401/403/400 JSON plus a client-side redirect in the UI. The user sees the same page.
2. Redemption is a saga, not one local transaction. A failure in a later step is undone by compensation, so the end state matches the monolith's rollback.
3. `UserMapper.insert` was not carried over because no feature uses it.
