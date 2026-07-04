<template>
  <MobileLayout>
    <header class="template-header">
      <h1>模板</h1>
    </header>

    <div class="search-shell">
      <input v-model.trim="keyword" type="search" placeholder="请输入关键词搜索" @keyup.enter="loadGroups" />
      <span aria-hidden="true"></span>
    </div>

    <div v-if="loading && !groups.length" class="state-panel">模板加载中...</div>
    <div v-else-if="!groups.length" class="state-panel">暂无匹配模板</div>

    <section v-for="group in groups" v-else :key="group.categoryCode" class="template-section">
      <h2>{{ group.categoryName }}</h2>
      <div class="template-grid">
        <button v-for="tool in group.tools" :key="tool.code" class="template-card" type="button" @click="openTool(tool.code)">
          <span class="template-icon" :class="tool.icon ? 'has-image' : iconTone(tool.code, group.categoryCode)">
            <img v-if="tool.icon" :src="tool.icon" alt="" @error="tool.icon = ''" />
            <template v-else>{{ iconText(tool.name) }}</template>
          </span>
          <span class="template-copy">
            <strong>{{ tool.name }}</strong>
            <small>{{ tool.description }}</small>
          </span>
        </button>
      </div>
    </section>
  </MobileLayout>
</template>

<script setup lang="ts">
import { onMounted, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import { getTemplateGroups, type TemplateGroup } from '@/api/template';
import MobileLayout from '@/layouts/MobileLayout.vue';
import { useAuthStore } from '@/stores/auth';
import { useToolCacheStore } from '@/stores/toolCache';

const router = useRouter();
const authStore = useAuthStore();
const toolCache = useToolCacheStore();
const keyword = ref('');
const groups = ref<TemplateGroup[]>([]);
const loading = ref(false);
let searchTimer: number | undefined;

onMounted(() => {
  toolCache.hydrate();
  applyCachedGroups();
  loadGroups();
});

watch(keyword, () => {
  window.clearTimeout(searchTimer);
  searchTimer = window.setTimeout(() => {
    applyCachedGroups();
    loadGroups();
  }, 300);
});

async function loadGroups() {
  loading.value = true;
  try {
    const result = await getTemplateGroups(keyword.value);
    groups.value = result.data;
    toolCache.setTemplateGroups(keyword.value, result.data);
    toolCache.upsertTools(
      result.data.flatMap((group) =>
        group.tools.map((tool) => ({
          ...tool,
          category: group.categoryCode
        }))
      )
    );
  } catch {
    groups.value = [];
  } finally {
    loading.value = false;
  }
}

function applyCachedGroups() {
  const cachedGroups = toolCache.getTemplateGroups(keyword.value);
  if (cachedGroups.length) {
    groups.value = cachedGroups;
  }
}

function openTool(toolCode: string) {
  const target = `/generate/${toolCode}`;
  if (!authStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: target } });
    return;
  }
  router.push(target);
}

function iconText(name: string) {
  return name.slice(0, 1);
}

function iconTone(toolCode: string, categoryCode: string) {
  if (toolCode.includes('XIAOHONGSHU') || toolCode.includes('TOUTIAO')) {
    return 'red';
  }
  if (toolCode.includes('WECHAT') || toolCode.includes('MOMENTS')) {
    return 'green';
  }
  if (toolCode.includes('ZHIHU')) {
    return 'blue';
  }
  if (toolCode.includes('DOUYIN') || toolCode.includes('KUAISHOU')) {
    return 'gold';
  }
  if (categoryCode === 'SHORT_VIDEO') {
    return 'indigo';
  }
  if (categoryCode === 'ECOMMERCE') {
    return 'yellow';
  }
  return 'cyan';
}
</script>

<style scoped>
.template-header {
  margin: 0 0 18px;
}

.template-header h1 {
  margin: 0;
  color: var(--app-text);
  font-size: clamp(22px, 6vw, 25px);
  font-weight: 600;
}

.search-shell {
  position: relative;
  margin: 0 -2px 28px;
}

