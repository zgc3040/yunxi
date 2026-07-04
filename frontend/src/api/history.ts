import { http, type ApiResult } from './http';

export interface PageResponse<T> {
  page: number;
  pageSize: number;
  total: number;
  records: T[];
}

export interface HistorySummary {
  id: number;
  toolCode: string;
  toolIcon?: string;
  title: string;
  status: string;
  createdAt: string;
}

export interface HistoryDetail extends HistorySummary {
  inputContent: string;
  outputContent: string;
  modelName: string;
  tokenUsage: number;
  errorMessage?: string;
  updatedAt: string;
}

export function getHistory(page = 1, pageSize = 20) {
  return http.get<unknown, ApiResult<PageResponse<HistorySummary>>>('/history', {
    params: { page, pageSize }
  });
}

export function getHistoryDetail(id: number | string) {
  return http.get<unknown, ApiResult<HistoryDetail>>(`/history/${id}`);
}

export function deleteHistory(id: number | string) {
  return http.delete<unknown, ApiResult<null>>(`/history/${id}`);
}
