package com.navaneeth.multitenantgstplatform.feature.invoice;

import org.springframework.security.access.prepost.PreAuthorize;
import com.navaneeth.multitenantgstplatform.common.factory.ApiResponseFactory;
import com.navaneeth.multitenantgstplatform.common.response.ApiResponse;
import com.navaneeth.multitenantgstplatform.common.response.PageResponse;
import com.navaneeth.multitenantgstplatform.feature.invoice.dto.CreateInvoiceRequest;
import com.navaneeth.multitenantgstplatform.feature.invoice.dto.InvoiceBranchResponse;
import com.navaneeth.multitenantgstplatform.feature.invoice.dto.InvoiceResponse;
import com.navaneeth.multitenantgstplatform.feature.invoice.dto.InvoiceSummaryResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;
    private final ApiResponseFactory apiResponseFactory;

    public InvoiceController(
            InvoiceService invoiceService,
            ApiResponseFactory apiResponseFactory
    ) {
        this.invoiceService = invoiceService;
        this.apiResponseFactory = apiResponseFactory;
    }


    @PreAuthorize("hasAuthority('invoice:add')")
    @PostMapping
    public ResponseEntity<ApiResponse<InvoiceResponse>> createInvoice(
            @Valid @RequestBody CreateInvoiceRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey
    ) {

        InvoiceResponse response =
                invoiceService.createInvoice(request, idempotencyKey);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        apiResponseFactory.success(
                                response,
                                "Invoice created successfully"
                        )
                );
    }


    @PreAuthorize("hasAuthority('invoice:add')")
    @PostMapping("/preview")
    public ResponseEntity<ApiResponse<InvoiceResponse>> previewInvoice(
            @Valid @RequestBody CreateInvoiceRequest request
    ) {
        return ResponseEntity.ok(
                apiResponseFactory.success(invoiceService.previewInvoice(request), "Invoice preview")
        );
    }

    @PreAuthorize("hasAuthority('invoice:view')")
    @GetMapping("/branches")
    public ResponseEntity<ApiResponse<List<InvoiceBranchResponse>>> getBranches() {
        return ResponseEntity.ok(
                apiResponseFactory.success(invoiceService.getBranches(), "Branches retrieved successfully")
        );
    }

    @PreAuthorize("hasAuthority('invoice:view')")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<InvoiceSummaryResponse>>> getInvoices(
            @RequestParam(required = false) UUID branchId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {

        PageResponse<InvoiceSummaryResponse> response =
                invoiceService.getInvoices(branchId, search, page, size);

        return ResponseEntity.ok(
                apiResponseFactory.success(
                        response,
                        "Invoices retrieved successfully"
                )
        );
    }


    @PreAuthorize("hasAuthority('invoice:view')")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<InvoiceResponse>> getInvoice(
            @PathVariable UUID id
    ) {

        InvoiceResponse response =
                invoiceService.getInvoice(id);

        return ResponseEntity.ok(
                apiResponseFactory.success(
                        response,
                        "Invoice retrieved successfully"
                )
        );
    }
}