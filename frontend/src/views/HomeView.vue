<template>
  <MobileLayout>
    <section v-if="homeHeroImage" class="home-hero home-hero-uploaded">
      <img :src="homeHeroImage" alt="云羲AI首页顶部图" @error="homeHeroImage = ''" />
    </section>

    <section v-else class="home-hero">
      <div class="hero-copy">
        <p>云羲AI</p>
        <h1>
          <span>为自媒体</span>
          <span>而生!</span>
        </h1>
        <b aria-hidden="true"></b>
        <div class="hero-tags">
          <span>文章自动改写</span>
          <span>自动 AI 去重</span>
        </div>
      </div>
      <div class="hero-visual" aria-hidden="true">
        <div class="visual-base"></div>
        <div class="visual-card">AI</div>
      </div>
    </section>

    <section class="home-panel">
      <button class="tutorial-banner" type="button" @click="openTutorial">
        <span>
          <strong>平台使用教程&技巧</strong>
          <small>点击查看</small>
        </span>
        <i aria-hidden="true"></i>
      </button>

      <section class="feature-grid" aria-label="核心工具">
        <button
          v-for="card in primaryCards"
          :key="card.code"
          class="feature-card"
          :class="[card.tone, { 'has-background-image': card.iconUrl }]"
          @click="openTool(card.code)"
        >
          <img v-if="card.iconUrl" class="feature-card-bg" :src="card.iconUrl" alt="" @error="card.iconUrl = ''" />
          <span>
            <strong>{{ card.name }}</strong>
            <small>{{ card.description }}</small>
            <em>GO</em>
          </span>
        </button>
      </section>
    </section>

    <section class="tool-section">
      <h2>文案工具</h2>
      <div class="segment-control" role="tablist" aria-label="文案工具类型">
        <button :class="{ active: activeSegment === 'fusion' }" type="button" @click="activeSegment = 'fusion'">
          多文融合
        </button>
        <button :class="{ active: activeSegment === 'rewrite' }" type="button" @click="activeSegment = 'rewrite'">
          文案改写
        </button>
      </div>

      <div class="quick-tool-grid">
        <button v-for="tool in quickTools" :key="tool.code" class="quick-tool-card" type="button" @click="openTool(tool.code)">
          <span v-if="tool.iconUrl" class="quick-icon has-image">
            <img :src="tool.iconUrl" alt="" @error="tool.iconUrl = ''" />
          </span>
          <span>
            <strong>{{ tool.title }}</strong>
            <small>{{ tool.subtitle }}</small>
          </span>
        </button>
      </div>
    </section>

    <section class="records-section">
      <h2>生成记录</h2>
      <button class="record-entry" type="button" @click="openHistory">
        <span>
          <strong>查看历史生成内容</strong>
          <small>登录后同步保存你的生成记录</small>
        </span>
        <i aria-hidden="true"></i>
      </button>
    </section>
  </MobileLayout>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { getHomeTools, type AiTool } from '@/api/ai';
import { getUiIconConfig, type UiIconConfig } from '@/api/system';
import MobileLayout from '@/layouts/MobileLayout.vue';
import { useAppCacheStore } from '@/stores/appCache';
import { useAuthStore } from '@/stores/auth';
import { useToolCacheStore } from '@/stores/toolCache';

interface HomeCard {
  code: string;
  name: string;
  description: string;
  iconUrl?: string;
  tone: string;
}

const router = useRouter();
const authStore = useAuthStore();
const toolCache = useToolCacheStore();
const appCache = useAppCacheStore();
const tools = ref<AiTool[]>([]);
const toolsLoaded = ref(false);
const activeSegment = ref<'fusion' | 'rewrite'>('fusion');
const homeHeroImage = ref('');
const homeCardImages = ref<Record<string, string>>({});
const homeCardEnabled = ref<Record<string, boolean>>({
  ARTICLE_REWRITE: true,
  LINK_REWRITE: true,
  COPY_REWRITE: true
});

const toneByCode: Record<string, string> = {
  ARTICLE_REWRITE: 'purple',
  LINK_REWRITE: 'blue',
  LINK_FUSION: 'blue',
  COPY_REWRITE: 'coral',
  MULTI_ARTICLE_FUSION: 'green'
};

