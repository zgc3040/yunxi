<script setup>
import { useAdminDashboardPage } from '../../composables/useAdminDashboardPage'

const {
  loading,
  dataReady,
  userTotal,
  memberTotal,
  platformRoles,
  userRoles,
  newUsersToday,
  orderStats,
  recentOrders,
  recentAudits,
  display,
  clock,
  greeting,
  memberRate,
  donutR,
  donutC,
  donutOffset,
  sparkData,
  sparklinePath,
  sparklineArea,
  formatTime,
  formatAmount,
  formatTokenCount,
  payStatusMap,
  auditResultMap,
  auditResultType,
  contentTypeLabel,
} = useAdminDashboardPage()
</script>

<template>
  <section class="dashboard">
    <!-- Hero Banner -->
    <div class="dash-hero">
      <div class="dash-hero-content">
        <div>
          <h2>{{ greeting }}，管理员</h2>
          <p>欢迎回到 TheOnly 管理后台，这是你的平台数据概览。</p>
        </div>
        <div class="dash-hero-clock">{{ clock }}</div>
      </div>
      <div class="dash-hero-glow"></div>
    </div>

    <!-- Key Metrics -->
    <div class="dash-metrics" :class="{ 'dash-metrics-ready': dataReady }">
      <!-- Users -->
      <div class="dash-mc" style="--accent: #409eff; --accent-bg: rgba(64,158,255,0.08)">
        <div class="dash-mc-top">
          <div class="dash-mc-icon-wrap">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>
          </div>
          <div class="dash-mc-meta">
            <span>用户总数</span>
            <strong>{{ display.users.toLocaleString() }}</strong>
          </div>
        </div>
        <svg class="dash-spark" viewBox="0 0 120 36" preserveAspectRatio="none">
          <path :d="sparklineArea(sparkData.users)" fill="rgba(64,158,255,0.12)" />
          <path :d="sparklinePath(sparkData.users)" fill="none" stroke="#409eff" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
        </svg>
      </div>

      <!-- Members -->
      <div class="dash-mc" style="--accent: #67c23a; --accent-bg: rgba(103,194,58,0.08)">
        <div class="dash-mc-top">
          <div class="dash-mc-icon-wrap">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 2l3.09 6.26L22 9.27l-5 4.87 1.18 6.88L12 17.77l-6.18 3.25L7 14.14 2 9.27l6.91-1.01L12 2z"/></svg>
          </div>
          <div class="dash-mc-meta">
            <span>会员用户</span>
            <strong>{{ display.members.toLocaleString() }}</strong>
          </div>
          <div class="dash-mc-rate">{{ memberRate }}%</div>
        </div>
        <svg class="dash-spark" viewBox="0 0 120 36" preserveAspectRatio="none">
           <path :d="sparklineArea(sparkData.members)" fill="rgba(103,194,58,0.12)" />
           <path :d="sparklinePath(sparkData.members)" fill="none" stroke="#67c23a" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
         </svg>
       </div>

       <!-- New Users Today -->
       <div class="dash-mc" style="--accent: #ff7a45; --accent-bg: rgba(255,122,69,0.08)">
         <div class="dash-mc-top">
           <div class="dash-mc-icon-wrap">
             <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M16 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="8.5" cy="7" r="4"/><line x1="20" y1="8" x2="20" y2="14"/><line x1="23" y1="11" x2="17" y2="11"/></svg>
           </div>
           <div class="dash-mc-meta">
             <span>今日新增</span>
             <strong>{{ display.newToday.toLocaleString() }}</strong>
           </div>
         </div>
       </div>

      <!-- Platform Roles -->
      <div class="dash-mc" style="--accent: #906bff; --accent-bg: rgba(144,107,255,0.08)">
        <div class="dash-mc-top">
          <div class="dash-mc-icon-wrap">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="7" height="7"/><rect x="14" y="3" width="7" height="7"/><rect x="14" y="14" width="7" height="7"/><rect x="3" y="14" width="7" height="7"/></svg>
          </div>
          <div class="dash-mc-meta">
            <span>平台角色</span>
            <strong>{{ display.pRoles.toLocaleString() }}</strong>
          </div>
        </div>
        <svg class="dash-spark" viewBox="0 0 120 36" preserveAspectRatio="none">
          <path :d="sparklineArea(sparkData.roles)" fill="rgba(144,107,255,0.12)" />
          <path :d="sparklinePath(sparkData.roles)" fill="none" stroke="#906bff" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
        </svg>
      </div>

      <!-- User Roles -->
      <div class="dash-mc" style="--accent: #e6a23c; --accent-bg: rgba(230,162,60,0.08)">
        <div class="dash-mc-top">
          <div class="dash-mc-icon-wrap">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>
          </div>
          <div class="dash-mc-meta">
            <span>用户角色</span>
            <strong>{{ display.uRoles.toLocaleString() }}</strong>
          </div>
        </div>
      </div>

      <!-- Token Used -->
      <div class="dash-mc" style="--accent: #00c1de; --accent-bg: rgba(0,193,222,0.08)">
        <div class="dash-mc-top">
          <div class="dash-mc-icon-wrap">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M13 2L3 14h9l-1 8 10-12h-9l1-8z"/></svg>
          </div>
          <div class="dash-mc-meta">
            <span>Token 消耗</span>
            <strong>{{ formatTokenCount(display.tokenUsed) }}</strong>
          </div>
        </div>
      </div>
    </div>

    <!-- Middle Row: Donut + Progress -->
    <div class="dash-middle">
      <!-- Donut Chart -->
      <div class="dash-donut-card">
        <div class="dash-donut-wrap">
          <svg viewBox="0 0 100 100" class="dash-donut-svg">
            <circle cx="50" cy="50" :r="donutR" fill="none" stroke="#f0f2f5" stroke-width="10" />
            <circle cx="50" cy="50" :r="donutR" fill="none" stroke="#67c23a" stroke-width="10"
              stroke-linecap="round"
              :stroke-dasharray="donutC"
              :stroke-dashoffset="donutOffset"
              transform="rotate(-90 50 50)"
              class="dash-donut-ring" />
          </svg>
          <div class="dash-donut-center">
            <strong>{{ memberRate }}%</strong>
            <span>转化率</span>
          </div>
        </div>
        <div class="dash-donut-legend">
          <div class="dash-donut-legend-item">
            <i style="background: #67c23a"></i>
            <span>会员用户 <strong>{{ memberTotal }}</strong></span>
          </div>
          <div class="dash-donut-legend-item">
            <i style="background: #f0f2f5"></i>
            <span>普通用户 <strong>{{ userTotal - memberTotal }}</strong></span>
          </div>
          <div class="dash-donut-legend-item">
            <i style="background: #409eff"></i>
            <span>用户总数 <strong>{{ userTotal }}</strong></span>
          </div>
        </div>
      </div>

      <!-- Quick Actions -->
      <div class="dash-quick-card">
        <h3>快捷操作</h3>
        <div class="dash-quick-grid">
          <router-link to="/user-management" class="dash-quick-btn">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/></svg>
            <span>用户管理</span>
          </router-link>
          <router-link to="/orders" class="dash-quick-btn">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="1" y="4" width="22" height="16" rx="2" ry="2"/><line x1="1" y1="10" x2="23" y2="10"/></svg>
            <span>订单管理</span>
          </router-link>
          <router-link to="/roles" class="dash-quick-btn">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 2l3.09 6.26L22 9.27l-5 4.87 1.18 6.88L12 17.77l-6.18 3.25L7 14.14 2 9.27l6.91-1.01L12 2z"/></svg>
            <span>角色管理</span>
          </router-link>
          <router-link to="/content-audit" class="dash-quick-btn">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/></svg>
            <span>内容审核</span>
          </router-link>
          <router-link to="/plans" class="dash-quick-btn">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M6 2L3 6v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6l-3-4z"/><line x1="3" y1="6" x2="21" y2="6"/><path d="M16 10a4 4 0 0 1-8 0"/></svg>
            <span>套餐管理</span>
          </router-link>
          <router-link to="/models" class="dash-quick-btn">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="4" y="4" width="16" height="16" rx="2" ry="2"/><rect x="9" y="9" width="6" height="6"/><line x1="9" y1="1" x2="9" y2="4"/><line x1="15" y1="1" x2="15" y2="4"/><line x1="9" y1="20" x2="9" y2="23"/><line x1="15" y1="20" x2="15" y2="23"/><line x1="20" y1="9" x2="23" y2="9"/><line x1="20" y1="14" x2="23" y2="14"/><line x1="1" y1="9" x2="4" y2="9"/><line x1="1" y1="14" x2="4" y2="14"/></svg>
            <span>模型管理</span>
          </router-link>
        </div>
      </div>
    </div>

    <!-- Order Stats -->
    <div class="dash-order-stats">
      <div class="dash-os-header">
        <h3>订单报表</h3>
        <router-link to="/orders" class="dash-link">查看全部 →</router-link>
      </div>
      <div class="dash-os-grid">
        <div class="dash-os-item">
          <div class="dash-os-label">总订单数</div>
          <div class="dash-os-value">{{ orderStats.totalOrders }}</div>
        </div>
        <div class="dash-os-item">
          <div class="dash-os-label">已支付</div>
          <div class="dash-os-value dash-os-green">{{ orderStats.paidOrders }}</div>
        </div>
        <div class="dash-os-item">
          <div class="dash-os-label">今日订单</div>
          <div class="dash-os-value">{{ orderStats.todayOrders }}</div>
        </div>
        <div class="dash-os-item">
          <div class="dash-os-label">今日营收</div>
          <div class="dash-os-value dash-os-orange">¥{{ Number(orderStats.todayRevenue).toFixed(2) }}</div>
        </div>
        <div class="dash-os-item">
          <div class="dash-os-label">总营收</div>
          <div class="dash-os-value dash-os-orange">¥{{ Number(orderStats.totalRevenue).toFixed(2) }}</div>
        </div>
      </div>
    </div>

    <!-- Activity Tables -->
    <div class="dash-bottom">
      <!-- Recent Orders -->
      <div class="dash-panel">
        <div class="dash-panel-header">
          <h3>最近订单</h3>
          <router-link to="/orders" class="dash-link">查看全部 →</router-link>
        </div>
        <div v-if="recentOrders.length" class="dash-table-wrap">
          <table class="dash-table">
            <thead>
              <tr><th>手机号</th><th>套餐</th><th>金额</th><th>状态</th><th>时间</th></tr>
            </thead>
            <tbody>
              <tr v-for="order in recentOrders" :key="order.id">
                <td>{{ order.phone || '-' }}</td>
                <td>{{ order.packageType || '-' }}</td>
                <td class="dash-amount">¥{{ formatAmount(order.amount) }}</td>
                <td>
                  <el-tag :type="order.payStatus === 'PAID' ? 'success' : 'warning'" size="small" effect="plain">
                    {{ payStatusMap[order.payStatus] || order.payStatus }}
                  </el-tag>
                </td>
                <td class="dash-muted">{{ formatTime(order.createTime) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <div v-else class="dash-empty">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" width="32" height="32"><rect x="1" y="4" width="22" height="16" rx="2" ry="2"/><line x1="1" y1="10" x2="23" y2="10"/></svg>
          <span>暂无订单数据</span>
        </div>
      </div>

      <!-- Recent Audit Logs -->
      <div class="dash-panel">
        <div class="dash-panel-header">
          <h3>审核日志</h3>
          <router-link to="/content-audit" class="dash-link">查看全部 →</router-link>
        </div>
        <div v-if="recentAudits.length" class="dash-table-wrap">
          <table class="dash-table">
            <thead>
              <tr><th>用户ID</th><th>类型</th><th>结果</th><th>违规类型</th><th>时间</th></tr>
            </thead>
            <tbody>
              <tr v-for="log in recentAudits" :key="log.id">
                <td>{{ log.user_id }}</td>
                <td>{{ contentTypeLabel[log.content_type] || log.content_type || '-' }}</td>
                <td>
                  <el-tag :type="auditResultType[log.audit_result] || 'info'" size="small" effect="plain">
                    {{ auditResultMap[log.audit_result] || log.audit_result }}
                  </el-tag>
                </td>
                <td>{{ log.violation_type || '-' }}</td>
                <td class="dash-muted">{{ formatTime(log.created_at) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <div v-else class="dash-empty">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" width="32" height="32"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/></svg>
          <span>暂无审核日志</span>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped src="./AdminHome.css"></style>
