-- COLLATE "C" compares character codes, so sku ordering is the same as in MongoDB
CREATE TABLE products (
    id         uuid                       PRIMARY KEY,
    sku        varchar(40) COLLATE "C"    NOT NULL,
    name       varchar(200)               NOT NULL,
    price      numeric(12, 2)             NOT NULL,
    created_at timestamptz                NOT NULL,
    version    bigint                     NOT NULL,
    CONSTRAINT uk_products_sku UNIQUE (sku)
);