const primaryCards = computed<HomeCard[]>(() => {
  if (!toolsLoaded.value) {
    return [];
  }
  return tools.value
    .filter((tool) => ['ARTICLE_REWRITE', 'LINK_REWRITE', 'COPY_REWRITE'].includes(tool.code) && homeCardEnabled.value[tool.code] !== false)
    .map((tool) => ({
      code: tool.code,
      name: tool.code === 'ARTICLE_REWRITE' ? '文章库' : tool.name,
      description: tool.description,
      iconUrl: homeCardImages.value[tool.code] || '',
      tone: toneByCode[tool.code] || 'blue'
    }));
});

const quickTools = computed(() => {
  if (!toolsLoaded.value) {
    return [];
  }
  const toolByCode = Object.fromEntries(tools.value.map((tool) => [tool.code, tool]));
  if (activeSegment.value === 'rewrite') {
    return [
      {
        code: 'COPY_REWRITE',
        title: toolByCode.COPY_REWRITE?.name || '文案增量...',
        subtitle: toolByCode.COPY_REWRITE?.description || '输入文案，一键改写',
        iconUrl: toolByCode.COPY_REWRITE?.icon || '',
      }
    ];
  }

  return [
    {
      code: 'MULTI_ARTICLE_FUSION',
      title: toolByCode.MULTI_ARTICLE_FUSION?.name || '文案增量...',
      subtitle: toolByCode.MULTI_ARTICLE_FUSION?.description || '两篇同事件文...',
      iconUrl: toolByCode.MULTI_ARTICLE_FUSION?.icon || '',
    },
    {
      code: 'LINK_FUSION',
      title: toolByCode.LINK_FUSION?.name || '链接融合',
      subtitle: toolByCode.LINK_FUSION?.description || '多篇链接内容融合',
      iconUrl: toolByCode.LINK_FUSION?.icon || '',
    }
  ];
});

onMounted(async () => {
  appCache.hydrate();
  toolCache.hydrate();
  applyCachedHome();
  await Promise.all([loadTools(), loadHomeHeroImage()]);
});

async function loadTools() {
  try {
    const result = await getHomeTools();
    tools.value = result.data;
    toolCache.upsertTools(result.data);
  } catch {
    tools.value = [];
  } finally {
    toolsLoaded.value = true;
  }
}

async function loadHomeHeroImage() {
  try {
    const result = await getUiIconConfig();
    applyHomeImages(result.data);
    appCache.set('ui-icons', result.data);
  } catch {
    if (!homeHeroImage.value) {
      homeHeroImage.value = '';
    }
  }
}

function applyCachedHome() {
  const cachedIcons = appCache.get<UiIconConfig>('ui-icons');
  if (cachedIcons) {
    applyHomeImages(cachedIcons);
  }
  const cachedHomeTools = ['ARTICLE_REWRITE', 'LINK_REWRITE', 'COPY_REWRITE', 'MULTI_ARTICLE_FUSION', 'LINK_FUSION']
    .map((code) => toolCache.getTool(code))
    .filter(Boolean) as AiTool[];
  if (cachedHomeTools.length) {
    tools.value = cachedHomeTools;
    toolsLoaded.value = true;
  }
}

function applyHomeImages(config: Partial<UiIconConfig>) {
  if ('homeHeroImage' in config) {
    homeHeroImage.value = config.homeHeroImage || '';
  }
  homeCardImages.value = {
    ARTICLE_REWRITE: config.homeArticleCardImage || '',
    LINK_REWRITE: config.homeLinkCardImage || '',
    COPY_REWRITE: config.homeCopyCardImage || ''
  };
  homeCardEnabled.value = {
    ARTICLE_REWRITE: config.homeArticleCardEnabled !== false,
    LINK_REWRITE: config.homeLinkCardEnabled !== false,
    COPY_REWRITE: config.homeCopyCardEnabled !== false
  };
  preloadImages([homeHeroImage.value, ...Object.values(homeCardImages.value)]);
}

function preloadImages(urls: string[]) {
  urls.filter(Boolean).forEach((url) => {
    const image = new Image();
    image.src = url;
  });
}

function openTool(toolCode: string) {
  if (toolCode === 'ARTICLE_REWRITE') {
    router.push('/article-library');
    return;
  }

  const target = `/generate/${toolCode}`;
  if (!authStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: target } });
    return;
  }
  router.push(target);
}

function openHistory() {
  if (!authStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: '/history' } });
    return;
  }
  router.push('/history');
}

function openTutorial() {
  router.push('/tutorial');
}
</script>

