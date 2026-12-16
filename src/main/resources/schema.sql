CREATE TABLE IF NOT EXISTS processed_orders (
    order_id VARCHAR(64),
    product_id VARCHAR(64) NOT NULL,
    PRIMARY KEY (order_id, product_id)
    );
CREATE TABLE IF NOT EXISTS inventory (
    product_id VARCHAR(64) PRIMARY KEY,
    stock INT NOT NULL CHECK (stock >= 0)
    );
CREATE TABLE IF NOT EXISTS outbox (
    sequence_id BIGSERIAL PRIMARY KEY,
    order_id VARCHAR(64),
    product_id VARCHAR(64),
    reserved BOOLEAN NOT NULL,
    sent_marker TIMESTAMP
    );
CREATE TABLE IF NOT EXISTS orders (
    order_id VARCHAR(64) not NULL PRIMARY KEY,
    status VARCHAR(50) CHECK (status in ('RESERVED', 'PLACED', 'OUT_OF_STOCK')) not NULL DEFAULT ('PLACED'),
    time_created TIMESTAMP NOT NULL DEFAULT now()
);
CREATE TABLE IF NOT EXISTS order_items (
    order_id VARCHAR(64) not NULL,
    product_id VARCHAR(64) not NULL,
    qty INT not NULL CHECK (qty > 0),
    status VARCHAR(64) CHECK (status IN ('PENDING', 'RESERVED', 'OUT_OF_STOCK')) DEFAULT 'PENDING' not NULL,
    PRIMARY KEY (order_id, product_id),
    FOREIGN KEY (order_id) REFERENCES orders(order_id)
);
CREATE TABLE IF NOT EXISTS outbox_order (
    sequence_id BIGSERIAL PRIMARY KEY,
    payload JSONB NOT NULL,
    sent_marker TIMESTAMP,
    order_id VARCHAR(64) not null UNIQUE
)