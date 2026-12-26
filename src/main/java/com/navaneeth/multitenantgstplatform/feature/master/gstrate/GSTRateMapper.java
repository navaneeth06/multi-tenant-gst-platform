package com.navaneeth.multitenantgstplatform.feature.master.gstrate;

import com.navaneeth.multitenantgstplatform.feature.master.gstrate.dto.CreateGSTRateRequest;
import com.navaneeth.multitenantgstplatform.feature.master.gstrate.dto.GSTRateResponse;
import com.navaneeth.multitenantgstplatform.feature.master.gstrate.dto.UpdateGSTRateRequest;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface GSTRateMapper {

    @Mapping(target = "active", ignore = true)
    GSTRate toEntity(CreateGSTRateRequest request);

    GSTRateResponse toResponse(GSTRate gstRate);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateGSTRate(
            UpdateGSTRateRequest request,
            @MappingTarget GSTRate gstRate
    );
}