<style scoped>
.home-hero {
  position: relative;
  display: grid;
  min-height: clamp(228px, 66vw, 306px);
  grid-template-columns: minmax(0, 1.1fr) minmax(clamp(92px, 27vw, 138px), 0.75fr);
  align-items: center;
  margin: calc(-1 * clamp(14px, 4vw, 18px)) calc(-1 * clamp(12px, 4vw, 16px)) 0;
  overflow: hidden;
  padding: clamp(28px, 9vw, 46px) clamp(16px, 5vw, 24px) clamp(46px, 14vw, 66px);
  background:
    radial-gradient(circle at 84% 22%, rgba(207, 237, 255, 0.42), transparent 26%),
    linear-gradient(135deg, rgba(43, 83, 210, 0.98), rgba(28, 105, 202, 0.94) 54%, rgba(103, 184, 226, 0.9)),
    #235fbd;
}

.home-hero-uploaded {
  min-height: auto;
  grid-template-columns: 1fr;
  padding: 0;
  background: transparent;
}

.home-hero-uploaded::before,
.home-hero-uploaded::after {
  display: none;
}

.home-hero-uploaded img {
  display: block;
  width: 100%;
  aspect-ratio: 1.56 / 1;
  object-fit: cover;
  object-position: center;
}

.home-hero::after {
  position: absolute;
  right: 0;
  bottom: 0;
  left: 0;
  height: clamp(70px, 22vw, 98px);
  background: linear-gradient(0deg, rgba(244, 248, 253, 0.18), transparent);
  content: "";
}

.home-hero::before {
  position: absolute;
  inset: clamp(16px, 5vw, 24px) -40px auto auto;
  width: clamp(150px, 50vw, 226px);
  height: clamp(110px, 36vw, 164px);
  border: 1px solid rgba(255, 255, 255, 0.18);
  border-radius: clamp(16px, 5vw, 24px);
  content: "";
  transform: rotate(-18deg);
}

.hero-copy {
  position: relative;
  z-index: 1;
}

.hero-copy p {
  margin: 0 0 clamp(3px, 1.2vw, 6px);
  color: rgba(255, 255, 255, 0.78);
  font-size: clamp(14px, 4.2vw, 19px);
  font-weight: 700;
}

.hero-copy h1 {
  margin: 0;
  color: #eef4ff;
  font-size: clamp(30px, 10.2vw, 44px);
  font-weight: 900;
  line-height: 1.16;
}

.hero-copy h1 span {
  display: block;
}

.hero-copy b {
  display: block;
  width: clamp(112px, 38vw, 164px);
  height: clamp(7px, 2.4vw, 10px);
  margin: -3px 0 0 clamp(52px, 18vw, 86px);
  border-radius: 999px;
  background: #58c57a;
  transform: rotate(-4deg);
}

.hero-tags {
  display: flex;
  flex-wrap: wrap;
  gap: clamp(6px, 2.5vw, 10px);
  margin-top: clamp(14px, 5vw, 22px);
}

.hero-tags span {
  position: relative;
  padding-left: clamp(15px, 4vw, 18px);
  color: rgba(255, 255, 255, 0.82);
  font-size: clamp(11px, 3.1vw, 13px);
  font-weight: 600;
}

.hero-tags span::before {
  position: absolute;
  top: 2px;
  left: 0;
  display: grid;
  width: clamp(11px, 3vw, 13px);
  height: clamp(11px, 3vw, 13px);
  place-items: center;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.9);
  color: #2676d9;
  content: "";
}

.hero-tags span::after {
  position: absolute;
  top: 5px;
  left: 4px;
  width: 5px;
  height: 3px;
  border-bottom: 2px solid #2676d9;
  border-left: 2px solid #2676d9;
  content: "";
  transform: rotate(-45deg);
}

.hero-visual {
  position: relative;
  z-index: 1;
  display: grid;
  min-height: clamp(106px, 34vw, 154px);
  place-items: center;
}

.visual-base {
  position: absolute;
  width: clamp(98px, 32vw, 142px);
  height: clamp(68px, 23vw, 98px);
  border: 1px solid rgba(255, 255, 255, 0.4);
  background: rgba(255, 255, 255, 0.13);
  transform: skewY(-12deg) rotate(-8deg);
}

