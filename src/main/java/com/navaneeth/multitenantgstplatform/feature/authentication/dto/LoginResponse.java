package com.navaneeth.multitenantgstplatform.feature.authentication.dto;

import com.navaneeth.multitenantgstplatform.feature.user.dto.UserResponse;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class LoginResponse {
    private String accessToken;

    private String refreshToken;

    private String tokenType;

    private long expiresIn;

    private UserResponse user;
    private List<String> permissions;

}
