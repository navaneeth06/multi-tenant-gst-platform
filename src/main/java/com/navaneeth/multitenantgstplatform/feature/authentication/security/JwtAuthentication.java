package com.navaneeth.multitenantgstplatform.feature.authentication.security;

import java.util.UUID;

public record JwtAuthentication(
        UUID userId,
        UUID tenantId
) {
}
