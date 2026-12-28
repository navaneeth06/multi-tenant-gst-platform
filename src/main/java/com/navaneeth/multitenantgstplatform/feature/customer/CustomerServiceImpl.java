package com.navaneeth.multitenantgstplatform.feature.customer;

import com.navaneeth.multitenantgstplatform.common.response.PageResponse;
import com.navaneeth.multitenantgstplatform.common.response.Paging;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import com.navaneeth.multitenantgstplatform.common.exception.AppException;
import com.navaneeth.multitenantgstplatform.feature.customer.dto.CreateCustomerRequest;
import com.navaneeth.multitenantgstplatform.feature.customer.dto.CustomerResponse;
import com.navaneeth.multitenantgstplatform.feature.customer.dto.UpdateCustomerRequest;
import com.navaneeth.multitenantgstplatform.feature.master.state.State;
import com.navaneeth.multitenantgstplatform.feature.master.state.StateRepository;
import com.navaneeth.multitenantgstplatform.feature.tenant.Tenant;
import com.navaneeth.multitenantgstplatform.feature.tenant.TenantRepository;
import com.navaneeth.multitenantgstplatform.infrastructure.security.SecurityContextService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final TenantRepository tenantRepository;
    private final StateRepository stateRepository;
    private final CustomerMapper customerMapper;
    private final SecurityContextService securityContextService;

    @Override
    @Transactional
    public CustomerResponse createCustomer(CreateCustomerRequest request) {

        UUID tenantId = securityContextService.requireTenantId();

        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new AppException("Tenant not found", HttpStatus.NOT_FOUND));

        State state = stateRepository.findById(request.stateId())
                .orElseThrow(() -> new AppException("State not found", HttpStatus.NOT_FOUND));

        Customer customer = customerMapper.toEntity(request);
        clearBlankFields(customer);
        customer.setTenant(tenant);
        customer.setState(state);

        Customer saved = customerRepository.save(customer);

        return customerMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CustomerResponse> getCustomers(String search, int page, int size) {

        Pageable pageable = Paging.pageable(page, size, Sort.by("name", "id"));

        return PageResponse.of(customerRepository
                .search(securityContextService.requireTenantId(), Paging.searchPattern(search), pageable)
                .map(customerMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse getCustomer(UUID id) {

        UUID tenantId = securityContextService.requireTenantId();

        Customer customer = customerRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new AppException("Customer not found", HttpStatus.NOT_FOUND));

        return customerMapper.toResponse(customer);
    }

    @Override
    @Transactional
    public CustomerResponse updateCustomer(UUID id, UpdateCustomerRequest request) {

        UUID tenantId = securityContextService.requireTenantId();

        Customer customer = customerRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new AppException("Customer not found", HttpStatus.NOT_FOUND));

        customerMapper.updateCustomer(request, customer);
        clearBlankFields(customer);

        if (request.stateId() != null) {
            State state = stateRepository.findById(request.stateId())
                    .orElseThrow(() -> new AppException("State not found", HttpStatus.NOT_FOUND));
            customer.setState(state);
        }

        Customer updated = customerRepository.save(customer);

        return customerMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public void deleteCustomer(UUID id) {

        UUID tenantId = securityContextService.requireTenantId();

        Customer customer = customerRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new AppException("Customer not found", HttpStatus.NOT_FOUND));

        try {
            customerRepository.delete(customer);
            customerRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new AppException(
                    "Cannot delete this customer — they have existing invoices on record", HttpStatus.CONFLICT
            );
        }
    }

    // An empty optional field means "none". On update a missing field leaves the value alone, while an empty one clears it.
    private void clearBlankFields(Customer customer) {
        customer.setGstin(blankToNull(customer.getGstin()));
        customer.setPhone(blankToNull(customer.getPhone()));
        customer.setEmail(blankToNull(customer.getEmail()));
        customer.setAddress(blankToNull(customer.getAddress()));
    }

    private static String blankToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}