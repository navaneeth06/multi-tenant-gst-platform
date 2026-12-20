package com.navaneeth.multitenantgstplatform.feature.authentication.dto;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Email;
import lombok.*;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateUserRequest {

    private String name;
    private String username;
    @Email
    @Size(min = 1, max = 255)
    private String email;

    private List<UUID> roleIds;
    private List<UUID> branchIds;
}