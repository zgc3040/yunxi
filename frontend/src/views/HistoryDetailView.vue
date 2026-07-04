<template>
  <main class="history-detail-page">
    <header class="detail-header">
      <button class="back-button" type="button" aria-label="返回" @click="router.back()">
        <span></span>
      </button>
      <div>
        <h1>历史详情</h1>
        <p>{{ detail ? formatDate(detail.createdAt) : '正在加载记录' }}</p>
      </div>
    </header>

    <div v-if="loading && !detail" class="state-panel">记录加载中...</div>
    <div v-else-if="!detail" class="state-panel">记录不存在或已删除</div>

    <template v-else>
      <section class="detail-card summary-card">
        <span class="tool-mark" :class="{ 'has-image': Boolean(detail.toolIcon) }">
          <img v-if="detail.toolIcon" :src="detail.toolIcon" alt="" @error="detail.toolIcon = ''" />
          <template v-else>{{ detail.title.slice(0, 1) }}</template>
        </span>
        <div>
          <strong>{{ detail.title }}</strong>
        </div>
      </section>

      <section class="detail-card">
        <h2>输入内容</h2>
        <pre>{{ formatUserInput(detail.inputContent) }}</pre>
      </section>

      <section class="detail-card result-card">
        <div class="card-title-row">
          <h2>生成结果</h2>
          <button class="copy-button" type="button" aria-label="复制生成结果" @click="copyResult">
            <span class="copy-icon" :style="copyIconStyle"></span>
          </button>
        </div>
        <article class="markdown-body" v-html="renderMarkdown(detail.outputContent || detail.errorMessage || '暂无输出内容')"></article>
      </section>

      <button class="danger-button" type="button" :disabled="deleting" @click="handleDelete">
        {{ deleting ? '删除中...' : '删除记录' }}
      </button>
    </template>

    <div v-if="showDeleteConfirm" class="confirm-mask" @click.self="showDeleteConfirm = false">
      <section class="confirm-dialog" role="dialog" aria-modal="true" aria-labelledby="delete-confirm-title">
        <h2 id="delete-confirm-title">删除记录</h2>
        <p>删除后无法恢复，确定要删除这条生成记录吗？</p>
        <div class="confirm-actions">
          <button type="button" @click="showDeleteConfirm = false">取消</button>
          <button class="confirm-danger" type="button" :disabled="deleting" @click="confirmDelete">
            {{ deleting ? '删除中' : '删除' }}
          </button>
        </div>
      </section>
    </div>

    <div v-if="copyTip" class="copy-toast" role="status">{{ copyTip }}</div>
  </main>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { deleteHistory, getHistoryDetail, type HistoryDetail } from '@/api/history';
import { getUiIconConfig, type UiIconConfig } from '@/api/system';
import { useAppCacheStore } from '@/stores/appCache';
import { useAuthStore } from '@/stores/auth';
import { markdownToPlainText, renderMarkdown } from '@/utils/markdown';

const route = useRoute();
const router = useRouter();
const appCache = useAppCacheStore();
const authStore = useAuthStore();
const DEFAULT_COPY_ICON = '/icons/copy.png';
const detail = ref<HistoryDetail | null>(null);
const loading = ref(false);
const deleting = ref(false);
const showDeleteConfirm = ref(false);
const copyIcon = ref(DEFAULT_COPY_ICON);
const copyTip = ref('');
let copyTipTimer: number | undefined;
const copyIconStyle = computed(() => {
  const iconUrl = copyIcon.value || DEFAULT_COPY_ICON;
  return {
    maskImage: `url("${iconUrl}")`,
    WebkitMaskImage: `url("${iconUrl}")`
  };
});

onMounted(() => {
  appCache.hydrate();
  applyCachedHistoryDetail();
  applyCachedCopyIcon();
  loadDetail();
  loadCopyIcon();
});

onBeforeUnmount(() => {
  // 安全修复：清理未完成的复制提示定时器
  if (copyTipTimer) {
    window.clearTimeout(copyTipTimer);
  }
});

async function loadDetail() {
  loading.value = true;
  try {
    const result = await getHistoryDetail(String(route.params.id));
    detail.value = result.data;
    appCache.set(historyDetailCacheKey(), result.data);
  } catch {
    if (!detail.value) {
      detail.value = null;
    }
  } finally {
    loading.value = false;
  }
}

async function handleDelete() {
  if (!detail.value) {
    return;
  }
  showDeleteConfirm.value = true;
}

async function confirmDelete() {
  if (!detail.value) {
    return;
  }
  deleting.value = true;
  try {
    await deleteHistory(detail.value.id);
    appCache.remove(historyDetailCacheKey());
    showDeleteConfirm.value = false;
    router.replace('/history');
  } finally {
    deleting.value = false;
  }
}

