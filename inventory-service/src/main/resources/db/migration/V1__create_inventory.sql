CREATE TABLE products (
    sku                VARCHAR(64) PRIMARY KEY,
    name               VARCHAR(255) NOT NULL,
    available_quantity INT          NOT NULL CHECK (available_quantity >= 0)
);

CREATE TABLE processed_orders (
    order_id     BIGINT PRIMARY KEY,
    reserved     BOOLEAN     NOT NULL,
    reason       VARCHAR(500),
    processed_at TIMESTAMPTZ NOT NULL
);
