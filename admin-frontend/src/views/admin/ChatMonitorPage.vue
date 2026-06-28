<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { fetchChatMonitorStats } from '../../api/adminMonitor'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { BarChart, LineChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, MarkPointComponent, MarkLineComponent } from 'echarts/components'
import VChart from 'vue-echarts'

use([CanvasRenderer, BarChart, LineChart, GridComponent, TooltipComponent, MarkPointComponent, MarkLineComponent])

const loading = ref(true)
const refreshing = ref(false)
const stats = ref({})
let timer = null
const refreshInterval = ref(10)
const intervalOptions = [
  { label: '5 秒', value: 5 },
  { label: '10 秒', value: 10 },
  { label: '30 秒', value: 30 },
  { label: '60 秒', value: 60 },
  { label: '手动', value: 0 }
]

function startTimer() {
  if (timer) clearInterval(timer)
  if (refreshInterval.value > 0) {
    timer = setInterval(() => loadStats(true), refreshInterval.value * 1000)
  }
}

watch(refreshInterval, () => startTimer())

async function loadStats(isRefresh = false) {
  if (isRefresh) refreshing.value = true
  else loading.value = true
  try {
    const res = await fetchChatMonitorStats()
    stats.value = res.data || {}
  } catch {
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

function formatUptime(minutes) {
  if (!minutes) return '-'
  if (minutes < 60) return `${minutes} 分钟`
  const hours = Math.floor(minutes / 60)
  const days = Math.floor(hours / 24)
  if (days > 0) return `${days} 天 ${hours % 24} 小时`
  return `${hours} 小时 ${minutes % 60} 分钟`
}

function formatNumber(n) {
  if (n == null) return '0'
  if (n >= 10000) return (n / 10000).toFixed(1) + ' 万'
  return n.toLocaleString()
}

// ECharts: Token 消耗趋势图表配置
const trendChartOption = computed(() => {
  const trend = stats.value.tokenTrendHourly
  if (!trend || !trend.length) return {}

  const hourMap = new Map(trend.map(p => [p.hour, p.totalTokens]))
  const hours = Array.from({ length: 24 }, (_, i) => i)
  const values = hours.map(h => hourMap.get(h) || 0)
  const labels = hours.map(h => `${String(h).padStart(2, '0')}:00`)
  const currentHour = new Date().getHours()
  const hasData = values.some(v => v > 0)

  const barSeries = {
    type: 'bar',
    data: values.map((v, i) => ({
      value: v,
      itemStyle: {
        color: i > currentHour
          ? 'rgba(200,200,200,0.25)'
          : {
              type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
              colorStops: [
                { offset: 0, color: '#409eff' },
                { offset: 1, color: '#79bbff' }
              ]
            },
        borderRadius: [3, 3, 0, 0]
      }
    })),
    barWidth: '50%',
    markPoint: hasData ? {
      symbol: 'pin',
      symbolSize: 36,
      itemStyle: { color: '#f56c6c' },
      label: {
        formatter(p) { return p.value >= 10000 ? (p.value / 10000).toFixed(1) + '万' : String(p.value) },
        fontSize: 10,
        color: '#fff'
      },
      data: [{ type: 'max', name: '峰值' }]
    } : undefined,
    markLine: hasData ? {
      silent: true,
      lineStyle: { type: 'dashed', color: '#e6a23c', width: 1.5 },
      label: {
        formatter(p) {
          const v = p.value
          return '均值: ' + (v >= 10000 ? (v / 10000).toFixed(1) + '万' : v.toLocaleString())
        },
        fontSize: 11,
        color: '#e6a23c',
        position: 'insideEndTop'
      },
      data: [{ type: 'average', name: '均值' }]
    } : undefined
  }

  const lineSeries = {
    type: 'line',
    data: values,
    smooth: true,
    symbol: 'circle',
    symbolSize: 6,
    lineStyle: { width: 2.5, color: '#67c23a' },
    itemStyle: { color: '#67c23a', borderWidth: 2, borderColor: '#fff' },
    areaStyle: {
      color: {
        type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
        colorStops: [
          { offset: 0, color: 'rgba(103,194,58,0.25)' },
          { offset: 1, color: 'rgba(103,194,58,0.02)' }
        ]
      }
    },
    z: 2
  }

  return {
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(255,255,255,0.96)',
      borderColor: '#eee',
      borderWidth: 1,
      textStyle: { color: '#303133', fontSize: 13 },
      formatter(params) {
        const bar = params.find(p => p.seriesType === 'bar')
        const line = params.find(p => p.seriesType === 'line')
        let html = `<div style="font-weight:600;margin-bottom:6px">${bar.name}</div>`
        if (bar) html += `<div style="display:flex;align-items:center;gap:6px"><span style="display:inline-block;width:10px;height:10px;border-radius:2px;background:linear-gradient(180deg,#409eff,#79bbff)"></span>消耗: <b style="margin-left:auto">${bar.value.toLocaleString()}</b></div>`
        if (line) html += `<div style="display:flex;align-items:center;gap:6px;margin-top:2px"><span style="display:inline-block;width:10px;height:3px;border-radius:2px;background:#67c23a"></span>趋势</div>`
        return html
      }
    },
    grid: { left: 58, right: 24, top: 36, bottom: 48 },
    xAxis: {
      type: 'category',
      data: labels,
      axisLine: { lineStyle: { color: '#e0e0e0' } },
      axisTick: { show: false },
      axisLabel: { color: '#909399', fontSize: 11, interval: (idx) => idx % 3 === 0 }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { type: 'dashed', color: '#f0f0f0' } },
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: {
        color: '#909399',
        fontSize: 11,
        formatter(v) {
          if (v >= 10000) return (v / 10000).toFixed(v >= 100000 ? 0 : 1) + '万'
          if (v >= 1000) return (v / 1000).toFixed(1) + 'k'
          return v
        }
      }
    },
    series: hasData ? [barSeries, lineSeries] : [barSeries]
  }
})