async function loadCopyIcon() {
  try {
    const result = await getUiIconConfig();
    copyIcon.value = result.data.copyIcon || DEFAULT_COPY_ICON;
    appCache.set('ui-icons', result.data);
  } catch {
    if (!copyIcon.value) {
      copyIcon.value = DEFAULT_COPY_ICON;
    }
  }
}

function applyCachedHistoryDetail() {
  const cachedDetail = appCache.get<HistoryDetail>(historyDetailCacheKey());
  if (cachedDetail) {
    detail.value = cachedDetail;
  }
}

function applyCachedCopyIcon() {
  const cachedIcons = appCache.get<UiIconConfig>('ui-icons');
  copyIcon.value = cachedIcons?.copyIcon || copyIcon.value;
}

function historyDetailCacheKey() {
  return `history-detail:${authStore.user?.id || 'guest'}:${String(route.params.id)}`;
}

async function copyResult() {
  const text = markdownToPlainText(detail.value?.outputContent || detail.value?.errorMessage || '');
  if (!text) {
    showCopyTip('暂无可复制内容');
    return;
  }
  try {
    await navigator.clipboard.writeText(text);
    showCopyTip('复制成功');
  } catch {
    try {
      copyTextFallback(text);
      showCopyTip('复制成功');
    } catch {
      showCopyTip('复制失败，请手动选择内容复制');
    }
  }
}

function copyTextFallback(text: string) {
  const textarea = document.createElement('textarea');
  textarea.value = text;
  textarea.setAttribute('readonly', 'readonly');
  textarea.style.position = 'fixed';
  textarea.style.left = '0';
  textarea.style.top = '0';
  textarea.style.width = '1px';
  textarea.style.height = '1px';
  textarea.style.opacity = '0';
  document.body.appendChild(textarea);
  textarea.focus();
  textarea.select();
  textarea.setSelectionRange(0, textarea.value.length);
  document.execCommand('copy');
  document.body.removeChild(textarea);
}

function showCopyTip(message: string) {
  copyTip.value = message;
  if (copyTipTimer) {
    window.clearTimeout(copyTipTimer);
  }
  copyTipTimer = window.setTimeout(() => {
    copyTip.value = '';
  }, 1200);
}

function formatUserInput(value: string) {
  try {
    const parsed = JSON.parse(value);
    const lines = collectInputValues(parsed);
    return lines.length ? lines.join('\n') : value;
  } catch {
    return value;
  }
}

