package com.navaneeth.multitenantgstplatform.feature.invoice.mapper;

import com.navaneeth.multitenantgstplatform.feature.invoice.dto.InvoiceResponse;
import com.navaneeth.multitenantgstplatform.feature.invoice.entity.Invoice;
import com.navaneeth.multitenantgstplatform.feature.invoice.entity.InvoiceItem;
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

    @Mapping(source = "product.id", target = "productId")
    @Mapping(source = "product.name", target = "productName")
    InvoiceResponse.InvoiceItemResponse toItemResponse(InvoiceItem item);
}