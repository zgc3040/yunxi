<template>
  <main class="tutorial-page">
    <section class="tutorial-layout">
      <aside class="category-rail">
        <button :class="{ active: !activeCategoryId }" type="button" @click="selectCategory(undefined)">全部</button>
        <button
          v-for="item in categories"
          :key="item.id"
          :class="{ active: activeCategoryId === item.id }"
          type="button"
          @click="selectCategory(item.id)"
        >
          {{ item.name }}
        </button>
      </aside>

      <div class="article-list">
        <button v-for="item in articles" :key="item.id" class="article-card" type="button" @click="router.push(`/tutorial/${item.id}`)">
          <div class="cover">
            <img v-if="item.coverUrl" :src="item.coverUrl" alt="" />
            <span v-else>{{ item.title.slice(0, 2) }}</span>
          </div>
          <div class="article-info">
            <h2>{{ item.title }}</h2>
            <p>{{ item.summary || item.title }}</p>
            <div class="meta">
              <span class="calendar"></span>
              <time>{{ formatDateTime(item.createdAt) }}</time>
            </div>
            <div class="meta">
              <span class="eye"></span>
              <span>{{ formatViews(item.viewCount) }}</span>
            </div>
          </div>
        </button>

        <p v-if="!loading && articles.length" class="end-tip">已加载全部内容</p>
        <p v-if="!loading && !articles.length" class="empty-tip">暂无教程文章</p>
        <p v-if="loading" class="empty-tip">加载中...</p>
      </div>
    </section>
  </main>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import {
  getTutorialArticles,
  getTutorialCategories,
  type TutorialArticle,
  type TutorialCategory
} from '@/api/system';
import { useAppCacheStore } from '@/stores/appCache';

const router = useRouter();
const appCache = useAppCacheStore();
const categories = ref<TutorialCategory[]>([]);
const articles = ref<TutorialArticle[]>([]);
const activeCategoryId = ref<number | undefined>();
const loading = ref(false);

onMounted(async () => {
  appCache.hydrate();
  applyCachedTutorialPage();
  try {
    const categoryResult = await getTutorialCategories();
    categories.value = categoryResult.data;
    appCache.set('tutorial-categories', categoryResult.data);
  } catch {
    if (!categories.value.length) {
      categories.value = [];
    }
  }
  await loadArticles();
});

function selectCategory(id?: number) {
  activeCategoryId.value = id;
  applyCachedArticles();
  loadArticles();
}

async function loadArticles() {
  loading.value = true;
  try {
    const result = await getTutorialArticles({
      page: 1,
      pageSize: 100,
      categoryId: activeCategoryId.value
    });
    articles.value = result.data.records;
    appCache.set(tutorialArticlesCacheKey(), result.data.records);
  } catch {
    if (!articles.value.length) {
      articles.value = [];
    }
  } finally {
    loading.value = false;
  }
}

function applyCachedTutorialPage() {
  const cachedCategories = appCache.get<TutorialCategory[]>('tutorial-categories');
  if (cachedCategories?.length) {
    categories.value = cachedCategories;
  }
  applyCachedArticles();
}

function applyCachedArticles() {
  const cachedArticles = appCache.get<TutorialArticle[]>(tutorialArticlesCacheKey());
  if (cachedArticles?.length) {
    articles.value = cachedArticles;
  }
}

function tutorialArticlesCacheKey() {
  return `tutorial-articles:${activeCategoryId.value || 'all'}`;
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
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
}

function formatViews(value?: number) {
  const views = Number(value || 0);
  if (views >= 10000) {
    return `${(views / 10000).toFixed(views >= 100000 ? 0 : 1)}万`;
  }
  return String(views);
}
</script>

<style scoped>
.tutorial-page {
  min-height: 100vh;
  overflow-x: hidden;
  padding: 0 0 34px;
  background: var(--app-bg);
  color: var(--app-text);
}

.calendar,
.eye {
  display: inline-block;
  width: 20px;
  height: 20px;
  background: currentColor;
  color: var(--app-text-muted);
  flex: 0 0 auto;
}

.calendar {
  mask: linear-gradient(#000 0 0) center/72% 68% no-repeat;
  border: 2px solid currentColor;
  background: transparent;
}

.eye {
  mask: url('/icons/tutorial-eye.png') center / contain no-repeat;
}

.tutorial-layout {
  display: grid;
  grid-template-columns: clamp(82px, 24vw, 96px) minmax(0, 1fr);
  min-height: 100vh;
}

.category-rail {
  display: flex;
  flex-direction: column;
  background: color-mix(in srgb, var(--app-surface) 72%, transparent);
}

.category-rail button {
  min-height: clamp(50px, 15vw, 58px);
  border: 0;
  border-left: 4px solid transparent;
  background: transparent;
  color: var(--app-text-muted);
  font-size: clamp(14px, 4vw, 16px);
}

.category-rail button.active {
  border-left-color: var(--app-primary);
  background: color-mix(in srgb, var(--app-primary) 12%, transparent);
  color: var(--app-primary);
}

.article-list {
  display: grid;
  align-content: start;
  gap: clamp(10px, 3.5vw, 14px);
  padding: clamp(8px, 3vw, 10px) clamp(8px, 3vw, 10px) 0;
}

.article-card {
  display: grid;
  grid-template-columns: clamp(90px, 28vw, 118px) minmax(0, 1fr);
  gap: clamp(9px, 3vw, 12px);
  width: 100%;
  padding: clamp(10px, 3vw, 12px);
  border: 0;
  border-radius: 8px;
  background: var(--app-surface);
  color: var(--app-text);
  text-align: left;
  box-shadow: var(--app-shadow);
}

.cover {
  display: grid;
  width: clamp(90px, 28vw, 118px);
  height: clamp(66px, 20vw, 78px);
  place-items: center;
  overflow: hidden;
  border-radius: 8px;
  background: linear-gradient(135deg, #e8f2ff, #f8fbff);
  color: #2563eb;
  font-weight: 800;
}

.cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.article-info {
  min-width: 0;
}

.article-info h2 {
  margin: 0 0 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: clamp(16px, 4.8vw, 18px);
  font-weight: 650;
}

.article-info p {
  margin: 0 0 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--app-text-muted);
  font-size: clamp(12px, 3.6vw, 14px);
}

.meta {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-top: 5px;
  color: var(--app-text-muted);
  font-size: clamp(11px, 3.3vw, 13px);
}

.meta time,
.meta span:last-child {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.end-tip,
.empty-tip {
  margin: 22px 0;
  text-align: center;
  color: var(--app-text-muted);
  font-size: 15px;
}

@media (max-width: 360px) {
  .tutorial-layout {
    grid-template-columns: 82px 1fr;
  }

  .article-card {
    grid-template-columns: 92px 1fr;
  }

  .cover {
    width: 92px;
    height: 68px;
  }
}
</style>
