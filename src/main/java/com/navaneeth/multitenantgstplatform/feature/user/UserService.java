package com.navaneeth.multitenantgstplatform.feature.user;

import com.navaneeth.multitenantgstplatform.feature.user.dto.CreateUserRequest;
import com.navaneeth.multitenantgstplatform.feature.user.dto.UpdateUserRequest;
import com.navaneeth.multitenantgstplatform.feature.user.dto.UserResponse;

import java.util.List;
import java.util.UUID;

public interface UserService {
    List<UserResponse> getAllUsers();

    UserResponse createUser(CreateUserRequest request);

    UserResponse updateUser(UUID id, UpdateUserRequest request);

    UserResponse toggleUserStatus(UUID id);

    void grantBranchAccess(UUID userId, UUID branchId);

    void revokeBranchAccess(UUID userId, UUID branchId);
}
