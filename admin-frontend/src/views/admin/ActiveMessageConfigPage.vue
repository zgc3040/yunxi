<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchPlatformConfigs, savePlatformConfigs } from '../../api/adminPlatform'
import { resolveApiError } from '../../api/http'

const loading = ref(false)
const replyLoading = ref(false)
const form = reactive({
  enabled: true,
  inactivityMinutes: 360,
  cooldownMinutesMin: 300,
  cooldownMinutesMax: 420,
})

const replyMessages = reactive({
  bannedMessage: '账号已封禁，请联系客服',
  unsupportedMediaMessage: '暂时不支持这种消息类型哦~',
  insufficientQuotaMessage: '额度已耗尽，请前往平台充值或订阅后再继续聊天。',
  imageErrorMessage: '图片识别出错了，平台正在加急抢修中~',
  voiceErrorMessage: '语音识别出错了，平台正在加急抢修中~',
  videoErrorMessage: '视频识别出错了，平台正在加急抢修中~',
  imageUpgradeMessage: '图片理解功能需要升级会员套餐才能使用哦~',
  voiceUpgradeMessage: '语音识别功能需要升级会员套餐才能使用哦~',
  videoUpgradeMessage: '视频理解功能需要升级会员套餐才能使用哦~',
})

async function loadConfig() {
  loading.value = true
  try {
    const response = await fetchPlatformConfigs('activeMessage')
    for (const item of response.data) {
      if (item.configKey === 'enabled') form.enabled = item.configValue === 'true' || item.configValue === '1'
      if (item.configKey === 'inactivityMinutes') form.inactivityMinutes = Number(item.configValue || 360)
      if (item.configKey === 'cooldownMinutesMin') form.cooldownMinutesMin = Number(item.configValue || 300)
      if (item.configKey === 'cooldownMinutesMax') form.cooldownMinutesMax = Number(item.configValue || 420)
    }
  } catch (error) {
    ElMessage.error(resolveApiError(error, '主动消息配置加载失败'))
  } finally {
    loading.value = false
  }
}

async function loadReplyMessages() {
  replyLoading.value = true
  try {
    const response = await fetchPlatformConfigs('replyMessages')
    for (const item of response.data) {
      if (item.configKey in replyMessages && item.configValue) {
        replyMessages[item.configKey] = item.configValue
      }
    }
  } catch (error) {
    ElMessage.error(resolveApiError(error, '回复消息配置加载失败'))
  } finally {
    replyLoading.value = false
  }
}

async function saveConfig() {
  try {
    await savePlatformConfigs('activeMessage', [
      { configKey: 'enabled', configValue: String(form.enabled) },
      { configKey: 'inactivityMinutes', configValue: String(Math.max(1, Number(form.inactivityMinutes || 1))) },
      { configKey: 'cooldownMinutesMin', configValue: String(Math.max(1, Number(form.cooldownMinutesMin || 1))) },
      { configKey: 'cooldownMinutesMax', configValue: String(Math.max(1, Number(form.cooldownMinutesMax || 1))) },
    ])
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  }
}

async function saveReplyMessages() {
  replyLoading.value = true
  try {
    const payload = Object.entries(replyMessages).map(([configKey, configValue]) => ({ configKey, configValue }))
    await savePlatformConfigs('replyMessages', payload)
    ElMessage.success('回复消息配置已保存')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  } finally {
    replyLoading.value = false
  }
}

onMounted(() => {
  loadConfig()
  loadReplyMessages()
})
</script>

