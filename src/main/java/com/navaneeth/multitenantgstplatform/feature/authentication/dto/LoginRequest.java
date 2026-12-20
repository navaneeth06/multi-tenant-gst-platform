package com.navaneeth.multitenantgstplatform.feature.authentication.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder

public class LoginRequest {
    @NotBlank
    private String email;

    @NotBlank
    private String password;
}
