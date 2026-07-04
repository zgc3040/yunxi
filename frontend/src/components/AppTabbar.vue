<template>
  <nav class="tabbar">
    <RouterLink v-for="item in items" :key="item.to" :to="item.to" class="tabbar-item">
      <span class="tabbar-icon" aria-hidden="true">
        <img class="auto-theme-image" :src="item.iconUrl" alt="" @error="restoreDefaultIcon(item)" />
      </span>
      <span>{{ item.label }}</span>
    </RouterLink>
  </nav>
</template>

<script setup lang="ts">
import { onMounted, reactive } from 'vue';
import { getUiIconConfig, type UiIconConfig } from '@/api/system';
import { useAppCacheStore } from '@/stores/appCache';

type TabIconKey = 'tabHomeIcon' | 'tabTemplateIcon' | 'tabHistoryIcon' | 'tabProfileIcon';

interface TabbarItem {
  key: TabIconKey;
  to: string;
  label: string;
  iconUrl: string;
}

const defaultIcons: Record<TabIconKey, string> = {
  tabHomeIcon: '/icons/tab-home.png',
  tabTemplateIcon: '/icons/tab-template.png',
  tabHistoryIcon: '/icons/tab-history.png',
  tabProfileIcon: '/icons/tab-profile.png'
};

const items = reactive<TabbarItem[]>([
  { key: 'tabHomeIcon', to: '/home', label: '首页', iconUrl: defaultIcons.tabHomeIcon },
  { key: 'tabTemplateIcon', to: '/templates', label: '模板', iconUrl: defaultIcons.tabTemplateIcon },
  { key: 'tabHistoryIcon', to: '/history', label: '历史', iconUrl: defaultIcons.tabHistoryIcon },
  { key: 'tabProfileIcon', to: '/profile', label: '我的', iconUrl: defaultIcons.tabProfileIcon }
]);
const appCache = useAppCacheStore();

onMounted(() => {
  appCache.hydrate();
  applyCachedIcons();
  loadIcons();
});

async function loadIcons() {
  try {
    const result = await getUiIconConfig();
    applyIcons(result.data);
    appCache.set('ui-icons', result.data);
  } catch {
    if (!appCache.get<UiIconConfig>('ui-icons')) {
      items.forEach(restoreDefaultIcon);
    }
  }
}

function applyCachedIcons() {
  const cachedIcons = appCache.get<UiIconConfig>('ui-icons');
  if (cachedIcons) {
    applyIcons(cachedIcons);
  }
}

function applyIcons(config: Partial<UiIconConfig>) {
  items.forEach((item) => {
    item.iconUrl = config[item.key] || defaultIcons[item.key];
  });
  preloadImages([
    config.homeHeroImage,
    config.homeArticleCardImage,
    config.homeLinkCardImage,
    config.homeCopyCardImage
  ]);
}

function preloadImages(urls: Array<string | undefined>) {
  urls.filter(Boolean).forEach((url) => {
    const image = new Image();
    image.src = url as string;
  });
}

function restoreDefaultIcon(item: TabbarItem) {
  item.iconUrl = defaultIcons[item.key];
}
</script>

<style scoped>
.tabbar {
  position: fixed;
  right: 0;
  bottom: 0;
  left: 0;
  z-index: 20;
  display: grid;
  min-height: calc(66px + env(safe-area-inset-bottom));
  grid-template-columns: repeat(4, 1fr);
  align-items: stretch;
  border-top: 1px solid var(--app-border);
  background: var(--app-surface);
  box-shadow: 0 -8px 24px rgba(31, 89, 150, 0.08);
  padding: 6px 0 calc(8px + env(safe-area-inset-bottom));
}

.tabbar-item {
  display: flex;
  min-width: 0;
  min-height: 52px;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 3px;
  color: var(--app-text-muted);
  font-size: clamp(11px, 3.2vw, 13px);
  line-height: 1.2;
  text-decoration: none;
  -webkit-tap-highlight-color: transparent;
  background: transparent;
  outline: none;
}

.tabbar-item.router-link-active {
  color: var(--app-primary);
}

.tabbar-item:hover,
.tabbar-item:active,
.tabbar-item:focus,
.tabbar-item:focus-visible {
  background: transparent;
  box-shadow: none;
  outline: none;
}

.tabbar-icon {
  display: block;
  width: clamp(23px, 6.5vw, 26px);
  height: clamp(23px, 6.5vw, 26px);
  flex: 0 0 auto;
}

.tabbar-icon img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.auto-theme-image {
  filter: brightness(0);
}

@media (prefers-color-scheme: dark) {
  .auto-theme-image {
    filter: brightness(0) invert(1);
  }
}

</style>
