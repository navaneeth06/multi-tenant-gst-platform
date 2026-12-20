package com.navaneeth.multitenantgstplatform.feature.master.service;

import org.springframework.http.HttpStatus;
import com.navaneeth.multitenantgstplatform.common.exception.AppException;
import com.navaneeth.multitenantgstplatform.feature.master.dto.CreateHsnCodeRequest;
import com.navaneeth.multitenantgstplatform.feature.master.dto.HsnCodeResponse;
import com.navaneeth.multitenantgstplatform.feature.master.dto.UpdateHsnCodeRequest;
import com.navaneeth.multitenantgstplatform.feature.master.entity.GSTRate;
import com.navaneeth.multitenantgstplatform.feature.master.entity.HsnCode;
import com.navaneeth.multitenantgstplatform.feature.master.mapper.HsnCodeMapper;
import com.navaneeth.multitenantgstplatform.feature.master.repository.GSTRateRepository;
import com.navaneeth.multitenantgstplatform.feature.master.repository.HsnCodeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class HsnCodeServiceImpl implements HsnCodeService {

    private final HsnCodeRepository hsnCodeRepository;
    private final GSTRateRepository gstRateRepository;
    private final HsnCodeMapper hsnCodeMapper;

    @Override
    @Transactional
    public HsnCodeResponse createHsnCode(CreateHsnCodeRequest request) {

        if (hsnCodeRepository.existsByCode(request.code())) {
            throw new AppException(
                    "HSN code already exists", HttpStatus.CONFLICT
            );
        }

        HsnCode hsnCode = hsnCodeMapper.toEntity(request);

        if (request.gstRateId() != null) {
            hsnCode.setGstRate(resolveGstRate(request.gstRateId()));
        }

        HsnCode saved = hsnCodeRepository.save(hsnCode);

        return hsnCodeMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<HsnCodeResponse> getHsnCodes() {

        return hsnCodeRepository.findAll()
                .stream()
                .map(hsnCodeMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public HsnCodeResponse getHsnCode(UUID id) {

        HsnCode hsnCode = hsnCodeRepository.findById(id)
                .orElseThrow(() ->
                        new AppException("HSN code not found", HttpStatus.NOT_FOUND)
                );

        return hsnCodeMapper.toResponse(hsnCode);
    }

    @Override
    @Transactional
    public HsnCodeResponse updateHsnCode(UUID id, UpdateHsnCodeRequest request) {

        HsnCode hsnCode = hsnCodeRepository.findById(id)
                .orElseThrow(() ->
                        new AppException("HSN code not found", HttpStatus.NOT_FOUND)
                );

        if (request.code() != null &&
                !request.code().equals(hsnCode.getCode()) &&
                hsnCodeRepository.existsByCodeAndIdNot(request.code(), id)) {

            throw new AppException("HSN code already exists", HttpStatus.CONFLICT);
        }

        hsnCodeMapper.updateHsnCode(request, hsnCode);

        if (request.gstRateId() != null) {
            hsnCode.setGstRate(resolveGstRate(request.gstRateId()));
        }

        HsnCode updated = hsnCodeRepository.save(hsnCode);

        return hsnCodeMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public void deleteHsnCode(UUID id) {

        HsnCode hsnCode = hsnCodeRepository.findById(id)
                .orElseThrow(() ->
                        new AppException("HSN code not found", HttpStatus.NOT_FOUND)
                );

        try {
            hsnCodeRepository.delete(hsnCode);
            hsnCodeRepository.flush(); // force the DELETE now, so an FK violation surfaces here, not later
        } catch (DataIntegrityViolationException e) {
            throw new AppException(
                    "Cannot delete this HSN code — it is still referenced by one or more products", HttpStatus.CONFLICT
            );
        }
    }

    private GSTRate resolveGstRate(UUID gstRateId) {
        return gstRateRepository.findById(gstRateId)
                .orElseThrow(() ->
                        new AppException("GST rate not found", HttpStatus.NOT_FOUND)
                );
    }
}