package com.yunxi.ai.module.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunxi.ai.common.api.ErrorCode;
import com.yunxi.ai.common.exception.BusinessException;
import com.yunxi.ai.module.ai.dto.AiToolResponse;
import com.yunxi.ai.module.ai.dto.TemplateGroupResponse;
import com.yunxi.ai.module.ai.dto.TemplateToolResponse;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AiToolService {

    private final AiToolRepository aiToolRepository;
    private final ObjectMapper objectMapper;

    public AiToolService(AiToolRepository aiToolRepository, ObjectMapper objectMapper) {
        this.aiToolRepository = aiToolRepository;
        this.objectMapper = objectMapper;
    }

    public List<AiToolResponse> homeTools() {
        List<AiTool> tools = aiToolRepository.findHomeTools();
        List<AiToolResponse> responses = new ArrayList<AiToolResponse>();
        for (AiTool tool : tools) {
            responses.add(toToolResponse(tool));
        }
        return responses;
    }

    public AiToolResponse toolDetail(String toolCode) {
        AiTool tool = findEnabledTool(toolCode);
        return toToolResponse(tool);
    }

    public List<TemplateGroupResponse> templateGroups(String keyword) {
        List<AiToolCategory> categories = aiToolRepository.findTemplateCategories();
        List<AiTool> tools = aiToolRepository.findTemplateTools(keyword);

        Map<String, TemplateGroupResponse> groupMap = new LinkedHashMap<String, TemplateGroupResponse>();
        for (AiToolCategory category : categories) {
            TemplateGroupResponse group = new TemplateGroupResponse();
            group.setCategoryCode(category.getCode());
            group.setCategoryName(category.getName());
            groupMap.put(category.getCode(), group);
        }

        for (AiTool tool : tools) {
            TemplateGroupResponse group = groupMap.get(tool.getCategory());
            if (group == null) {
                continue;
            }
            group.getTools().add(toTemplateToolResponse(tool));
        }

        List<TemplateGroupResponse> responses = new ArrayList<TemplateGroupResponse>();
        for (TemplateGroupResponse group : groupMap.values()) {
            if (!group.getTools().isEmpty()) {
                responses.add(group);
            }
        }
        return responses;
    }

    public AiToolResponse templateDetail(String toolCode) {
        AiTool tool = findEnabledTool(toolCode);
        return toToolResponse(tool);
    }

    private AiTool findEnabledTool(String toolCode) {
        if (!StringUtils.hasText(toolCode)) {
            throw new BusinessException(ErrorCode.AI_TOOL_NOT_FOUND);
        }
        AiTool tool = aiToolRepository.findEnabledByCode(toolCode.trim());
        if (tool == null) {
            throw new BusinessException(ErrorCode.AI_TOOL_NOT_FOUND);
        }
        return tool;
    }

    private AiToolResponse toToolResponse(AiTool tool) {
        AiToolResponse response = new AiToolResponse();
        response.setCode(tool.getCode());
        response.setName(tool.getName());
        response.setDescription(tool.getDescription());
        response.setIcon(tool.getIcon());
        response.setCategory(tool.getCategory());
        response.setInputSchema(parseInputSchema(tool.getInputSchema()));
        return response;
    }

    private TemplateToolResponse toTemplateToolResponse(AiTool tool) {
        TemplateToolResponse response = new TemplateToolResponse();
        response.setCode(tool.getCode());
        response.setName(tool.getName());
        response.setDescription(tool.getDescription());
        response.setIcon(tool.getIcon());
        return response;
    }

    private JsonNode parseInputSchema(String inputSchema) {
        if (!StringUtils.hasText(inputSchema)) {
            return objectMapper.createArrayNode();
        }
        try {
            return objectMapper.readTree(inputSchema);
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "工具表单配置解析失败");
        }
    }
}
