package com.navaneeth.multitenantgstplatform.feature.tenant.dto;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CreateTenantRequest {
    @NotBlank
    private String name;

    @NotBlank
    private String slug;

    private String gstin;

    @NotBlank
    private String email;

    private String phone;

    @Valid
    @NotNull
    private Admin admin;

    public record Admin(

            @NotBlank
            @Size(max = 255)
            String name,

            @NotBlank
            @Email
            @Size(max = 255)
            String email,

            @NotBlank
            @Size(min = 8, max = 72)
            String password

    ) {
    }

}