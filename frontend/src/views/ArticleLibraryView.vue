<template>
  <main class="article-library-page">
    <header class="article-header">
      <button class="back-button" type="button" aria-label="返回" @click="router.back()">
        <span></span>
      </button>
      <h1>文章频道</h1>
    </header>

    <section class="channel-grid" aria-label="文章频道分类">
      <button
        v-for="channel in channels"
        :key="channel.id"
        class="channel-card"
        :class="{ active: selectedChannel?.id === channel.id }"
        type="button"
        @click="selectChannel(channel)"
      >
        <span class="article-mark" aria-hidden="true">
          <i></i>
        </span>
        <strong>{{ channel.name }}</strong>
        <span v-if="channel.hot === 1" class="hot-mark" aria-hidden="true"></span>
      </button>
    </section>

    <section v-if="selectedChannel" class="pending-panel">
      <strong>{{ selectedChannel.name }}</strong>
      <p>今日头条文章链接抓取功能后续接入。</p>
    </section>
  </main>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { getArticleChannels, type ArticleChannel } from '@/api/system';
import { useAppCacheStore } from '@/stores/appCache';

const router = useRouter();
const appCache = useAppCacheStore();
const selectedChannel = ref<ArticleChannel | null>(null);

const fallbackChannels: ArticleChannel[] = [
  { id: 1, name: '全部', hot: 0, sortOrder: 10, enabled: 1 },
  { id: 2, name: '综艺', hot: 1, sortOrder: 20, enabled: 1 },
  { id: 3, name: '科普', hot: 1, sortOrder: 30, enabled: 1 },
  { id: 4, name: '养老', hot: 1, sortOrder: 40, enabled: 1 },
  { id: 5, name: '法律', hot: 1, sortOrder: 50, enabled: 1 },
  { id: 6, name: '汽车', hot: 1, sortOrder: 60, enabled: 1 },
  { id: 7, name: '搞笑', hot: 1, sortOrder: 70, enabled: 1 },
  { id: 8, name: '情感', hot: 1, sortOrder: 80, enabled: 1 },
  { id: 9, name: '影视', hot: 1, sortOrder: 90, enabled: 1 },
  { id: 10, name: '生活', hot: 1, sortOrder: 100, enabled: 1 },
  { id: 11, name: '热点', hot: 1, sortOrder: 110, enabled: 1 },
  { id: 12, name: '科技', hot: 1, sortOrder: 120, enabled: 1 },
  { id: 13, name: '娱乐', hot: 1, sortOrder: 130, enabled: 1 },
  { id: 14, name: '财经', hot: 1, sortOrder: 140, enabled: 1 },
  { id: 15, name: '国际', hot: 1, sortOrder: 150, enabled: 1 },
  { id: 16, name: '体育', hot: 1, sortOrder: 160, enabled: 1 }
];
const channels = ref<ArticleChannel[]>(fallbackChannels);

onMounted(() => {
  appCache.hydrate();
  applyCachedChannels();
  loadChannels();
});

async function loadChannels() {
  try {
    const result = await getArticleChannels();
    channels.value = result.data.length ? result.data : fallbackChannels;
    appCache.set('article-channels', channels.value);
  } catch {
    if (!channels.value.length) {
      channels.value = fallbackChannels;
    }
  }
}

function applyCachedChannels() {
  const cachedChannels = appCache.get<ArticleChannel[]>('article-channels');
  if (cachedChannels?.length) {
    channels.value = cachedChannels;
  }
}

function selectChannel(channel: ArticleChannel) {
  selectedChannel.value = channel;
}
</script>

<style scoped>
.article-library-page {
  min-height: 100vh;
  background: var(--app-bg);
  color: var(--app-text);
}

.article-header {
  position: sticky;
  top: 0;
  z-index: 2;
  display: grid;
  height: 64px;
  grid-template-columns: 58px 1fr 58px;
  align-items: center;
  background: var(--app-primary);
  color: #fff;
}

.article-header h1 {
  margin: 0;
  font-size: 24px;
  font-weight: 500;
  letter-spacing: 0;
  text-align: center;
}

.back-button {
  display: grid;
  width: 58px;
  height: 64px;
  place-items: center;
  border: 0;
  background: transparent;
}

.back-button span {
  width: 18px;
  height: 18px;
  border-bottom: 3px solid #fff;
  border-left: 3px solid #fff;
  transform: rotate(45deg);
}

.channel-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px 14px;
  padding: 28px 18px 18px;
}

.channel-card {
  position: relative;
  display: grid;
  min-height: 106px;
  grid-template-columns: 86px minmax(0, 1fr);
  align-items: center;
  overflow: hidden;
  border: 1px solid var(--app-border);
  border-radius: 8px;
  padding: 14px 18px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
  color: var(--app-text);
  text-align: left;
}

.channel-card.active {
  border-color: var(--app-primary);
  box-shadow: 0 0 0 1px color-mix(in srgb, var(--app-primary) 38%, transparent);
}

.channel-card strong {
  overflow: hidden;
  font-size: 24px;
  font-weight: 500;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.article-mark {
  position: relative;
  width: 62px;
  height: 62px;
}

.article-mark::before,
.article-mark::after,
.article-mark i {
  position: absolute;
  border-radius: 13px;
  content: "";
}

.article-mark::before {
  inset: 9px 14px 7px 2px;
  background: linear-gradient(145deg, #5db4d7, #d9eef7);
  opacity: 0.9;
  transform: rotate(-12deg);
}

.article-mark::after {
  inset: 4px 4px 10px 14px;
  background: linear-gradient(145deg, #76c5e3, #e5f3f8);
  opacity: 0.92;
  transform: rotate(-6deg);
}

.article-mark i {
  inset: 14px 11px 5px 18px;
  background:
    linear-gradient(#d8edf4 0 0) 16px 16px / 20px 4px no-repeat,
    linear-gradient(#d8edf4 0 0) 16px 28px / 24px 4px no-repeat,
    linear-gradient(145deg, #7fc9e4, #cae6f0);
  box-shadow: 0 12px 20px rgba(88, 181, 214, 0.22);
}

.hot-mark {
  position: absolute;
  top: 20px;
  right: 24px;
  width: 24px;
  height: 30px;
  background: linear-gradient(180deg, #ff6a22, #d8320f);
  clip-path: polygon(50% 0, 72% 26%, 82% 12%, 94% 38%, 92% 66%, 72% 90%, 50% 100%, 27% 90%, 8% 66%, 10% 38%, 26% 20%, 36% 34%);
}

.pending-panel {
  margin: 10px 18px 28px;
  border-radius: 8px;
  padding: 16px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
}

.pending-panel strong {
  display: block;
  margin-bottom: 8px;
  font-size: 18px;
}

.pending-panel p {
  margin: 0;
  color: var(--app-text-muted);
  font-size: 14px;
}

@media (prefers-color-scheme: dark) {
  .channel-card {
    background: #101113;
  }
}

@media (max-width: 420px) {
  .channel-grid {
    gap: 12px;
    padding-right: 12px;
    padding-left: 12px;
  }

  .channel-card {
    min-height: 92px;
    grid-template-columns: 70px minmax(0, 1fr);
    padding: 12px;
  }

  .channel-card strong {
    font-size: 21px;
  }

  .article-mark {
    width: 54px;
    height: 54px;
  }
}
</style>