.visual-card {
  position: relative;
  display: grid;
  width: clamp(58px, 19vw, 84px);
  height: clamp(78px, 26vw, 114px);
  place-items: center;
  border: clamp(3px, 1vw, 4px) solid rgba(232, 241, 255, 0.78);
  background: rgba(23, 66, 169, 0.78);
  box-shadow: clamp(12px, 4vw, 18px) clamp(10px, 3vw, 14px) 0 rgba(255, 255, 255, 0.16);
  color: rgba(255, 255, 255, 0.92);
  font-size: clamp(24px, 8vw, 36px);
  font-weight: 900;
  transform: rotate(8deg);
}

.home-panel {
  position: relative;
  margin: clamp(-30px, -6vw, -20px) calc(-1 * clamp(12px, 4vw, 16px)) 0;
  border-radius: clamp(20px, 7vw, 28px) clamp(20px, 7vw, 28px) 0 0;
  padding: clamp(24px, 8vw, 36px) clamp(12px, 4vw, 16px) 0;
  background: var(--app-bg);
}

.tutorial-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  min-height: clamp(72px, 22vw, 94px);
  margin: 0 0 clamp(18px, 7vw, 30px);
  border: 0;
  border-radius: 8px;
  padding: clamp(14px, 4vw, 20px) clamp(16px, 5vw, 22px);
  background:
    linear-gradient(100deg, rgba(237, 249, 255, 0.92), rgba(151, 207, 245, 0.76)),
    #dff4ff;
  color: #17191d;
  text-align: left;
}

.tutorial-banner strong,
.tutorial-banner small {
  display: block;
}

.tutorial-banner strong {
  color: #121418;
  font-size: clamp(18px, 5.6vw, 24px);
  font-style: italic;
  font-weight: 900;
}

.tutorial-banner small {
  width: fit-content;
  margin-top: clamp(7px, 2.5vw, 10px);
  border-radius: 15px;
  padding: clamp(4px, 1.4vw, 5px) clamp(14px, 4vw, 18px);
  background: #2e70e8;
  color: #fff;
  font-size: clamp(11px, 3.2vw, 13px);
}

.tutorial-banner i {
  width: clamp(56px, 18vw, 82px);
  height: clamp(42px, 13vw, 60px);
  border-radius: 8px;
  background:
    linear-gradient(90deg, rgba(38, 113, 230, 0.92) 0 58%, rgba(255, 255, 255, 0.78) 58%),
    #2d75e7;
  box-shadow: clamp(-16px, -4vw, -10px) clamp(8px, 3vw, 12px) 0 rgba(255, 255, 255, 0.28);
}

.feature-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: clamp(10px, 3vw, 14px);
}

.feature-card {
  position: relative;
  display: flex;
  min-height: clamp(94px, 29vw, 126px);
  align-items: center;
  justify-content: flex-start;
  border: 0;
  border-radius: 8px;
  padding: clamp(14px, 4vw, 19px) clamp(12px, 3.5vw, 16px) clamp(13px, 4vw, 17px);
  background-position: center;
  background-size: cover;
  color: #16181c;
  text-align: left;
}

.feature-card-bg {
  position: absolute;
  inset: 0;
  display: block;
  width: 100%;
  height: 100%;
  filter: none;
  object-fit: contain;
}

.feature-card > span {
  position: relative;
  z-index: 1;
  min-width: 0;
  padding: clamp(14px, 4vw, 19px) clamp(12px, 3.5vw, 16px) clamp(13px, 4vw, 17px);
}

.feature-card:nth-child(3) {
  grid-column: span 1;
}

.feature-card strong,
.feature-card small,
.feature-card em {
  display: block;
}

.feature-card strong {
  font-size: clamp(18px, 5.2vw, 22px);
  font-weight: 900;
}

