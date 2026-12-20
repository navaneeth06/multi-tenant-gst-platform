-- One counter per GSTIN per financial year. GST requires invoice numbers to be
-- unique per GSTIN, so branches sharing a registration share its series.
CREATE TABLE gst_invoice_counters
(
    gst_registration_id UUID       NOT NULL,
    financial_year      VARCHAR(9) NOT NULL,
    last_invoice_number INT        NOT NULL DEFAULT 0,

    CONSTRAINT pk_gst_invoice_counters
        PRIMARY KEY (gst_registration_id, financial_year),

    CONSTRAINT fk_gst_invoice_counters_registration
        FOREIGN KEY (gst_registration_id)
            REFERENCES gst_registrations (id)
);
