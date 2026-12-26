package com.navaneeth.multitenantgstplatform.feature.master.hsncode;

import com.navaneeth.multitenantgstplatform.feature.master.hsncode.dto.CreateHsnCodeRequest;
import com.navaneeth.multitenantgstplatform.feature.master.hsncode.dto.HsnCodeResponse;
import com.navaneeth.multitenantgstplatform.feature.master.hsncode.dto.UpdateHsnCodeRequest;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface HsnCodeMapper {

    @Mapping(target = "gstRate", ignore = true)
    HsnCode toEntity(CreateHsnCodeRequest request);

    @Mapping(source = "gstRate.id", target = "gstRateId")
    @Mapping(source = "gstRate.ratePercent", target = "gstRatePercent")
    HsnCodeResponse toResponse(HsnCode hsnCode);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "gstRate", ignore = true)
    void updateHsnCode(
            UpdateHsnCodeRequest request,
            @MappingTarget HsnCode hsnCode
    );
}