.feature-card small {
  max-width: min(36vw, 132px);
  margin-top: clamp(6px, 2vw, 8px);
  overflow: hidden;
  color: rgba(32, 33, 36, 0.66);
  font-size: clamp(11px, 3vw, 13px);
  line-height: 1.35;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.feature-card em {
  width: fit-content;
  margin-top: clamp(9px, 3vw, 13px);
  border-radius: 16px;
  padding: clamp(4px, 1.3vw, 5px) clamp(11px, 3.2vw, 14px);
  color: #fff;
  font-size: clamp(11px, 3.1vw, 13px);
  font-style: italic;
  font-weight: 900;
}

.feature-card:nth-child(3) {
  margin-top: 2px;
}

.feature-card.purple {
  background: linear-gradient(135deg, #ebe1ff, #cbbbf2);
}

.feature-card.blue {
  background: linear-gradient(135deg, #dff5ff, #badcf0);
}

.feature-card.coral {
  background: linear-gradient(135deg, #f8d8c7, #d799a0);
}

.feature-card.purple em {
  background: #9b56d9;
}

.feature-card.blue em {
  background: #388eda;
}

.feature-card.coral em {
  background: #d96f63;
}

.feature-card.has-background-image {
  min-height: 0;
  overflow: hidden;
  padding: 0;
  background: var(--app-surface);
  color: #16181c;
  aspect-ratio: 4 / 3;
}

@media (prefers-color-scheme: dark) {
  .feature-card.has-background-image {
    background: var(--app-surface);
    color: #f6f9ff;
  }

  .feature-card.has-background-image strong {
    text-shadow: 0 1px 3px rgba(0, 0, 0, 0.45);
  }

  .feature-card.has-background-image small {
    color: rgba(246, 249, 255, 0.78);
    text-shadow: 0 1px 2px rgba(0, 0, 0, 0.32);
  }
}

.tool-section,
.records-section {
  margin-top: clamp(30px, 10vw, 44px);
}

.tool-section h2,
.records-section h2 {
  margin: 0 0 clamp(14px, 4vw, 18px);
  color: var(--app-text);
  font-size: clamp(21px, 6vw, 25px);
  font-weight: 500;
}

.segment-control {
  display: grid;
  width: 100%;
  max-width: min(100%, 312px);
  grid-template-columns: repeat(2, 1fr);
  gap: clamp(8px, 2.8vw, 12px);
  margin-bottom: clamp(14px, 4vw, 18px);
}

.segment-control button {
  height: clamp(42px, 12vw, 50px);
  border: 0;
  border-radius: 7px;
  background: var(--app-surface-strong);
  color: var(--app-text-muted);
  font-size: clamp(15px, 4.2vw, 18px);
}

.segment-control button.active {
  background: var(--app-primary);
  color: #fff;
}

.quick-tool-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: clamp(10px, 3vw, 14px);
}

.quick-tool-card,
.record-entry {
  display: flex;
  align-items: center;
  border: 0;
  border-radius: 8px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
  color: var(--app-text);
  text-align: left;
}

.quick-tool-card {
  min-height: clamp(78px, 23vw, 96px);
  gap: clamp(9px, 3vw, 14px);
  padding: clamp(11px, 3.5vw, 15px);
}

.quick-tool-card > span:last-child {
  min-width: 0;
}

.quick-icon {
  display: grid;
  width: clamp(40px, 12vw, 50px);
  height: clamp(40px, 12vw, 50px);
  flex: 0 0 auto;
  place-items: center;
  border-radius: 8px;
  color: #fff;
  font-size: clamp(18px, 5.5vw, 22px);
  font-weight: 800;
}

.quick-icon img {
  width: clamp(40px, 12vw, 50px);
  height: clamp(40px, 12vw, 50px);
  filter: none;
  object-fit: contain;
}

.quick-icon.has-image {
  border-radius: 0;
  background: transparent;
}

.quick-tool-card strong,
.quick-tool-card small,
.record-entry strong,
.record-entry small {
  display: block;
}

.quick-tool-card strong,
.record-entry strong {
  overflow: hidden;
  font-size: clamp(15px, 4.3vw, 18px);
  font-weight: 500;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.quick-tool-card small,
.record-entry small {
  margin-top: clamp(5px, 2vw, 7px);
  overflow: hidden;
  color: var(--app-text-muted);
  font-size: clamp(11px, 3.2vw, 13px);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.record-entry {
  width: 100%;
  min-height: clamp(68px, 20vw, 82px);
  justify-content: space-between;
  padding: clamp(13px, 4vw, 17px);
}

.record-entry i {
  width: 14px;
  height: 14px;
  flex: 0 0 auto;
  border-top: 2px solid var(--app-text-subtle);
  border-right: 2px solid var(--app-text-subtle);
  transform: rotate(45deg);
}

@media (max-width: 360px) {
  .home-hero {
    grid-template-columns: 1fr;
    min-height: 244px;
    padding-bottom: 54px;
  }

  .hero-visual {
    display: none;
  }

  .feature-grid,
  .quick-tool-grid {
    gap: 10px;
  }

  .feature-card {
    min-height: 104px;
    padding: 14px 12px;
  }

  .feature-card.has-background-image {
    min-height: 0;
    padding: 0;
  }

}
</style>

