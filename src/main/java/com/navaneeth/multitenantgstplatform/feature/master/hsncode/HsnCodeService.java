package com.navaneeth.multitenantgstplatform.feature.master.hsncode;

import com.navaneeth.multitenantgstplatform.feature.master.hsncode.dto.CreateHsnCodeRequest;
import com.navaneeth.multitenantgstplatform.feature.master.hsncode.dto.HsnCodeResponse;
import com.navaneeth.multitenantgstplatform.feature.master.hsncode.dto.UpdateHsnCodeRequest;

import java.util.List;
import java.util.UUID;

public interface HsnCodeService {

    HsnCodeResponse createHsnCode(CreateHsnCodeRequest request);

    List<HsnCodeResponse> getHsnCodes();

    HsnCodeResponse getHsnCode(UUID id);

    HsnCodeResponse updateHsnCode(UUID id, UpdateHsnCodeRequest request);

    void deleteHsnCode(UUID id);
}