// 图表摘要统计
const trendSummary = computed(() => {
  const trend = stats.value.tokenTrendHourly
  if (!trend || !trend.length) return null
  const values = trend.map(p => p.totalTokens)
  const total = values.reduce((s, v) => s + v, 0)
  const max = Math.max(...values)
  const peakPoint = trend.find(p => p.totalTokens === max)
  return {
    total,
    peak: max,
    peakHour: peakPoint ? peakPoint.hour : 0,
    avg: trend.length ? Math.round(total / 24) : 0
  }
})

onMounted(() => {
  loadStats()
  startTimer()
})
onUnmounted(() => { if (timer) clearInterval(timer) })
</script>

<template>
  <section class="table-section" v-loading="loading">
    <div class="table-header">
      <div>
        <p class="eyebrow">Chat Monitor</p>
        <h2>实时监控</h2>
      </div>
      <div style="display:flex;align-items:center;gap:8px">
        <span class="cm-refresh-dot" :class="{ spin: refreshing }">⟳</span>
        <el-select v-model="refreshInterval" size="small" style="width:90px">
          <el-option v-for="opt in intervalOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
        </el-select>
      </div>
    </div>

    <!-- 服务质量 -->
    <div class="cm-section">
      <h3 class="cm-section-title">服务质量</h3>
      <div class="cm-grid cm-grid-4">
        <div class="cm-card">
          <div class="cm-card-label">AI 调用成功率</div>
          <div class="cm-card-value">{{ (stats.aiSuccessRate ?? 0).toFixed(1) }}%</div>
          <el-progress :percentage="stats.aiSuccessRate || 0" :stroke-width="6" :show-text="false"
            :color="(stats.aiSuccessRate || 0) >= 99 ? '#67c23a' : (stats.aiSuccessRate || 0) >= 95 ? '#e6a23c' : '#f56c6c'" />
        </div>
        <div class="cm-card">
          <div class="cm-card-label">内容审核拦截</div>
          <div class="cm-card-value" :style="{ color: stats.auditBlockCount > 0 ? '#f56c6c' : '#67c23a' }">
            {{ stats.auditBlockCount ?? 0 }} 次
          </div>
          <div class="cm-card-sub">今日被拦截的回复</div>
        </div>
        <div class="cm-card">
          <div class="cm-card-label">平均 Prompt Tokens</div>
          <div class="cm-card-value">{{ formatNumber(stats.avgPromptTokens) }}</div>
          <div class="cm-card-sub">每次请求平均输入</div>
        </div>
        <div class="cm-card">
          <div class="cm-card-label">平均 Completion Tokens</div>
          <div class="cm-card-value">{{ formatNumber(stats.avgCompletionTokens) }}</div>
          <div class="cm-card-sub">每次请求平均输出</div>
        </div>
      </div>
      <!-- Top 5 角色 -->
      <div class="cm-card" style="margin-top:16px">
        <div class="cm-card-label">今日最活跃角色 Top 5</div>
        <div v-if="stats.topRoles && stats.topRoles.length">
          <div v-for="(role, idx) in stats.topRoles" :key="role.roleId" class="cm-bar-row">
            <span class="cm-bar-rank">{{ idx + 1 }}</span>
            <span class="cm-bar-name">{{ role.roleName }}</span>
            <div class="cm-bar-track">
              <div class="cm-bar-fill" :style="{ width: (role.messageCount / (stats.topRoles[0]?.messageCount || 1) * 100) + '%' }"></div>
            </div>
            <span class="cm-bar-val">{{ role.messageCount }} 条</span>
          </div>
        </div>
        <div v-else class="cm-empty">暂无数据</div>
      </div>
    </div>

    <!-- 用户行为 -->
    <div class="cm-section">
      <h3 class="cm-section-title">用户行为</h3>
      <div class="cm-grid cm-grid-3">
        <div class="cm-card">
          <div class="cm-card-label">今日活跃用户</div>
          <div class="cm-card-value cm-highlight">{{ stats.todayActiveUsers ?? 0 }}</div>
          <div class="cm-card-sub">发过消息的独立用户</div>
        </div>
        <div class="cm-card">
          <div class="cm-card-label">今日消息总数</div>
          <div class="cm-card-value cm-highlight">{{ formatNumber(stats.todayMessageCount) }}</div>
          <div class="cm-card-sub">用户 + AI 回复</div>
        </div>
        <div class="cm-card">
          <div class="cm-card-label">平均对话轮数</div>
          <div class="cm-card-value">{{ stats.avgConversationRounds ?? 0 }}</div>
          <div class="cm-card-sub">每个用户角色组合</div>
        </div>
        <div class="cm-card">
          <div class="cm-card-label">表情包使用率</div>
          <div class="cm-card-value">{{ (stats.stickerUsageRate ?? 0).toFixed(1) }}%</div>
          <el-progress :percentage="stats.stickerUsageRate || 0" :stroke-width="6" :show-text="false" color="#906bff" />
        </div>
        <div class="cm-card">
          <div class="cm-card-label">长期记忆总数</div>
          <div class="cm-card-value">{{ formatNumber(stats.memoryCount) }}</div>
          <div class="cm-card-sub">AI 积累的对话记忆</div>
        </div>
        <div class="cm-card">
          <div class="cm-card-label">今日主动消息</div>
          <div class="cm-card-value">{{ stats.todayActiveMessageSent ?? 0 }}</div>
          <div class="cm-card-sub">系统主动发送的消息</div>
        </div>
      </div>
    </div>

    <!-- 技术指标 -->
    <div class="cm-section">
      <h3 class="cm-section-title">技术指标</h3>
      <!-- Token 消耗趋势 -->
      <div class="cm-card cm-trend-card" style="margin-bottom:16px">
        <div class="cm-trend-header">
          <div class="cm-card-label">今日 Token 消耗趋势（按小时）</div>
          <div v-if="trendSummary" class="cm-trend-stats">
            <div class="cm-trend-stat">
              <span class="cm-trend-stat-label">总计</span>
              <span class="cm-trend-stat-value">{{ formatNumber(trendSummary.total) }}</span>
            </div>
            <div class="cm-trend-stat">
              <span class="cm-trend-stat-label">峰值</span>
              <span class="cm-trend-stat-value cm-peak">{{ formatNumber(trendSummary.peak) }} <small>{{ String(trendSummary.peakHour).padStart(2,'0') }}:00</small></span>
            </div>
            <div class="cm-trend-stat">
              <span class="cm-trend-stat-label">时均</span>
              <span class="cm-trend-stat-value">{{ formatNumber(trendSummary.avg) }}</span>
            </div>
          </div>
        </div>
        <div v-if="stats.tokenTrendHourly && stats.tokenTrendHourly.length">
          <v-chart :option="trendChartOption" autoresize style="height: 280px" />
        </div>
        <div v-else class="cm-empty">暂无数据</div>
      </div>
      <div class="cm-grid cm-grid-2">
        <!-- JVM -->
        <div class="cm-card">
          <div class="cm-card-label">JVM 状态</div>
          <div class="cm-info-grid">
            <div class="cm-info-row">
              <span>堆内存</span>
              <span>{{ stats.jvmStats?.heapUsedMB ?? '-' }} / {{ stats.jvmStats?.heapMaxMB ?? '-' }} MB</span>
            </div>
            <el-progress :percentage="stats.jvmStats?.heapUsagePercent || 0" :stroke-width="8"
              :color="(stats.jvmStats?.heapUsagePercent || 0) > 80 ? '#f56c6c' : '#409eff'" />
            <div class="cm-info-row">
              <span>活跃线程</span>
              <span>{{ stats.jvmStats?.threadCount ?? '-' }}</span>
            </div>
            <div class="cm-info-row">
              <span>峰值线程</span>
              <span>{{ stats.jvmStats?.peakThreadCount ?? '-' }}</span>
            </div>
            <div class="cm-info-row">
              <span>运行时间</span>
              <span>{{ formatUptime(stats.jvmStats?.jvmUptimeMinutes) }}</span>
            </div>
          </div>
        </div>
        <!-- Redis -->
        <div class="cm-card">
          <div class="cm-card-label">Redis 状态</div>
          <div class="cm-info-grid">
            <div class="cm-info-row">
              <span>连接数</span>
              <span :style="{ color: (stats.redisStats?.connectedClients || 0) > 50 ? '#f56c6c' : '' }">
                {{ stats.redisStats?.connectedClients ?? '-' }}
              </span>
            </div>
            <div class="cm-info-row">
              <span>阻塞连接</span>
              <span :style="{ color: (stats.redisStats?.blockedClients || 0) > 0 ? '#e6a23c' : '' }">
                {{ stats.redisStats?.blockedClients ?? '-' }}
              </span>
            </div>
            <div class="cm-info-row">
              <span>内存占用</span>
              <span>{{ stats.redisStats?.usedMemory ?? '-' }}</span>
            </div>
          </div>
        </div>
      </div>
      <!-- 错误 -->
      <div class="cm-card" style="margin-top:16px">
        <div style="display:flex;justify-content:space-between;align-items:center">
          <div class="cm-card-label">今日错误</div>
          <el-tag :type="(stats.errorCountToday || 0) > 0 ? 'danger' : 'success'" size="small">
            {{ stats.errorCountToday ?? 0 }} 次
          </el-tag>
        </div>
        <div v-if="stats.recentErrors && stats.recentErrors.length" style="margin-top:12px">
          <el-table :data="stats.recentErrors" size="small" stripe max-height="300">
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="errorType" label="类型" width="200" show-overflow-tooltip />
            <el-table-column prop="errorMessage" label="信息" show-overflow-tooltip />
            <el-table-column prop="createdAt" label="时间" width="170" />
          </el-table>
        </div>
        <div v-else class="cm-empty" style="margin-top:12px">暂无错误</div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.cm-refresh-dot {
  font-size: 20px; color: #409eff; display: inline-block; transition: transform 0.3s;
}
.cm-refresh-dot.spin { animation: cm-spin 1s linear infinite; }
@keyframes cm-spin { from { transform: rotate(0deg) } to { transform: rotate(360deg) } }

