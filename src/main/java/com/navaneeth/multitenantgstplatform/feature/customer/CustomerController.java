package com.navaneeth.multitenantgstplatform.feature.customer;

import com.navaneeth.multitenantgstplatform.common.response.PageResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import com.navaneeth.multitenantgstplatform.common.factory.ApiResponseFactory;
import com.navaneeth.multitenantgstplatform.common.response.ApiResponse;
import com.navaneeth.multitenantgstplatform.feature.customer.dto.CreateCustomerRequest;
import com.navaneeth.multitenantgstplatform.feature.customer.dto.CustomerResponse;
import com.navaneeth.multitenantgstplatform.feature.customer.dto.UpdateCustomerRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {

    private final CustomerService customerService;
    private final ApiResponseFactory apiResponseFactory;

    public CustomerController(
            CustomerService customerService,
            ApiResponseFactory apiResponseFactory
    ) {
        this.customerService = customerService;
        this.apiResponseFactory = apiResponseFactory;
    }


    @PreAuthorize("hasAuthority('customer:add')")
    @PostMapping
    public ResponseEntity<ApiResponse<CustomerResponse>> createCustomer(
            @Valid @RequestBody CreateCustomerRequest request
    ) {

        CustomerResponse response =
                customerService.createCustomer(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        apiResponseFactory.success(
                                response,
                                "Customer created successfully"
                        )
                );
    }


    @PreAuthorize("hasAuthority('customer:view')")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<CustomerResponse>>> getCustomers(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {

        PageResponse<CustomerResponse> response =
                customerService.getCustomers(search, page, size);

        return ResponseEntity.ok(
                apiResponseFactory.success(
                        response,
                        "Customers retrieved successfully"
                )
        );
    }


    @PreAuthorize("hasAuthority('customer:view')")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CustomerResponse>> getCustomer(
            @PathVariable UUID id
    ) {

        CustomerResponse response =
                customerService.getCustomer(id);

        return ResponseEntity.ok(
                apiResponseFactory.success(
                        response,
                        "Customer retrieved successfully"
                )
        );
    }


    @PreAuthorize("hasAuthority('customer:edit')")
    @PatchMapping("/{id}")
    public ResponseEntity<ApiResponse<CustomerResponse>> updateCustomer(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCustomerRequest request
    ) {

        CustomerResponse response =
                customerService.updateCustomer(id, request);

        return ResponseEntity.ok(
                apiResponseFactory.success(
                        response,
                        "Customer updated successfully"
                )
        );
    }


    @PreAuthorize("hasAuthority('customer:delete')")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCustomer(
            @PathVariable UUID id
    ) {

        customerService.deleteCustomer(id);

        return ResponseEntity.ok(
                apiResponseFactory.success(
                        null,
                        "Customer deleted successfully"
                )
        );
    }
}