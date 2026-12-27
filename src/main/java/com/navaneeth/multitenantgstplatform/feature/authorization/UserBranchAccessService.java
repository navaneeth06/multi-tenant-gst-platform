package com.navaneeth.multitenantgstplatform.feature.authorization;

import com.navaneeth.multitenantgstplatform.feature.branch.Branch;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserBranchAccessService {

    private final UserBranchAccessRepository userBranchAccessRepository;

    public boolean hasAccess(UUID userId, UUID branchId) {
        return userBranchAccessRepository.existsByUser_IdAndBranch_Id(userId, branchId);
    }

    public List<Branch> branchesOf(UUID userId) {
        return userBranchAccessRepository.findByUser_Id(userId).stream()
                .map(UserBranchAccess::getBranch)
                .toList();
    }
}