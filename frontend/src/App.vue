<template>
  <router-view />
  <AppTabbar v-if="showTabbar" />
  <div v-if="visibleAnnouncement" class="announcement-mask" @click.self="closeAnnouncement">
    <section class="announcement-dialog" role="dialog" aria-modal="true" aria-labelledby="announcement-title">
      <h2 id="announcement-title">{{ visibleAnnouncement.title }}</h2>
      <p class="announcement-time">发布时间：{{ formatAnnouncementDate(visibleAnnouncement) }}</p>
      <article>{{ visibleAnnouncement.content }}</article>
      <button type="button" @click="closeAnnouncement">我知道了</button>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import AppTabbar from '@/components/AppTabbar.vue';
import { getActiveAnnouncement, type Announcement } from '@/api/system';
import { useAuthStore } from '@/stores/auth';

const route = useRoute();
const authStore = useAuthStore();
const visibleAnnouncement = ref<Announcement | null>(null);
const showTabbar = computed(() => route.meta.showTabbar === true);

watch(
  () => authStore.isLoggedIn,
  (isLoggedIn) => {
    if (isLoggedIn) {
      loadAnnouncement();
      return;
    }
    visibleAnnouncement.value = null;
  },
  { immediate: true }
);

async function loadAnnouncement() {
  try {
    const result = await getActiveAnnouncement();
    const announcement = result.data;
    if (!announcement) {
      return;
    }
    const readKey = getAnnouncementReadKey(announcement);
    if (localStorage.getItem(readKey) === '1') {
      return;
    }
    visibleAnnouncement.value = announcement;
  } catch {
    visibleAnnouncement.value = null;
  }
}

function closeAnnouncement() {
  if (visibleAnnouncement.value) {
    localStorage.setItem(getAnnouncementReadKey(visibleAnnouncement.value), '1');
  }
  visibleAnnouncement.value = null;
}

function getAnnouncementReadKey(announcement: Announcement) {
  const userKey = authStore.user?.id || 'guest';
  const version = announcement.updatedAt || announcement.createdAt || 'initial';
  return `yunxi_announcement_read_${userKey}_${announcement.id}_${version}`;
}

function formatAnnouncementDate(announcement: Announcement) {
  const date = new Date(announcement.updatedAt || announcement.createdAt || '');
  if (Number.isNaN(date.getTime())) {
    return '';
  }
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}/${month}/${day}`;
}
</script>

<style scoped>
.announcement-mask {
  position: fixed;
  inset: 0;
  z-index: 80;
  display: grid;
  place-items: center;
  padding: 22px;
  background: rgba(13, 20, 32, 0.42);
  backdrop-filter: blur(8px);
}

.announcement-dialog {
  display: grid;
  width: min(100%, 360px);
  max-height: min(72vh, 560px);
  gap: 18px;
  border: 1px solid var(--app-border);
  border-radius: 8px;
  padding: 22px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
  color: var(--app-text);
}

.announcement-dialog h2 {
  margin: 0;
  font-size: 21px;
  font-weight: 700;
  line-height: 1.35;
}

.announcement-time {
  margin: -8px 0 0;
  color: var(--app-text-muted);
  font-size: 13px;
  line-height: 1.4;
}

.announcement-dialog article {
  overflow: auto;
  white-space: pre-wrap;
  color: var(--app-text-muted);
  font-size: 15px;
  line-height: 1.8;
}

.announcement-dialog button {
  height: 48px;
  border: 0;
  border-radius: 8px;
  background: var(--app-primary);
  color: #fff;
  font-size: 16px;
  font-weight: 650;
}
</style>
