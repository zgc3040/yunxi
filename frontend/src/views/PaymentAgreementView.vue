<template>
  <main class="content-page">
    <h1>{{ page.title || '支付协议' }}</h1>
    <article>{{ page.content || '正在加载...' }}</article>
  </main>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { getContent, type ContentPage } from '@/api/system';
import { useAppCacheStore } from '@/stores/appCache';

const appCache = useAppCacheStore();
const page = ref<ContentPage>({ code: 'PAYMENT_AGREEMENT', title: '支付协议', content: '' });

onMounted(async () => {
  appCache.hydrate();
  const cachedPage = appCache.get<ContentPage>('content:PAYMENT_AGREEMENT');
  if (cachedPage) {
    page.value = cachedPage;
  }
  try {
    const result = await getContent('PAYMENT_AGREEMENT');
    page.value = result.data;
    appCache.set('content:PAYMENT_AGREEMENT', result.data);
  } catch {
    // 保留缓存或默认加载态。
  }
});
</script>

<style scoped>
.content-page {
  min-height: 100vh;
  padding: 28px 20px;
  background: var(--app-bg);
  color: var(--app-text);
}

.content-page h1 {
  margin: 0 0 22px;
  font-size: 24px;
  font-weight: 600;
}

.content-page article {
  white-space: pre-wrap;
  border-radius: 8px;
  padding: 18px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
  color: var(--app-text-muted);
  font-size: 15px;
  line-height: 1.9;
}
</style>
