package com.yunxi.ai.module.generation;

import com.yunxi.ai.common.api.ErrorCode;
import com.yunxi.ai.common.exception.BusinessException;
import com.yunxi.ai.common.security.CurrentUser;
import com.yunxi.ai.module.generation.dto.GenerationRecordDetailResponse;
import com.yunxi.ai.module.generation.dto.GenerationRecordSummaryResponse;
import com.yunxi.ai.module.generation.dto.PageResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class HistoryService {

    private final GenerationRecordRepository generationRecordRepository;

    public HistoryService(GenerationRecordRepository generationRecordRepository) {
        this.generationRecordRepository = generationRecordRepository;
    }

    public PageResponse<GenerationRecordSummaryResponse> page(int page, int pageSize) {
        Long userId = requireUserId();
        int safePage = Math.max(page, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 50);
        int offset = (safePage - 1) * safePageSize;

        long total = generationRecordRepository.countByUserId(userId);
        List<GenerationRecord> records = generationRecordRepository.findPageByUserId(userId, offset, safePageSize);
        List<GenerationRecordSummaryResponse> responses = new ArrayList<GenerationRecordSummaryResponse>();
        for (GenerationRecord record : records) {
            responses.add(toSummaryResponse(record));
        }
        return new PageResponse<GenerationRecordSummaryResponse>(safePage, safePageSize, total, responses);
    }

    public GenerationRecordDetailResponse detail(Long id) {
        Long userId = requireUserId();
        GenerationRecord record = generationRecordRepository.findByIdAndUserId(id, userId);
        if (record == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return toDetailResponse(record);
    }

    public void delete(Long id) {
        Long userId = requireUserId();
        boolean deleted = generationRecordRepository.deleteByIdAndUserId(id, userId);
        if (!deleted) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
    }

    private Long requireUserId() {
        Long userId = CurrentUser.getUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return userId;
    }

    private GenerationRecordSummaryResponse toSummaryResponse(GenerationRecord record) {
        GenerationRecordSummaryResponse response = new GenerationRecordSummaryResponse();
        response.setId(record.getId());
        response.setToolCode(record.getToolCode());
        response.setToolIcon(record.getToolIcon());
        response.setTitle(record.getTitle());
        response.setStatus(record.getStatus());
        response.setCreatedAt(record.getCreatedAt());
        return response;
    }

    private GenerationRecordDetailResponse toDetailResponse(GenerationRecord record) {
        GenerationRecordDetailResponse response = new GenerationRecordDetailResponse();
        response.setId(record.getId());
        response.setToolCode(record.getToolCode());
        response.setToolIcon(record.getToolIcon());
        response.setTitle(record.getTitle());
        response.setInputContent(record.getInputContent());
        response.setOutputContent(record.getOutputContent());
        response.setModelName(record.getModelName());
        response.setTokenUsage(record.getTokenUsage());
        response.setStatus(record.getStatus());
        response.setErrorMessage(record.getErrorMessage());
        response.setCreatedAt(record.getCreatedAt());
        response.setUpdatedAt(record.getUpdatedAt());
        return response;
    }
}
