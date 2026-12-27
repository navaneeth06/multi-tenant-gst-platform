package com.navaneeth.multitenantgstplatform.feature.invoice;

import com.navaneeth.multitenantgstplatform.feature.invoice.dto.CreateInvoiceRequest;
import com.navaneeth.multitenantgstplatform.feature.invoice.dto.InvoiceBranchResponse;
import com.navaneeth.multitenantgstplatform.feature.invoice.dto.InvoiceResponse;

import java.util.List;
import java.util.UUID;

public interface InvoiceService {

    InvoiceResponse createInvoice(CreateInvoiceRequest request, String idempotencyKey);

    InvoiceResponse previewInvoice(CreateInvoiceRequest request);

    InvoiceResponse getInvoice(UUID id);

    List<InvoiceResponse> getInvoices(UUID branchId);

    List<InvoiceBranchResponse> getBranches();
}