.search-shell input {
  width: 100%;
  height: clamp(50px, 14vw, 58px);
  border: 0;
  border-radius: 29px;
  outline: none;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
  color: var(--app-text);
  padding: 0 clamp(50px, 14vw, 58px) 0 clamp(16px, 4.5vw, 20px);
  font-size: clamp(15px, 4vw, 17px);
}

.search-shell input::placeholder {
  color: var(--app-text-subtle);
}

.search-shell span {
  position: absolute;
  top: 15px;
  right: 22px;
  width: 24px;
  height: 24px;
  border: 5px solid var(--app-text-subtle);
  border-radius: 50%;
}

.search-shell span::after {
  position: absolute;
  right: -9px;
  bottom: -7px;
  width: 12px;
  height: 5px;
  border-radius: 3px;
  background: var(--app-text-subtle);
  content: "";
  transform: rotate(45deg);
}

.state-panel {
  display: grid;
  min-height: 160px;
  place-items: center;
  border-radius: 8px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
  color: var(--app-text-muted);
}

.template-section {
  margin-top: clamp(24px, 7vw, 32px);
}

.template-section:first-of-type {
  margin-top: 0;
}

.template-section h2 {
  margin: 0 0 clamp(14px, 4vw, 18px);
  color: var(--app-text);
  font-size: clamp(21px, 5.8vw, 24px);
  font-weight: 500;
}

.template-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: clamp(10px, 3vw, 12px);
}

.template-card {
  display: grid;
  min-height: clamp(76px, 22vw, 86px);
  grid-template-columns: clamp(40px, 12vw, 50px) minmax(0, 1fr);
  align-items: center;
  gap: clamp(9px, 2.8vw, 12px);
  border: 0;
  border-radius: 8px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
  color: var(--app-text);
  padding: clamp(11px, 3.5vw, 14px);
  text-align: left;
}

.template-icon {
  display: grid;
  width: clamp(40px, 12vw, 50px);
  height: clamp(40px, 12vw, 50px);
  place-items: center;
  border-radius: 8px;
  color: #fff;
  font-size: clamp(18px, 5.2vw, 22px);
  font-weight: 800;
}

.template-icon.has-image {
  border-radius: 0;
  background: transparent;
}

.template-icon img {
  width: clamp(32px, 9.5vw, 38px);
  height: clamp(32px, 9.5vw, 38px);
  filter: none;
  object-fit: contain;
}

.template-icon.red {
  background: linear-gradient(135deg, #dc3e36, #be2e2e);
}

.template-icon.green {
  background: linear-gradient(135deg, #25a76f, #57bd54);
}

.template-icon.blue {
  background: linear-gradient(135deg, #2d73db, #2154bd);
}

.template-icon.gold {
  background: linear-gradient(135deg, #f1b04e, #ce7833);
}

.template-icon.indigo {
  background: linear-gradient(135deg, #557be8, #7058d6);
}

.template-icon.yellow {
  background: linear-gradient(135deg, #f5cf5c, #dda443);
}

.template-icon.cyan {
  background: linear-gradient(135deg, #36a7d7, #3d88e8);
}

.template-copy {
  min-width: 0;
}

.template-copy strong,
.template-copy small {
  display: block;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.template-copy strong {
  margin-bottom: clamp(5px, 2vw, 8px);
  color: var(--app-text);
  font-size: clamp(15px, 4.2vw, 17px);
  font-weight: 500;
}

.template-copy small {
  color: var(--app-text-muted);
  font-size: clamp(11px, 3.2vw, 13px);
  line-height: 1.35;
}

@media (max-width: 360px) {
  .template-grid {
    gap: 10px;
  }

  .template-card {
    grid-template-columns: 42px minmax(0, 1fr);
    gap: 10px;
    padding: 12px;
  }

  .template-icon {
    width: 42px;
    height: 42px;
    font-size: 19px;
  }

  .template-icon img {
    width: 32px;
    height: 32px;
  }

  .template-copy strong {
    font-size: 15px;
  }
}
</style>
