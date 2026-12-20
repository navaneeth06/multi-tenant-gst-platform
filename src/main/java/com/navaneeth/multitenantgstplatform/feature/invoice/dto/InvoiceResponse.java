package com.navaneeth.multitenantgstplatform.feature.invoice.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record InvoiceResponse(

        UUID id,
        UUID tenantId,
        UUID branchId,
        String branchName,
        UUID customerId,
        String customerName,
        String invoiceNumber,
        String financialYear,
        LocalDate invoiceDate,
        String taxType,
        BigDecimal subtotal,
        BigDecimal totalCgst,
        BigDecimal totalSgst,
        BigDecimal totalIgst,
        BigDecimal grandTotal,
        String status,
        String irn,
        List<InvoiceItemResponse> items,
        OffsetDateTime createdAt

) {
    public record InvoiceItemResponse(
            UUID id,
            UUID productId,
            String productName,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal gstRate,
            BigDecimal lineSubtotal,
            BigDecimal lineCgst,
            BigDecimal lineSgst,
            BigDecimal lineIgst,
            BigDecimal lineTotal
    ) {
    }
}