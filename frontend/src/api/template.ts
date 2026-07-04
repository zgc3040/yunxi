import { http, type ApiResult } from './http';
import type { AiTool } from './ai';

export interface TemplateTool {
  code: string;
  name: string;
  description: string;
  icon: string;
}

export interface TemplateGroup {
  categoryCode: string;
  categoryName: string;
  tools: TemplateTool[];
}

export function getTemplateGroups(keyword = '') {
  return http.get<unknown, ApiResult<TemplateGroup[]>>('/templates/groups', {
    params: { keyword }
  });
}

export function getTemplateDetail(toolCode: string) {
  return http.get<unknown, ApiResult<AiTool>>(`/templates/${toolCode}`);
}
