CREATE TABLE invoice_items
(
    id            UUID PRIMARY KEY        DEFAULT gen_random_uuid(),
    invoice_id    UUID           NOT NULL,
    product_id    UUID           NOT NULL,
    quantity      NUMERIC(18, 4) NOT NULL,
    unit_price    NUMERIC(18, 2) NOT NULL,
    gst_rate      NUMERIC(5, 2)  NOT NULL,
    line_subtotal NUMERIC(18, 2) NOT NULL,
    line_cgst     NUMERIC(18, 2) NOT NULL DEFAULT 0,
    line_sgst     NUMERIC(18, 2) NOT NULL DEFAULT 0,
    line_igst     NUMERIC(18, 2) NOT NULL DEFAULT 0,
    line_total    NUMERIC(18, 2) NOT NULL,

    CONSTRAINT chk_invoice_items_quantity_positive
        CHECK (quantity > 0),

    CONSTRAINT fk_invoice_items_invoice
        FOREIGN KEY (invoice_id)
            REFERENCES invoices (id)
            ON DELETE CASCADE,

    CONSTRAINT fk_invoice_items_product
        FOREIGN KEY (product_id)
            REFERENCES products (id)
);

CREATE INDEX idx_invoice_items_invoice ON invoice_items (invoice_id);