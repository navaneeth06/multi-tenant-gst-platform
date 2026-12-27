package com.navaneeth.multitenantgstplatform.feature.invoice;

import com.navaneeth.multitenantgstplatform.feature.authorization.UserBranchAccessService;
import org.springframework.http.HttpStatus;
import com.navaneeth.multitenantgstplatform.common.exception.AppException;
import com.navaneeth.multitenantgstplatform.common.response.PageResponse;
import com.navaneeth.multitenantgstplatform.common.response.Paging;
import com.navaneeth.multitenantgstplatform.feature.user.User;
import com.navaneeth.multitenantgstplatform.feature.user.UserRepository;
import com.navaneeth.multitenantgstplatform.feature.branch.Branch;
import com.navaneeth.multitenantgstplatform.feature.branch.BranchRepository;
import com.navaneeth.multitenantgstplatform.feature.customer.Customer;
import com.navaneeth.multitenantgstplatform.feature.customer.CustomerRepository;
import com.navaneeth.multitenantgstplatform.feature.einvoice.OutboxEvent;
import com.navaneeth.multitenantgstplatform.feature.einvoice.OutboxEventRepository;
import com.navaneeth.multitenantgstplatform.feature.invoice.dto.CreateInvoiceRequest;
import com.navaneeth.multitenantgstplatform.feature.invoice.dto.InvoiceBranchResponse;
import com.navaneeth.multitenantgstplatform.feature.invoice.dto.InvoiceResponse;
import com.navaneeth.multitenantgstplatform.feature.invoice.dto.InvoiceSummaryResponse;
import com.navaneeth.multitenantgstplatform.feature.product.Product;
import com.navaneeth.multitenantgstplatform.feature.product.ProductRepository;
import com.navaneeth.multitenantgstplatform.infrastructure.security.SecurityContextService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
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
        Branch branch = findAccessibleBranch(tenantId, request.branchId());
        String key = normalizeIdempotencyKey(idempotencyKey);

        // Fast path for retries; re-checked below once the counter is locked.
        Optional<Invoice> existing = findByIdempotencyKey(tenantId, key);
        if (existing.isPresent()) {
            return toRetryResponse(existing.get(), request);
        }

        Invoice invoice = buildInvoice(tenantId, branch, request);

        User createdBy = userRepository.findById(securityContextService.getCurrentUserId())
                .orElseThrow(() -> new AppException("Authenticated user not found", HttpStatus.UNAUTHORIZED));

        LocalDate invoiceDate = LocalDate.now(INDIA);
        String financialYear = resolveFinancialYear(invoiceDate);
        GstInvoiceCounter counter = lockCounter(branch.getGstRegistration().getId(), financialYear);

        // A duplicate request running in parallel waits on the lock above, so
        // by now the original invoice is committed and visible: return it
        // before using up a number.
        existing = findByIdempotencyKey(tenantId, key);
        if (existing.isPresent()) {
            return toRetryResponse(existing.get(), request);
        }

        int nextNumber = counter.getLastInvoiceNumber() + 1;
        counter.setLastInvoiceNumber(nextNumber);

        invoice.setInvoiceNumber("INV-%s-%04d".formatted(financialYear.substring(0, 4), nextNumber));
        invoice.setFinancialYear(financialYear);
        invoice.setInvoiceDate(invoiceDate);
        invoice.setStatus(Invoice.InvoiceStatus.PENDING_IRN);
        invoice.setIdempotencyKey(key);
        invoice.setCreatedBy(createdBy);

        Invoice saved = invoiceRepository.saveAndFlush(invoice);   // cascades items; flush fills createdAt

        // Same transaction as the invoice, so every saved invoice is registered by OutboxWorker.
        outboxEventRepository.save(OutboxEvent.invoiceCreated(saved.getId()));

        return invoiceMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceResponse previewInvoice(CreateInvoiceRequest request) {
        UUID tenantId = getCurrentTenantId();
        Branch branch = findAccessibleBranch(tenantId, request.branchId());
        return invoiceMapper.toResponse(buildInvoice(tenantId, branch, request));
    }

    private Branch findAccessibleBranch(UUID tenantId, UUID branchId) {
        Branch branch = branchRepository.findByIdAndTenantId(branchId, tenantId)
                .orElseThrow(() -> new AppException("Branch not found for this tenant", HttpStatus.NOT_FOUND));
        requireBranchAccess(branch.getId());
        return branch;
    }

    /**
     * Prices the invoice without saving it. Price and GST rate are copied from
     * the product, so later product changes don't alter the invoice.
     */
    private Invoice buildInvoice(UUID tenantId, Branch branch, CreateInvoiceRequest request) {

        if (branch.getStatus() != Branch.BranchStatus.ACTIVE) {
            throw new AppException("Branch is inactive", HttpStatus.BAD_REQUEST);
        }

        Customer customer = customerRepository.findByIdAndTenantId(request.customerId(), tenantId)
                .orElseThrow(() -> new AppException("Customer not found for this tenant", HttpStatus.NOT_FOUND));

        Invoice.TaxType taxType = taxCalculationService.determineTaxType(
                customer.getState().getId(),
                branch.getGstRegistration().getState().getId()
        );

        List<InvoiceItem> invoiceItems = new ArrayList<>();
        List<TaxCalculationService.LineItemTax> lineTaxes = new ArrayList<>();

        for (CreateInvoiceRequest.InvoiceItemRequest itemRequest : request.items()) {

            Product product = productRepository.findByIdAndTenantId(itemRequest.productId(), tenantId)
                    .orElseThrow(() -> new AppException("Product not found for this tenant", HttpStatus.NOT_FOUND));
            if (!product.isActive()) {
                throw new AppException("Product " + product.getName() + " is inactive", HttpStatus.BAD_REQUEST);
            }

            TaxCalculationService.LineItemTax lineTax = taxCalculationService.calculateLineItem(
                    itemRequest.quantity(),
                    product.getPrice(),
                    product.getGstRate().getRatePercent(),
                    taxType
            );

            invoiceItems.add(InvoiceItem.builder()
                    .product(product)
                    .quantity(itemRequest.quantity())
                    .unitPrice(product.getPrice())
                    .gstRate(product.getGstRate().getRatePercent())
                    .lineSubtotal(lineTax.lineSubtotal())
                    .lineCgst(lineTax.lineCgst())
                    .lineSgst(lineTax.lineSgst())
                    .lineIgst(lineTax.lineIgst())
                    .lineTotal(lineTax.lineTotal())
                    .build());
            lineTaxes.add(lineTax);
        }

        TaxCalculationService.InvoiceTax invoiceTax =
                taxCalculationService.calculateInvoiceTotals(lineTaxes, taxType);

        Invoice invoice = Invoice.builder()
                .tenant(branch.getTenant())
                .branch(branch)
                .gstRegistration(branch.getGstRegistration())
                .customer(customer)
                .taxType(taxType)
                .subtotal(invoiceTax.subtotal())
                .totalCgst(invoiceTax.totalCgst())
                .totalSgst(invoiceTax.totalSgst())
                .totalIgst(invoiceTax.totalIgst())
                .grandTotal(invoiceTax.grandTotal())
                .build();

        invoiceItems.forEach(item -> item.setInvoice(invoice));
        invoice.setItems(invoiceItems);
        return invoice;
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

    /**
     * A retry must describe the invoice the key was first used for. The saved
     * invoice records the branch, customer and lines, so it is compared with
     * the request directly instead of storing a hash of the first request.
     */
    private InvoiceResponse toRetryResponse(Invoice invoice, CreateInvoiceRequest request) {
        requireBranchAccess(invoice.getBranch().getId());

        List<String> savedLines = invoice.getItems().stream()
                .map(item -> line(item.getProduct().getId(), item.getQuantity()))
                .sorted()
                .toList();
        List<String> requestedLines = request.items().stream()
                .map(item -> line(item.productId(), item.quantity()))
                .sorted()
                .toList();

        boolean sameRequest = invoice.getBranch().getId().equals(request.branchId())
                && invoice.getCustomer().getId().equals(request.customerId())
                && savedLines.equals(requestedLines);
        if (!sameRequest) {
            throw new AppException("Idempotency-Key was already used for a different invoice", HttpStatus.CONFLICT);
        }
        return invoiceMapper.toResponse(invoice);
    }

    // Quantities are stored with 4 decimals, so 3 and 3.0000 must compare equal.
    private String line(UUID productId, BigDecimal quantity) {
        return productId + ":" + quantity.stripTrailingZeros().toPlainString();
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
    public PageResponse<InvoiceSummaryResponse> getInvoices(UUID branchId, String search, int page, int size) {
        Pageable pageable = Paging.pageable(page, size, Sort.by("createdAt", "invoiceNumber").descending());
        if (branchId != null) {
            requireBranchAccess(branchId);
        }

        Page<Invoice> invoices = invoiceRepository.search(getCurrentTenantId(), securityContextService.getCurrentUserId(),
                branchId, Paging.searchPattern(search), pageable);
        return PageResponse.of(invoices.map(invoiceMapper::toSummary));
    }

    @Override
    @Transactional(readOnly = true)
    public List<InvoiceBranchResponse> getBranches() {
        return userBranchAccessService.branchesOf(securityContextService.getCurrentUserId()).stream()
                .filter(branch -> branch.getStatus() == Branch.BranchStatus.ACTIVE)
                .map(branch -> new InvoiceBranchResponse(
                        branch.getId(), branch.getName(), branch.getGstRegistration().getGstin()))
                .toList();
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