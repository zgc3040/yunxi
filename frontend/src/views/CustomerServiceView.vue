<template>
  <MobileLayout :show-tabbar="false">
    <main class="service-page">
      <section class="qr-panel">
        <img v-if="config.qrUrl" :src="config.qrUrl" alt="客服二维码" />
        <div v-else class="qr-empty">客服二维码</div>
        <h1>扫码关注联系客服</h1>
        <p>服务时间：{{ config.serviceTime || '09:00 - 12:00 至 13:30 - 18:00' }}</p>
        <small>{{ config.tip || '请勿着急，客服会在第一时间处理。' }}</small>
      </section>
      <button class="save-button" type="button" @click="saveQr">保存二维码图片</button>
    </main>
  </MobileLayout>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import MobileLayout from '@/layouts/MobileLayout.vue';
import { getCustomerServiceConfig, type CustomerServiceConfig } from '@/api/system';
import { useAppCacheStore } from '@/stores/appCache';

const appCache = useAppCacheStore();
const config = ref<CustomerServiceConfig>({ qrUrl: '', serviceTime: '', tip: '' });

onMounted(async () => {
  appCache.hydrate();
  const cachedConfig = appCache.get<CustomerServiceConfig>('customer-service');
  if (cachedConfig) {
    config.value = cachedConfig;
  }
  try {
    const result = await getCustomerServiceConfig();
    config.value = result.data;
    appCache.set('customer-service', result.data);
  } catch {
    // 保留缓存或默认文案。
  }
});

function saveQr() {
  if (!config.value.qrUrl) {
    window.alert('后台暂未配置客服二维码');
    return;
  }
  const link = document.createElement('a');
  link.href = config.value.qrUrl;
  link.download = 'customer-service-qr.png';
  link.click();
}
</script>

<style scoped>
.service-page {
  min-height: 100vh;
  margin: -18px -16px -82px;
  padding: 110px 24px 40px;
  background: var(--app-bg);
  color: var(--app-text);
  text-align: center;
}

.qr-panel {
  display: grid;
  justify-items: center;
  gap: 22px;
  width: min(100%, 420px);
  margin: 0 auto;
  border-radius: 8px;
  padding: 28px 18px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
}

.qr-panel img,
.qr-empty {
  width: 180px;
  height: 180px;
  background: var(--app-surface-strong);
}

.qr-panel img {
  object-fit: cover;
}

.qr-empty {
  display: grid;
  place-items: center;
  color: var(--app-text-muted);
}

.qr-panel h1 {
  margin: 0;
  font-size: 22px;
  font-weight: 500;
}

.qr-panel p,
.qr-panel small {
  margin: 0;
  color: var(--app-text-muted);
  font-size: 16px;
  line-height: 1.7;
}

.save-button {
  width: min(100%, 360px);
  height: 58px;
  margin-top: 48px;
  border: 0;
  border-radius: 8px;
  background: var(--app-primary);
  color: #fff;
  font-size: 20px;
}
</style>
