package com.navaneeth.multitenantgstplatform.feature.invoice.service;

import com.navaneeth.multitenantgstplatform.feature.authorization.service.UserBranchAccessService;
import org.springframework.http.HttpStatus;
import com.navaneeth.multitenantgstplatform.common.exception.AppException;
import com.navaneeth.multitenantgstplatform.feature.authentication.entity.User;
import com.navaneeth.multitenantgstplatform.feature.authentication.repository.UserRepository;
import com.navaneeth.multitenantgstplatform.feature.branch.entity.Branch;
import com.navaneeth.multitenantgstplatform.feature.branch.repository.BranchRepository;
import com.navaneeth.multitenantgstplatform.feature.customer.entity.Customer;
import com.navaneeth.multitenantgstplatform.feature.customer.repository.CustomerRepository;
import com.navaneeth.multitenantgstplatform.feature.einvoice.entity.OutboxEvent;
import com.navaneeth.multitenantgstplatform.feature.einvoice.repository.OutboxEventRepository;
import com.navaneeth.multitenantgstplatform.feature.gstregistration.entity.GSTRegistration;
import com.navaneeth.multitenantgstplatform.feature.invoice.dto.CreateInvoiceRequest;
import com.navaneeth.multitenantgstplatform.feature.invoice.dto.InvoiceResponse;
import com.navaneeth.multitenantgstplatform.feature.invoice.entity.GstInvoiceCounter;
import com.navaneeth.multitenantgstplatform.feature.invoice.entity.Invoice;
import com.navaneeth.multitenantgstplatform.feature.invoice.entity.InvoiceItem;
import com.navaneeth.multitenantgstplatform.feature.invoice.mapper.InvoiceMapper;
import com.navaneeth.multitenantgstplatform.feature.invoice.repository.GstInvoiceCounterRepository;
import com.navaneeth.multitenantgstplatform.feature.invoice.repository.InvoiceRepository;
import com.navaneeth.multitenantgstplatform.feature.product.entity.Product;
import com.navaneeth.multitenantgstplatform.feature.product.repository.ProductRepository;
import com.navaneeth.multitenantgstplatform.infrastructure.security.SecurityContextService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.Month;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InvoiceServiceImpl implements InvoiceService {

    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final int MAX_IDEMPOTENCY_KEY_LENGTH = 200;

    private final InvoiceRepository invoiceRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final GstInvoiceCounterRepository counterRepository;
    private final BranchRepository branchRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final UserBranchAccessService userBranchAccessService;
    private final TaxCalculationService taxCalculationService;
    private final InvoiceMapper invoiceMapper;
    private final SecurityContextService securityContextService;

    @Override
    @Transactional
    public InvoiceResponse createInvoice(CreateInvoiceRequest request, String idempotencyKey) {

        UUID tenantId = getCurrentTenantId();

        Branch branch = branchRepository.findByIdAndTenantId(request.branchId(), tenantId)
                .orElseThrow(() -> new AppException("Branch not found for this tenant", HttpStatus.NOT_FOUND));
        requireBranchAccess(branch.getId());

        String key = normalizeIdempotencyKey(idempotencyKey);

        // Fast path for retries; re-checked below once the counter is locked.
        Optional<Invoice> existing = findByIdempotencyKey(tenantId, key);
        if (existing.isPresent()) {
            return toAccessibleResponse(existing.get());
        }

        Customer customer = customerRepository.findByIdAndTenantId(request.customerId(), tenantId)
                .orElseThrow(() -> new AppException("Customer not found for this tenant", HttpStatus.NOT_FOUND));

        User createdBy = userRepository.findById(securityContextService.getCurrentUserId())
                .orElseThrow(() -> new AppException("Authenticated user not found", HttpStatus.UNAUTHORIZED));

        Invoice.TaxType taxType = taxCalculationService.determineTaxType(
                customer.getState().getId(),
                branch.getGstRegistration().getState().getId()
        );

        // --- Build line items first (pure computation, no DB writes yet) ---
        List<InvoiceItem> invoiceItems = new ArrayList<>();
        List<TaxCalculationService.LineItemTax> lineTaxes = new ArrayList<>();

        for (CreateInvoiceRequest.InvoiceItemRequest itemRequest : request.items()) {

            Product product = productRepository.findByIdAndTenantId(itemRequest.productId(), tenantId)
                    .orElseThrow(() -> new AppException("Product not found for this tenant", HttpStatus.NOT_FOUND));

            TaxCalculationService.LineItemTax lineTax = taxCalculationService.calculateLineItem(
                    itemRequest.quantity(),
                    product.getPrice(),
                    product.getGstRate().getRatePercent(),
                    taxType
            );

            InvoiceItem invoiceItem = InvoiceItem.builder()
                    .product(product)
                    .quantity(itemRequest.quantity())
                    .unitPrice(product.getPrice())              // snapshotted
                    .gstRate(product.getGstRate().getRatePercent())  // snapshotted
                    .lineSubtotal(lineTax.lineSubtotal())
                    .lineCgst(lineTax.lineCgst())
                    .lineSgst(lineTax.lineSgst())
                    .lineIgst(lineTax.lineIgst())
                    .lineTotal(lineTax.lineTotal())
                    .build();

            invoiceItems.add(invoiceItem);
            lineTaxes.add(lineTax);
        }

        TaxCalculationService.InvoiceTax invoiceTax =
                taxCalculationService.calculateInvoiceTotals(lineTaxes, taxType);

        // --- THE CENTERPIECE: lock the counter, get the next number,
        //     all inside this one transaction ---
        LocalDate invoiceDate = LocalDate.now(INDIA);
        String financialYear = resolveFinancialYear(invoiceDate);
        GSTRegistration gstRegistration = branch.getGstRegistration();
        GstInvoiceCounter counter = lockCounter(gstRegistration.getId(), financialYear);

        // A duplicate request running in parallel waits on the lock above, so
        // by now the original invoice is committed and visible: return it
        // before using up a number.
        existing = findByIdempotencyKey(tenantId, key);
        if (existing.isPresent()) {
            return toAccessibleResponse(existing.get());
        }

        int nextNumber = counter.getLastInvoiceNumber() + 1;
        counter.setLastInvoiceNumber(nextNumber);
        String invoiceNumber = "INV-%s-%04d".formatted(financialYear.substring(0, 4), nextNumber);

        Invoice invoice = Invoice.builder()
                .tenant(branch.getTenant())
                .branch(branch)
                .gstRegistration(gstRegistration)
                .customer(customer)
                .invoiceNumber(invoiceNumber)
                .financialYear(financialYear)
                .invoiceDate(invoiceDate)
                .taxType(taxType)
                .subtotal(invoiceTax.subtotal())
                .totalCgst(invoiceTax.totalCgst())
                .totalSgst(invoiceTax.totalSgst())
                .totalIgst(invoiceTax.totalIgst())
                .grandTotal(invoiceTax.grandTotal())
                .status(Invoice.InvoiceStatus.PENDING_IRN)
                .idempotencyKey(key)
                .createdBy(createdBy)
                .build();

        invoiceItems.forEach(item -> item.setInvoice(invoice));
        invoice.setItems(invoiceItems);

        Invoice saved = invoiceRepository.saveAndFlush(invoice);   // cascades items; flush fills createdAt

        // Same transaction as the invoice, so every saved invoice is registered by OutboxWorker.
        outboxEventRepository.save(OutboxEvent.invoiceCreated(saved.getId()));

        // TODO: insert audit_logs row here (Module 12) — same transaction

        return invoiceMapper.toResponse(saved);
    }

    /**
     * Locks the counter row for this GSTIN and financial year until the
     * transaction ends. The row is created first if needed, so even the very
     * first invoice of a year has something to lock.
     */
    private GstInvoiceCounter lockCounter(UUID gstRegistrationId, String financialYear) {
        counterRepository.createIfAbsent(gstRegistrationId, financialYear);
        return counterRepository.findForUpdate(gstRegistrationId, financialYear)
                .orElseThrow(() -> new IllegalStateException("Invoice counter row is missing"));
    }

    private Optional<Invoice> findByIdempotencyKey(UUID tenantId, String key) {
        return key == null
                ? Optional.empty()
                : invoiceRepository.findByTenantIdAndIdempotencyKey(tenantId, key);
    }

    private String normalizeIdempotencyKey(String key) {
        if (!StringUtils.hasText(key)) {
            return null;
        }
        if (key.length() > MAX_IDEMPOTENCY_KEY_LENGTH) {
            throw new AppException("Idempotency-Key is too long", HttpStatus.BAD_REQUEST);
        }
        return key;
    }

    /**
     * Indian financial year: April 1 – March 31. Format: "2026-2027".
     */
    private String resolveFinancialYear(LocalDate date) {
        int startYear = date.getMonth().compareTo(Month.APRIL) >= 0
                ? date.getYear()
                : date.getYear() - 1;
        return startYear + "-" + (startYear + 1);
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceResponse getInvoice(UUID id) {
        UUID tenantId = getCurrentTenantId();
        Invoice invoice = invoiceRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new AppException("Invoice not found", HttpStatus.NOT_FOUND));
        return toAccessibleResponse(invoice);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InvoiceResponse> getInvoices(UUID branchId) {
        UUID tenantId = getCurrentTenantId();
        if (branchId != null) {
            requireBranchAccess(branchId);
        }

        List<Invoice> invoices = branchId != null
                ? invoiceRepository.findByTenantIdAndBranchId(tenantId, branchId)
                : invoiceRepository.findByTenantIdAndAccessibleTo(
                        tenantId, securityContextService.getCurrentUserId());
        return invoices.stream().map(invoiceMapper::toResponse).toList();
    }

    private void requireBranchAccess(UUID branchId) {
        if (!userBranchAccessService.hasAccess(securityContextService.getCurrentUserId(), branchId)) {
            throw new AppException("You don't have access to this branch", HttpStatus.FORBIDDEN);
        }
    }

    private InvoiceResponse toAccessibleResponse(Invoice invoice) {
        requireBranchAccess(invoice.getBranch().getId());
        return invoiceMapper.toResponse(invoice);
    }

    private UUID getCurrentTenantId() {
        UUID tenantId = securityContextService.getCurrentTenantId();
        if (tenantId == null) {
            throw new AppException("No authenticated tenant context", HttpStatus.FORBIDDEN);
        }
        return tenantId;
    }
}