.cm-section { margin-bottom: 28px; }
.cm-section-title { font-size: 15px; font-weight: 600; color: #303133; margin-bottom: 14px; padding-left: 10px; border-left: 3px solid #409eff; }

.cm-grid { display: grid; gap: 14px; }
.cm-grid-4 { grid-template-columns: repeat(4, 1fr); }
.cm-grid-3 { grid-template-columns: repeat(3, 1fr); }
.cm-grid-2 { grid-template-columns: repeat(2, 1fr); }
@media (max-width: 1200px) {
  .cm-grid-4 { grid-template-columns: repeat(2, 1fr); }
  .cm-grid-3 { grid-template-columns: repeat(2, 1fr); }
}
@media (max-width: 768px) {
  .cm-grid-4, .cm-grid-3, .cm-grid-2 { grid-template-columns: 1fr; }
}

.cm-card {
  background: #fff; border: 1px solid #f0f0f0; border-radius: 10px; padding: 18px 20px;
}
.cm-card-label { font-size: 13px; color: #909399; margin-bottom: 8px; }
.cm-card-value { font-size: 28px; font-weight: 700; color: #303133; line-height: 1.2; margin-bottom: 6px; }
.cm-card-value.cm-highlight { color: #409eff; }
.cm-card-sub { font-size: 12px; color: #c0c4cc; margin-top: 2px; }

/* Top roles bar */
.cm-bar-row { display: flex; align-items: center; gap: 10px; margin-top: 10px; }
.cm-bar-rank { width: 20px; font-size: 13px; font-weight: 600; color: #909399; text-align: center; }
.cm-bar-name { width: 80px; font-size: 13px; color: #303133; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.cm-bar-track { flex: 1; height: 16px; background: #f5f7fa; border-radius: 8px; overflow: hidden; }
.cm-bar-fill { height: 100%; background: linear-gradient(90deg, #409eff, #67c23a); border-radius: 8px; transition: width 0.5s; min-width: 4px; }
.cm-bar-val { font-size: 12px; color: #909399; width: 60px; text-align: right; }

/* Token trend - ECharts */
.cm-trend-card { padding: 20px 24px; }
.cm-trend-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 12px; flex-wrap: wrap; gap: 8px; }
.cm-trend-stats { display: flex; gap: 20px; }
.cm-trend-stat { text-align: center; }
.cm-trend-stat-label { display: block; font-size: 11px; color: #909399; margin-bottom: 2px; }
.cm-trend-stat-value { font-size: 16px; font-weight: 700; color: #303133; }
.cm-trend-stat-value.cm-peak { color: #f56c6c; }
.cm-trend-stat-value small { font-size: 11px; font-weight: 500; color: #909399; }

/* Info grid */
.cm-info-grid { display: flex; flex-direction: column; gap: 10px; }
.cm-info-row { display: flex; justify-content: space-between; font-size: 13px; }
.cm-info-row span:first-child { color: #909399; }
.cm-info-row span:last-child { color: #303133; font-weight: 500; }

.cm-empty { text-align: center; color: #c0c4cc; font-size: 13px; padding: 20px 0; }
</style>
