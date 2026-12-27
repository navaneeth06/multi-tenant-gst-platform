package com.navaneeth.multitenantgstplatform.feature.invoice.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record InvoiceSummaryResponse(
        UUID id,
        UUID branchId,
        String branchName,
        UUID customerId,
        String customerName,
        String invoiceNumber,
        LocalDate invoiceDate,
        BigDecimal grandTotal,
        String status,
        OffsetDateTime createdAt
) {
}
