package com.navaneeth.multitenantgstplatform.feature.invoice.service;

import com.navaneeth.multitenantgstplatform.feature.invoice.dto.CreateInvoiceRequest;
import com.navaneeth.multitenantgstplatform.feature.invoice.dto.InvoiceResponse;

import java.util.List;
import java.util.UUID;

public interface InvoiceService {

    InvoiceResponse createInvoice(CreateInvoiceRequest request, String idempotencyKey);

    InvoiceResponse getInvoice(UUID id);

    List<InvoiceResponse> getInvoices(UUID branchId);
}