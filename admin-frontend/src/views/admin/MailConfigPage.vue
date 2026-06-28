<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchPlatformConfigs, savePlatformConfigs } from '../../api/adminPlatform'
import { resolveApiError } from '../../api/http'
import http from '../../api/http'

const loading = ref(false)
const testSending = ref(false)
const mailConfigured = ref(false)
const form = reactive({
  // SMTP
  host: '', port: '465', username: '', password: '', fromName: '', sslEnabled: 'true',
  // 全局
  alertEmail: '', alertEnabled: 'true',
  // AI 模型
  alert_ai_enabled: 'true', aiCooldownMinutes: '5',
  // AI 恢复
  alert_aiRecovery_enabled: 'true',
  // 支付
  alert_payment_enabled: 'true', paymentCooldownMinutes: '5',
  // 数据库
  alert_db_enabled: 'true', dbCooldownMinutes: '5',
  alert_dbRecovery_enabled: 'true',
  // 用户激增
  alert_userSpike_enabled: 'true', userSpikeCooldownMinutes: '30',
  // 每日汇总
  dailySummaryEnabled: 'true', dailySummaryTime: '09:00',
})

async function loadConfig() {
  loading.value = true
  try {
    const response = await fetchPlatformConfigs('mail')
    for (const item of response.data) {
      form[item.configKey] = item.configValue || ''
      if (item.configKey === 'password' && item.configured) mailConfigured.value = true
    }
  } catch (error) {
    ElMessage.error(resolveApiError(error, '邮件配置加载失败'))
  } finally {
    loading.value = false
  }
}

async function saveConfig() {
  loading.value = true
  try {
    await savePlatformConfigs('mail', Object.entries(form).map(([configKey, configValue]) => ({ configKey, configValue })))
    ElMessage.success('邮件配置已保存')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  } finally {
    loading.value = false
  }
}

async function testSend() {
  if (!form.alertEmail) {
    ElMessage.warning('请先填写告警邮箱')
    return
  }
  testSending.value = true
  try {
    await http.post('/admin/mail/test-send')
    ElMessage.success('测试邮件已发送，请检查邮箱')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '发送失败'))
  } finally {
    testSending.value = false
  }
}

onMounted(loadConfig)
</script>

