package com.navaneeth.multitenantgstplatform.feature.authentication.dto;

import jakarta.validation.constraints.NotBlank;

public record RefreshTokenRequest(

        @NotBlank
        String refreshToken

) {
}
