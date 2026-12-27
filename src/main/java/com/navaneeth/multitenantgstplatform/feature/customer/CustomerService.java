package com.navaneeth.multitenantgstplatform.feature.customer;

import com.navaneeth.multitenantgstplatform.common.response.PageResponse;
import com.navaneeth.multitenantgstplatform.feature.customer.dto.CreateCustomerRequest;
import com.navaneeth.multitenantgstplatform.feature.customer.dto.CustomerResponse;
import com.navaneeth.multitenantgstplatform.feature.customer.dto.UpdateCustomerRequest;

import java.util.UUID;

public interface CustomerService {

    CustomerResponse createCustomer(CreateCustomerRequest request);

    PageResponse<CustomerResponse> getCustomers(String search, int page, int size);

    CustomerResponse getCustomer(UUID id);

    CustomerResponse updateCustomer(UUID id, UpdateCustomerRequest request);

    void deleteCustomer(UUID id);
}