<template>
  <section class="table-section">
    <div class="table-header">
      <div>
        <p class="eyebrow">Mail Config</p>
        <h2>自动发件邮箱</h2>
      </div>
      <div style="display: flex; gap: 8px;">
        <el-button type="primary" :loading="loading" @click="saveConfig">保存配置</el-button>
        <el-button :loading="testSending" @click="testSend">测试发送</el-button>
      </div>
    </div>

    <!-- SMTP -->
    <div class="payment-config-card">
      <div class="payment-config-header"><div><h3>邮件服务</h3><p>配置 SMTP 发件邮箱参数</p></div></div>
      <div class="payment-config-body">
        <el-form label-width="120px">
          <div class="payment-form-grid">
            <el-form-item label="SMTP 地址"><el-input v-model="form.host" placeholder="smtp.example.com" /></el-form-item>
            <el-form-item label="端口"><el-input v-model="form.port" placeholder="465" /></el-form-item>
            <el-form-item label="邮箱账号"><el-input v-model="form.username" placeholder="noreply@example.com" /></el-form-item>
            <el-form-item label="授权码"><el-input v-model="form.password" type="password" show-password :placeholder="mailConfigured ? '已配置，留空不修改' : '请输入授权码'" /></el-form-item>
            <el-form-item label="发件名称"><el-input v-model="form.fromName" placeholder="邮件发件人显示名称" /></el-form-item>
            <el-form-item label="SSL">
              <el-select v-model="form.sslEnabled" style="width: 100%">
                <el-option label="开启" value="true" />
                <el-option label="关闭" value="false" />
              </el-select>
            </el-form-item>
          </div>
        </el-form>
      </div>
    </div>

    <!-- 告警总控 -->
    <div class="payment-config-card" style="margin-top: 20px;">
      <div class="payment-config-header"><div><h3>告警总控</h3><p>全局开关和收件人配置</p></div></div>
      <div class="payment-config-body">
        <el-form label-width="120px">
          <div class="payment-form-grid">
            <el-form-item label="告警邮箱">
              <el-input v-model="form.alertEmail" placeholder="多个邮箱用逗号分隔" />
            </el-form-item>
            <el-form-item label="全局开关">
              <el-select v-model="form.alertEnabled" style="width: 100%">
                <el-option label="开启" value="true" />
                <el-option label="关闭（暂停所有告警）" value="false" />
              </el-select>
            </el-form-item>
          </div>
          <p style="margin: 0 0 0 120px; font-size: 12px; color: #9a9a9a;">
            支持多个邮箱，用英文逗号分隔。全局关闭后所有告警暂停，包括每日汇总。
          </p>
        </el-form>
      </div>
    </div>

    <!-- AI 模型告警 -->
    <div class="payment-config-card" style="margin-top: 20px;">
      <div class="payment-config-header"><div><h3>AI 模型告警</h3><p>模型调用失败和恢复通知</p></div></div>
      <div class="payment-config-body">
        <el-form label-width="120px">
          <div class="payment-form-grid">
            <el-form-item label="故障告警">
              <el-select v-model="form.alert_ai_enabled" style="width: 100%">
                <el-option label="开启" value="true" />
                <el-option label="关闭" value="false" />
              </el-select>
            </el-form-item>
            <el-form-item label="冷却时间(分钟)">
              <el-input v-model="form.aiCooldownMinutes" placeholder="5" />
            </el-form-item>
            <el-form-item label="恢复通知">
              <el-select v-model="form.alert_aiRecovery_enabled" style="width: 100%">
                <el-option label="开启" value="true" />
                <el-option label="关闭" value="false" />
              </el-select>
            </el-form-item>
          </div>
        </el-form>
      </div>
    </div>

    <!-- 支付告警 -->
    <div class="payment-config-card" style="margin-top: 20px;">
      <div class="payment-config-header"><div><h3>支付告警</h3><p>支付宝/微信支付回调异常</p></div></div>
      <div class="payment-config-body">
        <el-form label-width="120px">
          <div class="payment-form-grid">
            <el-form-item label="告警开关">
              <el-select v-model="form.alert_payment_enabled" style="width: 100%">
                <el-option label="开启" value="true" />
                <el-option label="关闭" value="false" />
              </el-select>
            </el-form-item>
            <el-form-item label="冷却时间(分钟)">
              <el-input v-model="form.paymentCooldownMinutes" placeholder="5" />
            </el-form-item>
          </div>
        </el-form>
      </div>
    </div>

    <!-- 数据库告警 -->
    <div class="payment-config-card" style="margin-top: 20px;">
      <div class="payment-config-header"><div><h3>数据库告警</h3><p>连接异常和恢复通知</p></div></div>
      <div class="payment-config-body">
        <el-form label-width="120px">
          <div class="payment-form-grid">
            <el-form-item label="异常告警">
              <el-select v-model="form.alert_db_enabled" style="width: 100%">
                <el-option label="开启" value="true" />
                <el-option label="关闭" value="false" />
              </el-select>
            </el-form-item>
            <el-form-item label="冷却时间(分钟)">
              <el-input v-model="form.dbCooldownMinutes" placeholder="5" />
            </el-form-item>
            <el-form-item label="恢复通知">
              <el-select v-model="form.alert_dbRecovery_enabled" style="width: 100%">
                <el-option label="开启" value="true" />
                <el-option label="关闭" value="false" />
              </el-select>
            </el-form-item>
          </div>
        </el-form>
      </div>
    </div>

    <!-- 用户激增 -->
    <div class="payment-config-card" style="margin-top: 20px;">
      <div class="payment-config-header"><div><h3>用户激增告警</h3><p>短时间大量注册时提醒</p></div></div>
      <div class="payment-config-body">
        <el-form label-width="120px">
          <div class="payment-form-grid">
            <el-form-item label="告警开关">
              <el-select v-model="form.alert_userSpike_enabled" style="width: 100%">
                <el-option label="开启" value="true" />
                <el-option label="关闭" value="false" />
              </el-select>
            </el-form-item>
            <el-form-item label="冷却时间(分钟)">
              <el-input v-model="form.userSpikeCooldownMinutes" placeholder="30" />
            </el-form-item>
          </div>
        </el-form>
      </div>
    </div>

    <!-- 每日汇总 -->
    <div class="payment-config-card" style="margin-top: 20px;">
      <div class="payment-config-header"><div><h3>每日汇总</h3><p>每天自动发送运行报告</p></div></div>
      <div class="payment-config-body">
        <el-form label-width="120px">
          <div class="payment-form-grid">
            <el-form-item label="汇总开关">
              <el-select v-model="form.dailySummaryEnabled" style="width: 100%">
                <el-option label="开启" value="true" />
                <el-option label="关闭" value="false" />
              </el-select>
            </el-form-item>
            <el-form-item label="发送时间">
              <el-time-picker v-model="form.dailySummaryTime" format="HH:mm" value-format="HH:mm" style="width: 100%" placeholder="选择时间" />
            </el-form-item>
          </div>
        </el-form>
      </div>
    </div>
  </section>
</template>
