-- ============================================================
-- Catalog service schema: products and per-order stock reservations.
-- ============================================================

DROP TABLE IF EXISTS stock_reservation;
DROP TABLE IF EXISTS product;

CREATE TABLE product (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    pid                     VARCHAR(32)  NOT NULL,
    name                    VARCHAR(128) NOT NULL,
    image_url               VARCHAR(2048),
    total_points_required   INT          NOT NULL,
    min_points_required     INT          NOT NULL,
    total_stock             INT          NOT NULL,
    remaining_stock         INT          NOT NULL,
    gmt_create              TIMESTAMP    NOT NULL,
    gmt_modified            TIMESTAMP    NOT NULL,
    CONSTRAINT uk_product_pid UNIQUE (pid)
);

CREATE TABLE stock_reservation (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    oid             VARCHAR(32)  NOT NULL,          -- order id (redemption-service), no FK
    pid             VARCHAR(32)  NOT NULL,
    quantity        INT          NOT NULL,
    status          VARCHAR(16)  NOT NULL,          -- RESERVED / RELEASED
    gmt_create      TIMESTAMP    NOT NULL,
    gmt_modified    TIMESTAMP    NOT NULL,
    CONSTRAINT uk_stock_reservation_oid UNIQUE (oid)
);
