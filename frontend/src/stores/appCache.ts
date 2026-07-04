import { defineStore } from 'pinia';

const STORAGE_KEY = 'yunxi_app_cache_v1';
const CACHE_VERSION = 2;
const CACHE_MAX_AGE = 1000 * 60 * 60 * 24;

type CacheMap = Record<string, unknown>;
interface PersistedCache {
  version?: number;
  savedAt?: number;
  entries?: CacheMap;
}

function readCache(): CacheMap {
  try {
    const rawValue = window.localStorage.getItem(STORAGE_KEY);
    if (!rawValue) {
      return {};
    }
    const parsed = JSON.parse(rawValue) as CacheMap | PersistedCache;
    if (parsed && typeof parsed === 'object' && 'entries' in parsed) {
      const persisted = parsed as PersistedCache;
      if (persisted.version !== CACHE_VERSION || Date.now() - (persisted.savedAt || 0) > CACHE_MAX_AGE) {
        window.localStorage.removeItem(STORAGE_KEY);
        return {};
      }
      return persisted.entries || {};
    }
    return parsed as CacheMap;
  } catch {
    return {};
  }
}

function writeCache(cache: CacheMap) {
  try {
    window.localStorage.setItem(
      STORAGE_KEY,
      JSON.stringify({
        version: CACHE_VERSION,
        savedAt: Date.now(),
        entries: cache
      })
    );
  } catch {
    // 缓存只用于减少页面闪动，写入失败时退回实时接口。
  }
}

export const useAppCacheStore = defineStore('appCache', {
  state: () => ({
    hydrated: false,
    entries: {} as CacheMap
  }),
  actions: {
    hydrate() {
      if (this.hydrated || typeof window === 'undefined') {
        return;
      }
      this.entries = readCache();
      this.hydrated = true;
    },
    get<T>(key: string): T | null {
      this.hydrate();
      return (this.entries[key] as T | undefined) ?? null;
    },
    set<T>(key: string, value: T) {
      this.entries[key] = value;
      writeCache(this.entries);
    },
    remove(key: string) {
      delete this.entries[key];
      writeCache(this.entries);
    }
  }
});
