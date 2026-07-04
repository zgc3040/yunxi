import { defineStore } from 'pinia';
import type { AiToolInputField } from '@/api/ai';
import type { TemplateGroup } from '@/api/template';

const STORAGE_KEY = 'yunxi_tool_cache_v1';
const TEMPLATE_GROUPS_STORAGE_KEY = 'yunxi_template_groups_cache_v1';
const CACHE_VERSION = 3;
const CACHE_MAX_AGE = 1000 * 60 * 60 * 24;

export interface CachedToolDetail {
  code: string;
  name: string;
  description: string;
  icon: string;
  category: string;
  inputSchema: AiToolInputField[];
}

type PartialToolDetail = Partial<CachedToolDetail> & { code: string };
interface PersistedCache<T> {
  version?: number;
  savedAt?: number;
  entries?: T;
}

function readPersisted<T>(key: string, fallback: T) {
  try {
    const rawValue = window.localStorage.getItem(key);
    if (!rawValue) {
      return fallback;
    }
    const parsed = JSON.parse(rawValue) as T | PersistedCache<T>;
    if (typeof parsed === 'object' && parsed && 'entries' in parsed) {
      if (parsed.version !== CACHE_VERSION || Date.now() - (parsed.savedAt || 0) > CACHE_MAX_AGE) {
        window.localStorage.removeItem(key);
        return fallback;
      }
      return parsed.entries || fallback;
    }
    return parsed as T;
  } catch {
    return fallback;
  }
}

function writePersisted<T>(key: string, entries: T) {
  try {
    window.localStorage.setItem(
      key,
      JSON.stringify({
        version: CACHE_VERSION,
        savedAt: Date.now(),
        entries
      })
    );
  } catch {
    // 缓存只用于首屏展示，写入失败不影响工具本身使用。
  }
}

function readCachedTools() {
  return readPersisted<Record<string, CachedToolDetail>>(STORAGE_KEY, {});
}

function writeCachedTools(tools: Record<string, CachedToolDetail>) {
  writePersisted(STORAGE_KEY, tools);
}

function readTemplateGroups() {
  return readPersisted<Record<string, TemplateGroup[]>>(TEMPLATE_GROUPS_STORAGE_KEY, {});
}

function writeTemplateGroups(groups: Record<string, TemplateGroup[]>) {
  writePersisted(TEMPLATE_GROUPS_STORAGE_KEY, groups);
}

export const useToolCacheStore = defineStore('toolCache', {
  state: () => ({
    hydrated: false,
    tools: {} as Record<string, CachedToolDetail>,
    templateGroups: {} as Record<string, TemplateGroup[]>
  }),
  actions: {
    hydrate() {
      if (this.hydrated || typeof window === 'undefined') {
        return;
      }
      this.tools = readCachedTools();
      this.templateGroups = readTemplateGroups();
      this.hydrated = true;
    },
    upsertTool(tool: PartialToolDetail) {
      if (!tool.code) {
        return;
      }
      const previous = this.tools[tool.code];
      this.tools[tool.code] = {
        code: tool.code,
        name: tool.name ?? previous?.name ?? '',
        description: tool.description ?? previous?.description ?? '',
        icon: tool.icon ?? previous?.icon ?? '',
        category: tool.category ?? previous?.category ?? '',
        inputSchema: tool.inputSchema ?? previous?.inputSchema ?? []
      };
      writeCachedTools(this.tools);
    },
    upsertTools(tools: PartialToolDetail[]) {
      tools.forEach((tool) => this.upsertTool(tool));
    },
    getTool(code: string) {
      this.hydrate();
      return this.tools[code];
    },
    setTemplateGroups(keyword: string, groups: TemplateGroup[]) {
      const cacheKey = keyword.trim();
      this.templateGroups[cacheKey] = groups;
      writeTemplateGroups(this.templateGroups);
    },
    getTemplateGroups(keyword: string) {
      this.hydrate();
      return this.templateGroups[keyword.trim()] || [];
    }
  }
});
