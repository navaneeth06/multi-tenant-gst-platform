package com.navaneeth.multitenantgstplatform.feature.authentication.dto;

import java.util.UUID;

public record JwtTokenData(
        UUID userId,
        UUID tenantId
) {
}
