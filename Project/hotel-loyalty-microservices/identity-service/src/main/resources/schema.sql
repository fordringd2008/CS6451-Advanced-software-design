-- ============================================================
-- Identity service schema: user accounts and credentials only.
-- level / current_point moved to the Points service (points_account).
-- ============================================================

DROP TABLE IF EXISTS "user";

CREATE TABLE "user" (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    uid             VARCHAR(32)  NOT NULL,
    name            VARCHAR(64)  NOT NULL,
    password        VARCHAR(128) NOT NULL,
    status          INT          NOT NULL,          -- 0 normal / 1 inactive / 2 forbidden
    role            INT          NOT NULL,          -- 0 guest / 1 manager
    register_time   TIMESTAMP    NOT NULL,
    gmt_create      TIMESTAMP    NOT NULL,
    gmt_modified    TIMESTAMP    NOT NULL,
    CONSTRAINT uk_user_uid UNIQUE (uid)
);
