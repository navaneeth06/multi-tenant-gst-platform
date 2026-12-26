package com.navaneeth.multitenantgstplatform.feature.einvoice.client;

import com.navaneeth.multitenantgstplatform.feature.invoice.entity.Invoice;

public interface EInvoiceClient {

    /**
     * Registers the invoice with the e-invoice portal and returns its IRN.
     * Throws if the portal is down or rejects it.
     */
    String register(Invoice invoice);
}
