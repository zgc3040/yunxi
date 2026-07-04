<template>
  <MobileLayout>
    <header class="history-header">
      <h1>生成记录</h1>
      <button
        class="refresh-button"
        type="button"
        :class="{ spinning: loading }"
        :disabled="loading"
        aria-label="刷新"
        @click="loadHistory(true)"
      >
        <span aria-hidden="true"></span>
      </button>
    </header>

    <div v-if="loading && !records.length" class="state-panel">记录加载中...</div>
    <div v-else-if="!records.length" class="state-panel">
      <p>暂无生成记录</p>
    </div>

    <section v-else class="history-list">
      <article v-for="record in records" :key="record.id" class="history-card">
        <button class="history-main" type="button" @click="openRecord(record)">
          <span class="tool-mark" :class="{ 'has-image': Boolean(record.toolIcon) }">
            <img v-if="record.toolIcon" :src="record.toolIcon" alt="" @error="record.toolIcon = ''" />
            <template v-else>{{ record.title.slice(0, 1) }}</template>
          </span>
          <span class="record-copy">
            <strong>{{ record.title }}</strong>
            <small>{{ formatDate(record.createdAt) }}</small>
          </span>
        </button>
        <button
          class="delete-record-button"
          type="button"
          :disabled="deletingIds.includes(record.id)"
          aria-label="删除记录"
          @click="handleDelete(record)"
        >
          <span aria-hidden="true"></span>
        </button>
      </article>

      <button v-if="hasMore" class="load-more" type="button" :disabled="loading" @click="loadHistory(false)">
        {{ loading ? '加载中...' : '加载更多' }}
      </button>
    </section>
  </MobileLayout>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { deleteHistory, getHistory, type HistorySummary } from '@/api/history';
import MobileLayout from '@/layouts/MobileLayout.vue';
import { useAppCacheStore } from '@/stores/appCache';
import { useAuthStore } from '@/stores/auth';

const router = useRouter();
const appCache = useAppCacheStore();
const authStore = useAuthStore();
const records = ref<HistorySummary[]>([]);
const loading = ref(false);
const page = ref(1);
const pageSize = 10;
const total = ref(0);
const hasMore = ref(false);
const deletingIds = ref<number[]>([]);
const CHAT_TOOL_CODES = ['AI_GIRLFRIEND', 'AI_BOYFRIEND'];

onMounted(() => {
  appCache.hydrate();
  applyCachedHistory();
  loadHistory(true);
});

async function loadHistory(reset: boolean) {
  if (loading.value) {
    return;
  }
  loading.value = true;
  try {
    const nextPage = reset ? 1 : page.value + 1;
    const result = await getHistory(nextPage, pageSize);
    page.value = result.data.page;
    total.value = result.data.total;
    records.value = reset ? result.data.records : [...records.value, ...result.data.records];
    hasMore.value = records.value.length < total.value;
    if (reset) {
      appCache.set(historyCacheKey(), result.data);
    }
  } catch {
    if (reset) {
      if (!records.value.length) {
        records.value = [];
        total.value = 0;
        hasMore.value = false;
      }
    }
  } finally {
    loading.value = false;
  }
}

async function handleDelete(record: HistorySummary) {
  if (deletingIds.value.includes(record.id)) {
    return;
  }
  deletingIds.value = [...deletingIds.value, record.id];
  try {
    await deleteHistory(record.id);
    records.value = records.value.filter((item) => item.id !== record.id);
    total.value = Math.max(0, total.value - 1);
    hasMore.value = records.value.length < total.value;
    appCache.set(historyCacheKey(), {
      page: 1,
      pageSize,
      total: total.value,
      records: records.value.slice(0, pageSize)
    });
  } finally {
    deletingIds.value = deletingIds.value.filter((id) => id !== record.id);
  }
}

function applyCachedHistory() {
  const cachedPage = appCache.get<{ page: number; pageSize: number; total: number; records: HistorySummary[] }>(historyCacheKey());
  if (!cachedPage?.records?.length) {
    return;
  }
  page.value = cachedPage.page;
  total.value = cachedPage.total;
  records.value = cachedPage.records;
  hasMore.value = records.value.length < total.value;
}

