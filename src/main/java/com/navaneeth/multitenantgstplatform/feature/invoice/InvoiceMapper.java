package com.navaneeth.multitenantgstplatform.feature.invoice;

import com.navaneeth.multitenantgstplatform.feature.invoice.dto.InvoiceResponse;
import com.navaneeth.multitenantgstplatform.feature.invoice.dto.InvoiceSummaryResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface InvoiceMapper {

    @Mapping(source = "tenant.id", target = "tenantId")
    @Mapping(source = "branch.id", target = "branchId")
    @Mapping(source = "branch.name", target = "branchName")
    @Mapping(source = "customer.id", target = "customerId")
    @Mapping(source = "customer.name", target = "customerName")
    InvoiceResponse toResponse(Invoice invoice);

    @Mapping(source = "branch.id", target = "branchId")
    @Mapping(source = "branch.name", target = "branchName")
    @Mapping(source = "customer.id", target = "customerId")
    @Mapping(source = "customer.name", target = "customerName")
    InvoiceSummaryResponse toSummary(Invoice invoice);

    @Mapping(source = "product.id", target = "productId")
    @Mapping(source = "product.name", target = "productName")
    InvoiceResponse.InvoiceItemResponse toItemResponse(InvoiceItem item);
}