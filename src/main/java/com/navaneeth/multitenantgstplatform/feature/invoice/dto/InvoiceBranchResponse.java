package com.navaneeth.multitenantgstplatform.feature.invoice.dto;

import java.util.UUID;

public record InvoiceBranchResponse(
        UUID id,
        String name,
        String gstin
) {
}