function openRecord(record: HistorySummary) {
  if (CHAT_TOOL_CODES.includes(record.toolCode)) {
    router.push(`/generate/${record.toolCode}`);
    return;
  }
  router.push(`/history/${record.id}`);
}

function historyCacheKey() {
  return `history:first-page:${authStore.user?.id || 'guest'}`;
}

function formatDate(value: string) {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

function pad(value: number) {
  return String(value).padStart(2, '0');
}
</script>

<style scoped>
.history-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 18px;
}

.history-header h1 {
  margin: 0;
  font-size: clamp(21px, 6vw, 24px);
  font-weight: 600;
}

.refresh-button {
  display: grid;
  width: clamp(32px, 9vw, 36px);
  height: clamp(32px, 9vw, 36px);
  place-items: center;
  border: 0;
  background: transparent;
  color: var(--app-text);
  padding: 0;
}

.refresh-button span {
  display: block;
  width: clamp(20px, 5.8vw, 23px);
  height: clamp(20px, 5.8vw, 23px);
  background: currentColor;
  mask: url('/icons/refresh-record.svg') center / contain no-repeat;
  -webkit-mask: url('/icons/refresh-record.svg') center / contain no-repeat;
}

.refresh-button.spinning span {
  animation: refresh-spin 0.42s linear infinite;
}

.refresh-button:disabled {
  opacity: 0.72;
}

@keyframes refresh-spin {
  to {
    transform: rotate(360deg);
  }
}

.state-panel {
  display: grid;
  min-height: 220px;
  place-items: center;
  border-radius: 8px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
  color: var(--app-text-muted);
  text-align: center;
}

.state-panel p {
  margin: 0;
}

.history-list {
  display: grid;
  gap: 12px;
}

.history-card {
  display: grid;
  grid-template-columns: minmax(0, 1fr) clamp(40px, 11vw, 46px);
  align-items: stretch;
  border-radius: 8px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
}

.history-main {
  display: grid;
  width: 100%;
  min-height: clamp(74px, 22vw, 84px);
  grid-template-columns: clamp(42px, 12vw, 48px) minmax(0, 1fr);
  align-items: center;
  gap: clamp(9px, 3vw, 12px);
  border: 0;
  border-radius: 8px;
  background: transparent;
  color: var(--app-text);
  padding: clamp(12px, 3.5vw, 14px);
  text-align: left;
}

.delete-record-button {
  display: grid;
  width: 100%;
  min-height: clamp(74px, 22vw, 84px);
  place-items: center;
  border: 0;
  border-radius: 0 8px 8px 0;
  background: transparent;
  color: var(--app-danger);
  padding: 0;
}

.delete-record-button span {
  display: block;
  width: clamp(17px, 5vw, 20px);
  height: clamp(17px, 5vw, 20px);
  background: currentColor;
  mask: url('/icons/delete-record.svg') center / contain no-repeat;
  -webkit-mask: url('/icons/delete-record.svg') center / contain no-repeat;
}

.delete-record-button:disabled {
  opacity: 0.45;
}

.tool-mark {
  display: grid;
  width: clamp(42px, 12vw, 48px);
  height: clamp(42px, 12vw, 48px);
  place-items: center;
  border-radius: 8px;
  background: linear-gradient(135deg, #326fea, #6f8cff);
  color: #fff;
  font-size: clamp(18px, 5.4vw, 22px);
  font-weight: 800;
}

.tool-mark.has-image {
  overflow: hidden;
  background: transparent;
}

.tool-mark img {
  width: 100%;
  height: 100%;
  object-fit: contain;
  border-radius: inherit;
  display: block;
}

.record-copy {
  min-width: 0;
}

.record-copy strong,
.record-copy small {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.record-copy strong {
  margin-bottom: 7px;
  color: var(--app-text);
  font-size: clamp(15px, 4.4vw, 17px);
  font-weight: 500;
}

.record-copy small {
  color: var(--app-text-muted);
  font-size: 12px;
}

.load-more {
  height: 46px;
  border: 0;
  border-radius: 23px;
  background: var(--app-surface-strong);
  color: var(--app-text);
}
</style>
