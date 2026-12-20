package com.navaneeth.multitenantgstplatform.feature.invoice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;
import java.util.UUID;

public record CreateInvoiceRequest(

        @NotNull
        UUID branchId,

        @NotNull
        UUID customerId,

        @NotEmpty
        @Valid
        List<InvoiceItemRequest> items

) {
    public record InvoiceItemRequest(

            @NotNull
            UUID productId,

            @NotNull
            @Positive
            @Digits(integer = 14, fraction = 4)
            java.math.BigDecimal quantity

    ) {
    }
}