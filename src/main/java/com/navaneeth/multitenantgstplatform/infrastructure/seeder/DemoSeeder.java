package com.navaneeth.multitenantgstplatform.infrastructure.seeder;

import com.navaneeth.multitenantgstplatform.feature.authentication.security.JwtAuthentication;
import com.navaneeth.multitenantgstplatform.feature.authorization.Permission;
import com.navaneeth.multitenantgstplatform.feature.authorization.PermissionRepository;
import com.navaneeth.multitenantgstplatform.feature.authorization.RolePermissionService;
import com.navaneeth.multitenantgstplatform.feature.authorization.RoleService;
import com.navaneeth.multitenantgstplatform.feature.authorization.dto.CreateRoleRequest;
import com.navaneeth.multitenantgstplatform.feature.authorization.dto.RolePermissionRequest;
import com.navaneeth.multitenantgstplatform.feature.branch.BranchService;
import com.navaneeth.multitenantgstplatform.feature.branch.dto.CreateBranchRequest;
import com.navaneeth.multitenantgstplatform.feature.customer.CustomerService;
import com.navaneeth.multitenantgstplatform.feature.customer.dto.CreateCustomerRequest;
import com.navaneeth.multitenantgstplatform.feature.gstregistration.GSTRegistrationService;
import com.navaneeth.multitenantgstplatform.feature.gstregistration.dto.CreateGSTRegistrationRequest;
import com.navaneeth.multitenantgstplatform.feature.invoice.InvoiceService;
import com.navaneeth.multitenantgstplatform.feature.invoice.dto.CreateInvoiceRequest;
import com.navaneeth.multitenantgstplatform.feature.invoice.dto.CreateInvoiceRequest.InvoiceItemRequest;
import com.navaneeth.multitenantgstplatform.feature.master.gstrate.GSTRateService;
import com.navaneeth.multitenantgstplatform.feature.master.gstrate.dto.CreateGSTRateRequest;
import com.navaneeth.multitenantgstplatform.feature.master.gstrate.dto.GSTRateResponse;
import com.navaneeth.multitenantgstplatform.feature.master.hsncode.HsnCodeService;
import com.navaneeth.multitenantgstplatform.feature.master.hsncode.dto.CreateHsnCodeRequest;
import com.navaneeth.multitenantgstplatform.feature.master.hsncode.dto.HsnCodeResponse;
import com.navaneeth.multitenantgstplatform.feature.master.state.StateService;
import com.navaneeth.multitenantgstplatform.feature.master.unit.UnitService;
import com.navaneeth.multitenantgstplatform.feature.master.unit.dto.CreateUnitRequest;
import com.navaneeth.multitenantgstplatform.feature.master.unit.dto.UnitResponse;
import com.navaneeth.multitenantgstplatform.feature.product.ProductService;
import com.navaneeth.multitenantgstplatform.feature.product.dto.CreateProductRequest;
import com.navaneeth.multitenantgstplatform.feature.tenant.TenantService;
import com.navaneeth.multitenantgstplatform.feature.tenant.dto.CreateTenantRequest;
import com.navaneeth.multitenantgstplatform.feature.user.User;
import com.navaneeth.multitenantgstplatform.feature.user.UserRepository;
import com.navaneeth.multitenantgstplatform.feature.user.UserService;
import com.navaneeth.multitenantgstplatform.feature.user.dto.CreateUserRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class DemoSeeder {

    // Shown on the login page, so anyone can try the app.
    public static final String DEMO_EMAIL = "demo@example.com";
    public static final String DEMO_PASSWORD = "Demo@1234";

    private static final String OWNER_EMAIL = "owner@demo.example.com";
    private static final int INVOICE_COUNT = 24;

    private final TenantService tenantService;
    private final UserRepository userRepository;
    private final PermissionRepository permissionRepository;
    private final RoleService roleService;
    private final RolePermissionService rolePermissionService;
    private final UserService userService;
    private final StateService stateService;
    private final GSTRegistrationService gstRegistrationService;
    private final BranchService branchService;
    private final CustomerService customerService;
    private final GSTRateService gstRateService;
    private final HsnCodeService hsnCodeService;
    private final UnitService unitService;
    private final ProductService productService;
    private final InvoiceService invoiceService;

    @Transactional
    public void seed() {

        Optional<User> demoUser = userRepository.findByEmail(DEMO_EMAIL);
        if (demoUser.isPresent()) {
            // An existing demo keeps its data but gets the permissions of this version.
            demoUser.get().getRoles().forEach(role -> role.setPermissions(demoPermissions()));
            return;
        }

        UUID tenantId = createBusiness();
        User owner = userRepository.findByEmail(OWNER_EMAIL).orElseThrow();

        // The services read the tenant and user from the security context, so act as the owner
        // and every rule (tenant checks, branch access, numbering, outbox) runs as it does for the API.
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new JwtAuthentication(owner.getId(), tenantId), null, List.of()));
        try {
            seedBusinessData();
        } finally {
            SecurityContextHolder.clearContext();
        }

        log.info("Demo business created with {} invoices", INVOICE_COUNT);
    }

    private UUID createBusiness() {

        CreateTenantRequest request = new CreateTenantRequest();
        request.setName("Demo Traders");
        request.setSlug("demo-traders");
        request.setEmail(OWNER_EMAIL);
        // Nobody signs in as the owner; the demo login below has its own limited role.
        request.setAdmin(new CreateTenantRequest.Admin("Demo Owner", OWNER_EMAIL, UUID.randomUUID().toString()));

        return tenantService.createTenant(request).getId();
    }

    private void seedBusinessData() {

        UUID registrationId = gstRegistrationService
                .createRegistration(new CreateGSTRegistrationRequest(stateId("29"), "29ABCDE1234F1Z5"))
                .id();
        List<UUID> branchIds = List.of(
                branchService.createBranch(new CreateBranchRequest("Bengaluru", "MG Road, Bengaluru", registrationId, "560001")).id(),
                branchService.createBranch(new CreateBranchRequest("Mysuru", "Sayyaji Rao Road, Mysuru", registrationId, "570001")).id()
        );

        List<UUID> customerIds = List.of(
                customer("Sharma Electronics", "29AAACS1234A1Z1", "29"),
                customer("Green Leaf Cafe", null, "29"),
                customer("Coastal Stores", "33AAACC5678B1Z2", "33"),
                customer("Pune Office Supplies", "27AAACP9012C1Z3", "27"),
                customer("Capital Traders", null, "07")
        );

        UUID pieces = unit("Pieces", "PCS");
        UUID kilograms = unit("Kilograms", "KG");
        List<UUID> productIds = List.of(
                product("Laptop", "LAP-001", "54999.00", "8471", "18", pieces),
                product("Wireless mouse", "MOU-001", "799.00", "8471", "18", pieces),
                product("Office chair", "CHR-001", "7499.00", "9401", "18", pieces),
                product("Tea leaves", "TEA-001", "450.00", "0902", "5", kilograms),
                product("Coffee beans", "COF-001", "899.00", "0901", "5", kilograms)
        );

        createDemoUser(branchIds);
        createInvoices(branchIds, customerIds, productIds);
    }

    private void createDemoUser(List<UUID> branchIds) {

        UUID roleId = roleService.createRole(new CreateRoleRequest(
                "Demo", "demo", "View everything, create invoices, add and edit customers and products")).id();

        Set<UUID> permissionIds = demoPermissions().stream()
                .map(Permission::getId)
                .collect(Collectors.toSet());
        rolePermissionService.updatePermissions(roleId, new RolePermissionRequest(permissionIds));

        userService.createUser(new CreateUserRequest("Demo User", DEMO_EMAIL, DEMO_PASSWORD, List.of(roleId), branchIds));
    }

    private Set<Permission> demoPermissions() {
        return permissionRepository.findAll().stream()
                .filter(this::allowedForDemo)
                .collect(Collectors.toSet());
    }

    private boolean allowedForDemo(Permission permission) {
        String module = permission.getModule().getSlug();
        String action = permission.getAction();
        return action.equals("view")
                || (module.equals("invoice") && action.equals("add"))
                || ((module.equals("customer") || module.equals("product")) && (action.equals("add") || action.equals("edit")));
    }

    private void createInvoices(List<UUID> branchIds, List<UUID> customerIds, List<UUID> productIds) {

        Random random = new Random(42);

        for (int i = 0; i < INVOICE_COUNT; i++) {

            List<UUID> products = new ArrayList<>(productIds);
            Collections.shuffle(products, random);

            List<InvoiceItemRequest> items = products.subList(0, 1 + random.nextInt(3)).stream()
                    .map(productId -> new InvoiceItemRequest(productId, BigDecimal.valueOf(1 + random.nextInt(5))))
                    .toList();

            invoiceService.createInvoice(new CreateInvoiceRequest(
                    branchIds.get(random.nextInt(branchIds.size())),
                    customerIds.get(random.nextInt(customerIds.size())),
                    items), null);
        }
    }

    private UUID customer(String name, String gstin, String stateCode) {
        return customerService.createCustomer(new CreateCustomerRequest(name, gstin, null, null, null, stateId(stateCode))).id();
    }

    private UUID product(String name, String sku, String price, String hsnCode, String ratePercent, UUID unitId) {
        UUID rateId = gstRate(ratePercent);
        return productService.createProduct(new CreateProductRequest(
                name, sku, new BigDecimal(price), hsnCode(hsnCode, rateId), rateId, unitId)).id();
    }

    // GST rates, HSN codes and units are shared by all businesses, so reuse them if they exist.
    private UUID gstRate(String ratePercent) {
        BigDecimal rate = new BigDecimal(ratePercent);
        return gstRateService.getRates().stream()
                .filter(existing -> existing.ratePercent().compareTo(rate) == 0)
                .findFirst()
                .map(GSTRateResponse::id)
                .orElseGet(() -> gstRateService.createRate(new CreateGSTRateRequest(rate)).id());
    }

    private UUID hsnCode(String code, UUID rateId) {
        return hsnCodeService.getHsnCodes().stream()
                .filter(existing -> existing.code().equals(code))
                .findFirst()
                .map(HsnCodeResponse::id)
                .orElseGet(() -> hsnCodeService.createHsnCode(new CreateHsnCodeRequest(code, null, rateId)).id());
    }

    private UUID unit(String name, String abbreviation) {
        return unitService.getUnits().stream()
                .filter(existing -> existing.name().equals(name))
                .findFirst()
                .map(UnitResponse::id)
                .orElseGet(() -> unitService.createUnit(new CreateUnitRequest(name, abbreviation)).id());
    }

    private UUID stateId(String gstCode) {
        return stateService.getStates().stream()
                .filter(state -> state.gstCode().equals(gstCode))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("States are not seeded; run with --seed=states"))
                .id();
    }
}
