import { TOKEN_KEY } from '@/stores/auth';
import { http, type ApiResult } from './http';

export interface AiTool {
  code: string;
  name: string;
  description: string;
  icon: string;
  category: string;
  inputSchema: AiToolInputField[];
}

export interface AiToolInputField {
  field: string;
  label: string;
  type: 'input' | 'textarea' | 'select' | 'number';
  required?: boolean;
  placeholder?: string;
  options?: string[];
  defaultValue?: string;
}

export interface GenerateResponse {
  recordId: number;
  content: string;
}

export function getHomeTools() {
  return http.get<unknown, ApiResult<AiTool[]>>('/ai/tools');
}

export function getToolDetail(toolCode: string) {
  return http.get<unknown, ApiResult<AiTool>>(`/ai/tools/${toolCode}`);
}

export function generate(data: { toolCode: string; input: Record<string, unknown> }) {
  return http.post<unknown, ApiResult<GenerateResponse>>('/ai/generate', data, {
    timeout: 180_000
  });
}

export interface GenerateStreamHandlers {
  onRecord?: (recordId: number) => void;
  onChunk?: (chunk: string) => void;
  onDone?: (recordId?: number) => void;
  onError?: (message: string) => void;
}

export async function generateStream(
  data: { toolCode: string; input: Record<string, unknown> },
  handlers: GenerateStreamHandlers,
  signal?: AbortSignal
) {
  const token = localStorage.getItem(TOKEN_KEY);
  const baseUrl = import.meta.env.VITE_API_BASE_URL || '';
  const response = await fetch(`${baseUrl}/ai/generate/stream`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'text/event-stream',
      ...(token ? { Authorization: `Bearer ${token}` } : {})
    },
    body: JSON.stringify(data),
    signal
  });

  if (response.status === 401) {
    localStorage.removeItem(TOKEN_KEY);
    window.location.href = '/login';
    throw new Error('请先登录');
  }
  if (!response.ok || !response.body) {
    throw new Error('生成失败，请稍后重试');
  }

  const reader = response.body.getReader();
  const decoder = new TextDecoder('utf-8');
  let buffer = '';
  let streamError = '';

  const consumeEvent = (rawEvent: string) => {
    const lines = rawEvent.split(/\r?\n/);
    let eventName = 'message';
    const dataLines: string[] = [];
    for (const line of lines) {
      if (line.startsWith('event:')) {
        eventName = line.slice(6).trim();
      } else if (line.startsWith('data:')) {
        dataLines.push(line.slice(5).trimStart());
      }
    }
    const payload = dataLines.join('\n');
    if (!payload) {
      return;
    }
    if (eventName === 'record') {
      const recordId = Number(payload);
      if (Number.isFinite(recordId)) {
        handlers.onRecord?.(recordId);
      }
      return;
    }
    if (eventName === 'chunk') {
      handlers.onChunk?.(payload);
      return;
    }
    if (eventName === 'done') {
      const recordId = Number(payload);
      handlers.onDone?.(Number.isFinite(recordId) ? recordId : undefined);
      return;
    }
    if (eventName === 'error') {
      streamError = payload || '生成失败，请稍后重试';
      handlers.onError?.(streamError);
    }
  };

  try {
    while (true) {
      const { value, done } = await reader.read();
      if (done) {
        break;
      }
      buffer += decoder.decode(value, { stream: true });
      const events = buffer.split(/\r?\n\r?\n/);
      buffer = events.pop() || '';
      events.forEach(consumeEvent);
      if (streamError) {
        break;
      }
    }

    buffer += decoder.decode();
    if (buffer.trim()) {
      consumeEvent(buffer);
    }
    if (streamError) {
      throw new Error(streamError);
    }
  } catch (err) {
    // 安全修复：组件卸载触发的 AbortError 不当作错误冒泡
    if (err instanceof DOMException && err.name === 'AbortError') {
      return;
    }
    if (err instanceof Error && err.message) {
      throw err;
    }
    throw new Error('生成失败，请稍后重试');
  } finally {
    try {
      reader.releaseLock();
    } catch {
      // 已释放时忽略
    }
  }
}
