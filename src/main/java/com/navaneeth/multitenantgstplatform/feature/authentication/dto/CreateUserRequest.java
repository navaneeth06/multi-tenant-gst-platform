package com.navaneeth.multitenantgstplatform.feature.authentication.dto;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateUserRequest {

    @NotBlank
    @Size(max = 255)
    private String name;

    @NotBlank
    @Email
    @Size(max = 255)
    private String email;

    @NotBlank
    @Size(max = 255)
    private String username;

    @NotBlank
    @Size(min = 8, max = 72)
    private String password;

    // Roles this user gets — always resolved and validated within the
    // CALLER's own tenant server-side, never a client-supplied tenantId.
    private List<UUID> roleIds;

    // Branches (within that same tenant) this user is granted access to.
    private List<UUID> branchIds;
}