function collectInputValues(value: unknown): string[] {
  if (value === null || value === undefined) {
    return [];
  }
  if (typeof value === 'string') {
    const text = value.trim();
    return text ? [text] : [];
  }
  if (typeof value === 'number' || typeof value === 'boolean') {
    return [String(value)];
  }
  if (Array.isArray(value)) {
    return value.flatMap((item) => collectInputValues(item));
  }
  if (typeof value === 'object') {
    return Object.values(value as Record<string, unknown>).flatMap((item) => collectInputValues(item));
  }
  return [];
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
.history-detail-page {
  min-height: 100vh;
  padding: 18px 16px 34px;
  background: var(--app-bg);
  color: var(--app-text);
}

.detail-header {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 18px;
}

.back-button {
  display: grid;
  width: 42px;
  height: 42px;
  flex: 0 0 auto;
  place-items: center;
  border: 0;
  border-radius: 21px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
}

.back-button span {
  width: 13px;
  height: 13px;
  border-bottom: 3px solid var(--app-text);
  border-left: 3px solid var(--app-text);
  transform: rotate(45deg);
}

.detail-header h1 {
  margin: 0;
  font-size: 24px;
  font-weight: 650;
}

.detail-header p {
  margin: 6px 0 0;
  color: var(--app-text-muted);
  font-size: 14px;
}

.state-panel,
.detail-card {
  border-radius: 8px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
}

.state-panel {
  display: grid;
  min-height: 220px;
  place-items: center;
  color: var(--app-text-muted);
}

.detail-card {
  margin-top: 14px;
  padding: 16px;
}

.summary-card {
  display: grid;
  grid-template-columns: 48px minmax(0, 1fr);
  align-items: center;
  gap: 12px;
  margin-top: 0;
}

.tool-mark {
  display: grid;
  width: 48px;
  height: 48px;
  place-items: center;
  border-radius: 8px;
  background: linear-gradient(135deg, #326fea, #6f8cff);
  color: #fff;
  font-size: 22px;
  font-weight: 800;
}

.tool-mark.has-image {
  overflow: hidden;
  background: transparent;
}

.tool-mark img {
  display: block;
  width: 100%;
  height: 100%;
  border-radius: inherit;
  object-fit: contain;
}

.summary-card strong,
.summary-card small {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.summary-card strong {
  margin-bottom: 7px;
  font-size: 18px;
  font-weight: 500;
}

.summary-card small {
  color: var(--app-text-muted);
  font-size: 12px;
}

.detail-card h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
}

.detail-card > h2 {
  margin-bottom: 12px;
}

.card-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.copy-button {
  display: grid;
  width: 34px;
  height: 34px;
  flex: 0 0 auto;
  place-items: center;
  border: 0;
  border-radius: 8px;
  background: transparent;
  padding: 5px;
}

.copy-button:active {
  background: color-mix(in srgb, var(--app-primary) 12%, transparent);
}

.copy-icon {
  display: block;
  width: 24px;
  height: 24px;
  background: var(--app-text);
  mask-position: center;
  mask-repeat: no-repeat;
  mask-size: contain;
  -webkit-mask-position: center;
  -webkit-mask-repeat: no-repeat;
  -webkit-mask-size: contain;
}

.detail-card pre,
.detail-card article {
  margin: 0;
  word-break: break-word;
  color: var(--app-text);
  font-family: inherit;
  font-size: 15px;
  line-height: 1.7;
}

.markdown-body :deep(h1),
.markdown-body :deep(h2),
.markdown-body :deep(h3),
.markdown-body :deep(h4) {
  margin: 0.8em 0 0.45em;
  line-height: 1.35;
  font-weight: 700;
}

.markdown-body :deep(h1) {
  font-size: 1.24em;
}

.markdown-body :deep(h2) {
  font-size: 1.16em;
}

.markdown-body :deep(h3) {
  font-size: 1.08em;
}

.markdown-body :deep(h4) {
  font-size: 1em;
}

.markdown-body :deep(p) {
  margin: 0 0 0.85em;
  line-height: 1.75;
}

.markdown-body :deep(p:last-child),
.markdown-body :deep(ul:last-child),
.markdown-body :deep(ol:last-child),
.markdown-body :deep(blockquote:last-child),
.markdown-body :deep(pre:last-child) {
  margin-bottom: 0;
}

.markdown-body :deep(strong) {
  font-weight: 650;
}

.markdown-body :deep(ul),
.markdown-body :deep(ol) {
  margin: 0 0 0.85em;
  padding-left: 1.35em;
}

.markdown-body :deep(li) {
  margin: 0.28em 0;
  line-height: 1.7;
}

.markdown-body :deep(blockquote) {
  margin: 0 0 0.85em;
  padding: 0.1em 0 0.1em 0.85em;
  border-left: 3px solid var(--app-border);
  color: var(--app-text-muted);
}

.markdown-body :deep(code) {
  border-radius: 5px;
  padding: 0.12em 0.36em;
  background: rgba(148, 163, 184, 0.18);
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, "Liberation Mono", monospace;
  font-size: 0.92em;
}

.markdown-body :deep(pre) {
  max-width: 100%;
  margin: 0 0 0.95em;
  overflow-x: auto;
  border-radius: 8px;
  padding: 12px;
  background: #f6f8fa;
  color: #24292f;
}

.markdown-body :deep(pre code) {
  display: block;
  padding: 0;
  background: transparent;
  white-space: pre;
}

.markdown-body :deep(a) {
  color: var(--app-primary);
  word-break: break-all;
}

.copy-tip {
  margin: 10px 0 0;
  color: var(--app-text-muted);
  font-size: 12px;
  text-align: right;
}

.copy-toast {
  position: fixed;
  left: 50%;
  top: 50%;
  z-index: 90;
  border-radius: 999px;
  padding: 10px 18px;
  background: rgba(20, 35, 58, 0.88);
  color: #fff;
  font-size: 14px;
  box-shadow: 0 10px 26px rgba(20, 35, 58, 0.18);
  transform: translate(-50%, -50%);
  pointer-events: none;
}

.danger-button {
  width: 100%;
  height: 50px;
  margin-top: 20px;
  border: 0;
  border-radius: 25px;
  background: color-mix(in srgb, var(--app-danger) 14%, var(--app-surface));
  color: var(--app-danger);
  font-size: 16px;
}

.danger-button:disabled {
  opacity: 0.65;
}

.confirm-mask {
  position: fixed;
  inset: 0;
  z-index: 30;
  display: grid;
  place-items: center;
  padding: 18px;
  background: rgba(0, 0, 0, 0.58);
}

.confirm-dialog {
  width: min(100%, 330px);
  border-radius: 8px;
  padding: 22px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
}

.confirm-dialog h2 {
  margin: 0;
  color: var(--app-text);
  font-size: 20px;
  font-weight: 650;
}

.confirm-dialog p {
  margin: 12px 0 20px;
  color: var(--app-text-muted);
  font-size: 14px;
  line-height: 1.7;
}

.confirm-actions {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.confirm-actions button {
  height: 44px;
  border: 0;
  border-radius: 8px;
  background: var(--app-surface-strong);
  color: var(--app-text);
  font-size: 15px;
}

.confirm-actions .confirm-danger {
  background: color-mix(in srgb, var(--app-danger) 16%, var(--app-surface));
  color: var(--app-danger);
  font-weight: 650;
}

.confirm-actions button:disabled {
  opacity: 0.62;
}
</style>
