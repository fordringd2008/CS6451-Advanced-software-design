-- ============================================================
-- Redemption service schema: payment methods and orders.
-- uid / pid are business keys owned by other services (no FK).
-- ============================================================

DROP TABLE IF EXISTS "order";
DROP TABLE IF EXISTS payment_method;

CREATE TABLE payment_method (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    pmid            VARCHAR(32)  NOT NULL,
    name            VARCHAR(64)  NOT NULL,
    description     VARCHAR(256),
    gmt_create      TIMESTAMP    NOT NULL,
    gmt_modified    TIMESTAMP    NOT NULL,
    CONSTRAINT uk_payment_method_pmid UNIQUE (pmid)
);

CREATE TABLE "order" (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    oid             VARCHAR(32)  NOT NULL,
    uid             VARCHAR(32)  NOT NULL,          -- identity-service user
    pid             VARCHAR(32)  NOT NULL,          -- catalog-service product
    product_name    VARCHAR(128),                   -- snapshot at redemption time
    pmid            VARCHAR(32)  NOT NULL,
    points_used     INT          NOT NULL,
    cash_used       DECIMAL(10, 2),
    voucher_used    DECIMAL(10, 2),
    status          INT          NOT NULL,          -- 1 pending / 2 paid / 3 completed / 5 cancelled
    gmt_create      TIMESTAMP    NOT NULL,
    gmt_modified    TIMESTAMP    NOT NULL,
    CONSTRAINT uk_order_oid UNIQUE (oid)
);
