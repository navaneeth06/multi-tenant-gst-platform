package com.navaneeth.multitenantgstplatform.feature.user;

import java.util.Locale;
import com.navaneeth.multitenantgstplatform.feature.authorization.Role;
import com.navaneeth.multitenantgstplatform.feature.authorization.UserBranchAccess;
import com.navaneeth.multitenantgstplatform.feature.tenant.Tenant;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Nullable — NULL means this is a platform-level SUPER_ADMIN (Module 4).
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id")
    private Tenant tenant;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String username;

    @Column(name = "password_hash", nullable = false)
    private String password;

    @Builder.Default
    @Column(nullable = false)
    private Boolean active = true;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    @Builder.Default
    private Set<Role> roles = new HashSet<>();

    @OneToMany(
            mappedBy = "user",
            fetch = FetchType.LAZY,
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @Builder.Default
    private Set<UserBranchAccess> branchAccess = new HashSet<>();

    public boolean isPlatformAdmin() {
        return tenant == null;
    }

    // Platform admins manage tenants and shared data, not a tenant's own records.
    public List<String> permissions() {
        if (isPlatformAdmin()) {
            return List.of();
        }
        return roles.stream()
                .flatMap(role -> role.getPermissions().stream())
                .map(permission -> permission.getModule().getSlug() + ":" + permission.getAction())
                .distinct()
                .toList();
    }

    public boolean canAccessPlatform() {
        return active && (tenant == null || tenant.getActive());
    }

    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    @PrePersist
    @PreUpdate
    void normalizeEmail() {
        email = normalizeEmail(email);
    }

    @CreationTimestamp
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    private OffsetDateTime updatedAt;
}