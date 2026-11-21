-- ============================================================
-- Points service schema. Users are referenced by uid only
-- (owned by identity-service); orders by oid only (redemption-service).
-- ============================================================

DROP TABLE IF EXISTS points_transaction;
DROP TABLE IF EXISTS points_rule;
DROP TABLE IF EXISTS points_account;

CREATE TABLE points_account (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    uid             VARCHAR(32)  NOT NULL,
    level           INT          NOT NULL,          -- 1..5 (L1..L5)
    current_point   INT          NOT NULL DEFAULT 0,
    gmt_create      TIMESTAMP    NOT NULL,
    gmt_modified    TIMESTAMP    NOT NULL,
    CONSTRAINT uk_points_account_uid UNIQUE (uid)
);

CREATE TABLE points_transaction (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    ptid              VARCHAR(32)  NOT NULL,
    uid               VARCHAR(32)  NOT NULL,
    related_order_id  VARCHAR(32),
    points_change     INT          NOT NULL,        -- signed: + earn/refund / - redeem
    type              VARCHAR(16)  NOT NULL,        -- EARN / REDEEM / REFUND
    gmt_create        TIMESTAMP    NOT NULL,
    gmt_modified      TIMESTAMP    NOT NULL,
    CONSTRAINT uk_points_transaction_ptid UNIQUE (ptid)
);

CREATE TABLE points_rule (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    prid            VARCHAR(32)  NOT NULL,
    name            VARCHAR(128) NOT NULL,
    type            INT          NOT NULL,          -- 1 by level / 2 by period
    threshold       INT,
    points_ratio    INT,
    start_time      TIMESTAMP,
    end_time        TIMESTAMP,
    description     VARCHAR(256),
    gmt_create      TIMESTAMP    NOT NULL,
    gmt_modified    TIMESTAMP    NOT NULL,
    CONSTRAINT uk_points_rule_prid UNIQUE (prid)
);