<template>
  <section class="table-section" v-loading="loading || replyLoading">
    <div class="table-header">
      <div>
        <p class="eyebrow">Active Message</p>
        <h2>主动消息配置</h2>
      </div>
    </div>

    <!-- Card 1: 主动消息策略 -->
    <div class="payment-config-card">
      <div class="payment-config-header">
        <div>
          <h3>主动消息策略</h3>
          <p>控制角色在用户长时间未发送消息后的主动关心频率，修改后自动保存，下一轮扫描生效</p>
        </div>
        <el-switch v-model="form.enabled" active-text="已开启" inactive-text="已关闭" @change="saveConfig" />
      </div>
      <div class="payment-config-body">
        <el-form label-width="160px">
          <div class="payment-form-grid">
            <el-form-item label="多久未发送后触发">
              <div style="display: flex; align-items: center; gap: 8px">
                <el-input-number v-model="form.inactivityMinutes" :min="1" :max="43200" controls-position="right" @change="saveConfig" />
                <span style="color: #909399; font-size: 13px; white-space: nowrap">分钟</span>
              </div>
            </el-form-item>
            <el-form-item label="主动消息冷却范围">
              <div style="display: flex; align-items: center; gap: 8px">
                <el-input-number v-model="form.cooldownMinutesMin" :min="1" :max="43200" controls-position="right" @change="saveConfig" />
                <span style="color: #909399; font-size: 13px; white-space: nowrap">~</span>
                <el-input-number v-model="form.cooldownMinutesMax" :min="1" :max="43200" controls-position="right" @change="saveConfig" />
                <span style="color: #909399; font-size: 13px; white-space: nowrap">分钟（随机）</span>
              </div>
            </el-form-item>
          </div>
        </el-form>
        <div class="config-tip">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" width="16" height="16"><circle cx="12" cy="12" r="10"/><line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12.01" y2="8"/></svg>
          <span>每次主动消息的冷却时间会在设定范围内随机选取，不同用户/角色的间隔各不相同，更贴近真人节奏。</span>
        </div>
      </div>
    </div>

    <!-- Card 2: 系统回复消息 -->
    <div class="payment-config-card" style="margin-top: 20px">
      <div class="payment-config-header">
        <div>
          <h3>系统回复消息</h3>
          <p>自定义系统自动回复的提示消息，修改后立即生效，不会调用大模型</p>
        </div>
      </div>
      <div class="payment-config-body">
        <el-form label-width="180px">
          <!-- 通用消息 -->
          <div class="reply-group">
            <div class="reply-group-title">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" width="16" height="16"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>
              通用消息
            </div>
            <div class="payment-form-grid">
              <el-form-item label="账号封禁提示">
                <el-input v-model="replyMessages.bannedMessage" maxlength="200" show-word-limit />
              </el-form-item>
              <el-form-item label="不支持的消息类型">
                <el-input v-model="replyMessages.unsupportedMediaMessage" maxlength="200" show-word-limit />
              </el-form-item>
              <el-form-item label="额度不足提示">
                <el-input v-model="replyMessages.insufficientQuotaMessage" maxlength="200" show-word-limit />
              </el-form-item>
            </div>
          </div>

          <!-- 识别错误提示 -->
          <div class="reply-group">
            <div class="reply-group-title">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" width="16" height="16"><circle cx="12" cy="12" r="10"/><line x1="15" y1="9" x2="9" y2="15"/><line x1="9" y1="9" x2="15" y2="15"/></svg>
              识别错误提示
            </div>
            <div class="payment-form-grid">
              <el-form-item label="图片识别出错">
                <el-input v-model="replyMessages.imageErrorMessage" maxlength="200" show-word-limit />
              </el-form-item>
              <el-form-item label="语音识别出错">
                <el-input v-model="replyMessages.voiceErrorMessage" maxlength="200" show-word-limit />
              </el-form-item>
              <el-form-item label="视频识别出错">
                <el-input v-model="replyMessages.videoErrorMessage" maxlength="200" show-word-limit />
              </el-form-item>
            </div>
          </div>

          <!-- 会员升级提示 -->
          <div class="reply-group">
            <div class="reply-group-title">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" width="16" height="16"><path d="M12 2l3.09 6.26L22 9.27l-5 4.87 1.18 6.88L12 17.77l-6.18 3.25L7 14.14 2 9.27l6.91-1.01L12 2z"/></svg>
              会员升级提示
            </div>
            <div class="payment-form-grid">
              <el-form-item label="图片理解权限不足">
                <el-input v-model="replyMessages.imageUpgradeMessage" maxlength="200" show-word-limit />
              </el-form-item>
              <el-form-item label="语音识别权限不足">
                <el-input v-model="replyMessages.voiceUpgradeMessage" maxlength="200" show-word-limit />
              </el-form-item>
              <el-form-item label="视频理解权限不足">
                <el-input v-model="replyMessages.videoUpgradeMessage" maxlength="200" show-word-limit />
              </el-form-item>
            </div>
          </div>
        </el-form>
      </div>
    </div>

    <div class="config-actions">
      <el-button type="primary" :loading="replyLoading" @click="saveReplyMessages">保存回复消息配置</el-button>
    </div>
  </section>
</template>

<style scoped>
.config-tip {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-top: 20px;
  padding: 14px 16px;
  border-radius: 8px;
  background: #f6ffed;
  border: 1px solid #d9f7be;
  font-size: 13px;
  line-height: 1.6;
}

.config-tip svg {
  flex-shrink: 0;
  margin-top: 2px;
  color: #52c41a;
}

.config-tip span {
  color: #595959;
}

.config-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 20px;
}

.reply-group {
  margin-bottom: 24px;
}

.reply-group:last-child {
  margin-bottom: 0;
}

.reply-group-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid #f0f2f5;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.reply-group-title svg {
  color: #909399;
}
</style>
