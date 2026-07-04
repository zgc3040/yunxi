<template>
  <main class="tutorial-detail-page">
    <header class="detail-header">
      <button class="back-button" type="button" aria-label="返回" @click="router.back()">
        <span></span>
      </button>
      <div>
        <h1>{{ article?.title || '教程详情' }}</h1>
        <p v-if="article">{{ formatDateTime(article.createdAt) }} · {{ formatViews(article.viewCount) }}</p>
      </div>
    </header>

    <article class="detail-card" v-html="renderContent(article?.content || '正在加载...')"></article>
  </main>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import DOMPurify from 'dompurify';
import { getTutorialArticle, type TutorialArticle } from '@/api/system';
import { useAppCacheStore } from '@/stores/appCache';

const route = useRoute();
const router = useRouter();
const appCache = useAppCacheStore();
const article = ref<TutorialArticle | null>(null);

onMounted(async () => {
  appCache.hydrate();
  const id = Number(route.params.id);
  if (!id) {
    router.replace('/tutorial');
    return;
  }
  const cacheKey = `tutorial-article:${id}`;
  const cachedArticle = appCache.get<TutorialArticle>(cacheKey);
  if (cachedArticle) {
    article.value = cachedArticle;
  }
  try {
    const result = await getTutorialArticle(id);
    article.value = result.data;
    appCache.set(cacheKey, result.data);
  } catch {
    // 保留缓存内容，避免详情页返回再进入时闪空。
  }
});

function renderContent(value: string) {
  if (/<[a-z][\s\S]*>/i.test(value)) {
    // 安全修复：HTML 内容必须经 DOMPurify 消毒，防止存储型 XSS
    return DOMPurify.sanitize(value, { USE_PROFILES: { html: true } });
  }
  return value
    .split(/\n/)
    .map((line) => renderLine(line))
    .join('');
}

function renderLine(line: string) {
  const imageMatch = line.trim().match(/^!\[([^\]]*)\]\(([^)]+)\)$/);
  if (imageMatch) {
    return `<img class="tutorial-image" src="${escapeAttribute(imageMatch[2])}" alt="${escapeAttribute(imageMatch[1] || '教程图片')}" />`;
  }
  if (!line.trim()) {
    return '<br />';
  }
  return `<p>${escapeHtml(line)}</p>`;
}

function escapeHtml(value: string) {
  return value
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function escapeAttribute(value: string) {
  return escapeHtml(value).replace(/`/g, '&#96;');
}

function formatDateTime(value?: string) {
  if (!value) {
    return '';
  }
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }
  const pad = (num: number) => String(num).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

function formatViews(value?: number) {
  const views = Number(value || 0);
  if (views >= 10000) {
    return `${(views / 10000).toFixed(views >= 100000 ? 0 : 1)}万浏览`;
  }
  return `${views}浏览`;
}
</script>

<style scoped>
.tutorial-detail-page {
  min-height: 100vh;
  padding: 18px 16px 34px;
  background: var(--app-bg);
  color: var(--app-text);
}

.detail-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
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
  margin: 0 0 4px;
  font-size: 22px;
  font-weight: 700;
}

.detail-header p {
  margin: 0;
  color: var(--app-text-muted);
  font-size: 13px;
}

.detail-card {
  min-height: 260px;
  border-radius: 8px;
  padding: 18px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
  color: var(--app-text);
  font-size: 15px;
  line-height: 1.9;
}

.detail-card :deep(*) {
  max-width: 100%;
}

.detail-card :deep(p) {
  margin: 0 0 12px;
}

.detail-card :deep(img) {
  display: block;
  max-width: 100%;
  height: auto;
  margin: 12px auto;
  border-radius: 8px;
  object-fit: contain;
}

.detail-card :deep(.tutorial-image) {
  display: block;
  max-width: 100%;
  margin: 12px auto;
  border-radius: 8px;
  object-fit: contain;
}
</style>
