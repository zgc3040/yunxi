<template>
  <section class="dashboard-page">
    <div class="stats-grid">
      <el-card v-for="item in statCards" :key="item.label" shadow="never" class="stat-card">
        <span>{{ item.label }}</span>
        <strong :class="{ positive: item.positive }">{{ item.positive ? `+${item.value}` : item.value }}</strong>
      </el-card>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { getStats, type DashboardStats } from '@/api/admin';

const stats = ref<DashboardStats>({
  totalUsers: 0,
  todayNewUsers: 0,
  totalMembers: 0,
  totalTools: 0,
  totalGenerations: 0,
  successGenerations: 0,
  totalTokenUsage: 0
});

const statCards = computed(() => [
  { label: '用户总数', value: stats.value.totalUsers },
  { label: '新增用户数', value: stats.value.todayNewUsers, positive: true },
  { label: '会员数量', value: stats.value.totalMembers },
  { label: 'AI 工具', value: stats.value.totalTools },
  { label: '生成记录', value: stats.value.totalGenerations },
  { label: '成功生成', value: stats.value.successGenerations }
]);

onMounted(async () => {
  const result = await getStats();
  stats.value = result.data;
});
</script>

<style scoped>
.dashboard-page {
  display: grid;
  gap: 16px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 16px;
}

.stat-card {
  min-height: 116px;
}

.stat-card :deep(.positive),
.stat-card strong.positive {
  color: #16a34a;
}

@media (min-width: 1440px) {
  .stats-grid {
    grid-template-columns: repeat(auto-fit, minmax(210px, 1fr));
  }
}
</style>
