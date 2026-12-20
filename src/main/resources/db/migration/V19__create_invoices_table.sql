CREATE TABLE invoices (
                          id               UUID PRIMARY KEY      DEFAULT gen_random_uuid(),
                          tenant_id        UUID            NOT NULL,
                          branch_id        UUID            NOT NULL,
                          gst_registration_id UUID         NOT NULL,
                          customer_id      UUID            NOT NULL,
                          invoice_number   VARCHAR(30)     NOT NULL,
                          financial_year   VARCHAR(9)      NOT NULL,
                          invoice_date     DATE            NOT NULL DEFAULT CURRENT_DATE,
                          tax_type         VARCHAR(20)     NOT NULL,
                          subtotal         NUMERIC(18, 2)  NOT NULL,
                          total_cgst       NUMERIC(18, 2)  NOT NULL DEFAULT 0,
                          total_sgst       NUMERIC(18, 2)  NOT NULL DEFAULT 0,
                          total_igst       NUMERIC(18, 2)  NOT NULL DEFAULT 0,
                          grand_total      NUMERIC(18, 2)  NOT NULL,
                          status           VARCHAR(20)     NOT NULL DEFAULT 'DRAFT',
                          irn              VARCHAR(100),
                          irn_generated_at TIMESTAMPTZ,
                          idempotency_key  VARCHAR(200),
                          created_by       UUID            NOT NULL,
                          created_at       TIMESTAMPTZ     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          updated_at       TIMESTAMPTZ     NOT NULL DEFAULT CURRENT_TIMESTAMP,

                          CONSTRAINT uq_invoices_gstin_year_number
                              UNIQUE (gst_registration_id, financial_year, invoice_number),
                          CONSTRAINT chk_invoices_tax_type
                              CHECK (tax_type IN ('INTRA_STATE', 'INTER_STATE')),
                          CONSTRAINT chk_invoices_status
                              CHECK (status IN ('DRAFT', 'CONFIRMED', 'PENDING_IRN', 'IRN_GENERATED', 'IRN_FAILED', 'CANCELLED')),
                          CONSTRAINT fk_invoices_gst_registration
                              FOREIGN KEY (gst_registration_id) REFERENCES gst_registrations (id),

                          CONSTRAINT uq_invoices_tenant_idempotency
                              UNIQUE (tenant_id, idempotency_key),

                          CONSTRAINT fk_invoices_tenant
                              FOREIGN KEY (tenant_id) REFERENCES tenants (id),

                          CONSTRAINT fk_invoices_branch
                              FOREIGN KEY (branch_id) REFERENCES branches (id),

                          CONSTRAINT fk_invoices_customer
                              FOREIGN KEY (customer_id) REFERENCES customers (id),

                          CONSTRAINT fk_invoices_created_by
                              FOREIGN KEY (created_by) REFERENCES users (id)
);

CREATE INDEX idx_invoices_tenant_date ON invoices (tenant_id, invoice_date DESC);
CREATE INDEX idx_invoices_branch_date ON invoices (branch_id, invoice_date DESC);
CREATE INDEX idx_invoices_tenant_status ON invoices (tenant_id, status);
CREATE INDEX idx_invoices_tenant_customer ON invoices (tenant_id, customer_id);