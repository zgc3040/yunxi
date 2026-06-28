<script setup>
import { nextTick, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchPlatformConfigs, savePlatformConfigs } from '../../api/adminPlatform'
import { resolveApiError } from '../../api/http'

const loading = ref(false)
const activeSection = ref('docs')
const cardRefs = ref([])

const sections = [
  { key: 'docs', label: '协议内容' },
  { key: 'notice', label: '购买须知' },
  { key: 'contact', label: '联系客服配置' },
  { key: 'icons', label: '聊天卡片配置' },
  { key: 'chat', label: '对话配置' },
  { key: 'aimodel', label: 'AI 模型配置' },
]

const savingCard = ref(null)

const DOC_KEYS = ['serviceAgreementTitle', 'serviceAgreement', 'privacyPolicyTitle', 'privacyPolicy',
  'userNoticeTitle', 'userNotice', 'securityTitle', 'security', 'faqTitle', 'faq']
const CONTACT_KEYS = ['customerServiceTitle', 'customerServiceDesc', 'customerServiceQrcode',
  'customerServiceWechat', 'customerServicePhone', 'customerServiceEmail']
const ICON_KEYS = ['homeCardAvatarUrl', 'homeChatName', 'homeChatConversation', 'homeChatCharDelay']
const NOTICE_KEYS = ['purchaseNotice']
const CHAT_CONFIG_KEYS = ['maxPromptChars', 'maxContextTurns', 'replyMaxChars']
const AIMODEL_KEYS = ['extraApiKeys', 'chatThreadPoolMax', 'chatThreadPoolCoreMax']

const form = reactive({
  _activeDoc: 'service',
  serviceAgreementTitle: '服务协议',
  serviceAgreement: '',
  privacyPolicyTitle: '隐私政策',
  privacyPolicy: '',
  userNoticeTitle: '用户须知',
  userNotice: '',
  securityTitle: '安全与合规性说明',
  security: '',
  faqTitle: '常见问题',
  faq: '',
  customerServiceTitle: '联系客服',
  customerServiceDesc: '如有问题请联系客服获取帮助。',
  customerServiceQrcode: '',
  customerServiceWechat: '',
  customerServicePhone: '',
  customerServiceEmail: '',
  homeCardAvatarUrl: '',
  homeCardAvatarName: '',
  homeChatName: '',
  homeChatConversation: '',
  homeChatCharDelay: '180',
  purchaseNotice: '',
  maxPromptChars: '20000',
  maxContextTurns: '40',
  replyMaxChars: '200',
  extraApiKeys: '',
  chatThreadPoolMax: '200',
  chatThreadPoolCoreMax: '120',
})

let observer = null

async function loadConfig() {
  loading.value = true
  try {
    const [contentRes, chatRes, aiModelRes] = await Promise.all([
      fetchPlatformConfigs('content'),
      fetchPlatformConfigs('chat'),
      fetchPlatformConfigs('ai_model'),
    ])
    for (const item of contentRes.data) {
      if (item.configKey in form) {
        form[item.configKey] = item.configValue || ''
      }
    }
    for (const item of chatRes.data) {
      if (item.configKey in form) {
        form[item.configKey] = item.configValue || ''
      }
    }
    for (const item of aiModelRes.data) {
      if (item.configKey in form) {
        form[item.configKey] = item.configValue || ''
      }
    }
  } catch (error) {
    ElMessage.error(resolveApiError(error, '内容配置加载失败'))
  } finally {
    loading.value = false
  }
}

async function saveCard(cardId, keys, group = 'content') {
  savingCard.value = cardId
  try {
    const payload = keys.map(configKey => ({ configKey, configValue: form[configKey] || '' }))
    await savePlatformConfigs(group, payload)
    ElMessage.success('已保存')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  } finally {
    savingCard.value = null
  }
}

function scrollToSection(key) {
  activeSection.value = key
  const idx = sections.findIndex((s) => s.key === key)
  const card = cardRefs.value[idx]
  if (card) {
    card.scrollIntoView({ behavior: 'smooth', block: 'center' })
  }
}

function handleImageUpload(key, file) {
  const rawFile = file?.raw || file
  if (!rawFile) return false
  if (!['image/png', 'image/jpeg', 'image/webp', 'image/gif'].includes(rawFile.type)) {
    ElMessage.warning('仅支持 PNG、JPEG、WebP 或 GIF 图片')
    return false
  }
  if (rawFile.size > 2 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过 2MB')
    return false
  }
  const reader = new FileReader()
  reader.onload = () => {
    form[key] = String(reader.result || '')
    form.homeCardAvatarName = rawFile.name
  }
  reader.readAsDataURL(rawFile)
  return false
}

function removeAvatar() {
  form.homeCardAvatarUrl = ''
  form.homeCardAvatarName = ''
}

// Conversation editor
const chatExpanded = ref(false)
const chatMessages = ref([])

function parseConversationToRows(raw) {
  if (!raw || !raw.trim()) return []
  const lines = raw.split('\n').filter(line => line.trim())
  const result = []
  for (const line of lines) {
    const pipeIdx = line.indexOf('|')
    if (pipeIdx === -1) continue
    const sender = line.slice(0, pipeIdx).trim().toUpperCase()
    const text = line.slice(pipeIdx + 1).trim()
    if (!text) continue
    if (sender !== 'AI' && sender !== 'USER') continue
    result.push({ sender, text })
  }
  return result
}

function syncConversationToForm() {
  form.homeChatConversation = chatMessages.value
    .map(m => `${m.sender}|${m.text}`)
    .join('\n')
}

function addChatMessage(sender = 'AI') {
  chatMessages.value.push({ sender, text: '' })
}

function removeChatMessage(idx) {
  chatMessages.value.splice(idx, 1)
  syncConversationToForm()
}

function moveChatMessage(idx, direction) {
  const target = idx + direction
  if (target < 0 || target >= chatMessages.value.length) return
  const arr = chatMessages.value
  ;[arr[idx], arr[target]] = [arr[target], arr[idx]]
  syncConversationToForm()
}

watch(() => form.homeChatConversation, (val) => {
  // only parse when loaded from server (chatMessages is empty)
  if (chatMessages.value.length === 0 && val) {
    chatMessages.value = parseConversationToRows(val)
  }
})

// sync on text change in any row
function onChatTextChange() {
  syncConversationToForm()
}

function setupObserver() {
  observer = new IntersectionObserver(
    (entries) => {
      for (const entry of entries) {
        if (entry.isIntersecting) {
          const idx = cardRefs.value.indexOf(entry.target)
          if (idx >= 0) {
            activeSection.value = sections[idx].key
          }
        }
      }
    },
    { threshold: 0.3 },
  )
  cardRefs.value.forEach((el) => { if (el) observer.observe(el) })
}

onMounted(() => {
  loadConfig()
  nextTick(setupObserver)
})

onUnmounted(() => {
  if (observer) observer.disconnect()
})
</script>

<template>
  <section class="table-section" v-loading="loading">
    <div class="table-header">
      <div>
        <p class="eyebrow">Content Config</p>
        <h2>内容配置</h2>
      </div>
    </div>

    <el-tabs v-model="activeSection" class="content-config-tabs" @tab-change="scrollToSection">
      <el-tab-pane v-for="s in sections" :key="s.key" :label="s.label" :name="s.key" />
    </el-tabs>

    <div class="ccp-cards">
      <!-- Card 0: 协议内容 -->
      <div :ref="el => cardRefs[0] = el" class="ccp-card">
        <div class="ccp-card-header">
          <div>
            <h3>协议内容</h3>
            <p>维护用户端展示的服务协议、隐私政策和用户须知</p>
          </div>
        </div>
        <el-form label-width="90px" class="ccp-form">
          <el-form-item label="文档选择">
            <el-select v-model="form._activeDoc" placeholder="选择文档" size="large" style="width: 100%">
              <el-option label="服务协议" value="service" />
              <el-option label="隐私政策" value="privacy" />
              <el-option label="用户须知" value="notice" />
              <el-option label="安全与合规性说明" value="security" />
              <el-option label="常见问题" value="faq" />
            </el-select>
          </el-form-item>
          <el-form-item label="标题">
            <el-input
              v-if="form._activeDoc === 'privacy'"
              v-model="form.privacyPolicyTitle"
              size="large"
              maxlength="60"
              placeholder="请输入标题"
            />
            <el-input
              v-else-if="form._activeDoc === 'notice'"
              v-model="form.userNoticeTitle"
              size="large"
              maxlength="60"
              placeholder="请输入标题"
            />
            <el-input
              v-else-if="form._activeDoc === 'security'"
              v-model="form.securityTitle"
              size="large"
              maxlength="60"
              placeholder="请输入标题"
            />
            <el-input
              v-else-if="form._activeDoc === 'faq'"
              v-model="form.faqTitle"
              size="large"
              maxlength="60"
              placeholder="请输入标题"
            />
            <el-input
              v-else
              v-model="form.serviceAgreementTitle"
              size="large"
              maxlength="60"
              placeholder="请输入标题"
            />
          </el-form-item>
          <el-form-item label="正文">
            <el-input
              v-if="form._activeDoc === 'privacy'"
              v-model="form.privacyPolicy"
              type="textarea"
              :autosize="{ minRows: 10, maxRows: 20 }"
              placeholder="请输入隐私政策正文"
            />
            <el-input
              v-else-if="form._activeDoc === 'notice'"
              v-model="form.userNotice"
              type="textarea"
              :autosize="{ minRows: 10, maxRows: 20 }"
              placeholder="请输入用户须知正文"
            />
            <el-input
              v-else-if="form._activeDoc === 'security'"
              v-model="form.security"
              type="textarea"
              :autosize="{ minRows: 10, maxRows: 20 }"
              placeholder="请输入安全与合规性说明正文"
            />
            <el-input
              v-else-if="form._activeDoc === 'faq'"
              v-model="form.faq"
              type="textarea"
              :autosize="{ minRows: 10, maxRows: 20 }"
              placeholder="请输入常见问题正文"
            />
            <el-input
              v-else
              v-model="form.serviceAgreement"
              type="textarea"
              :autosize="{ minRows: 10, maxRows: 20 }"
              placeholder="请输入服务协议正文"
            />
          </el-form-item>
        </el-form>
        <div class="ccp-card-footer">
          <el-button type="primary" :loading="savingCard === 'docs'" @click="saveCard('docs', DOC_KEYS)">保存</el-button>
        </div>
      </div>

      <!-- Card 1: 购买须知 -->
      <div :ref="el => cardRefs[1] = el" class="ccp-card">
        <div class="ccp-card-header">
          <div>
            <h3>购买须知</h3>
            <p>支付页面下方显示的购买说明，每行一条</p>
          </div>
        </div>
        <el-form label-width="0" class="ccp-form">
          <el-form-item>
            <el-input
              v-model="form.purchaseNotice"
              type="textarea"
              :autosize="{ minRows: 8, maxRows: 20 }"
              placeholder="请输入购买须知，每行一条"
            />
          </el-form-item>
        </el-form>
        <div class="ccp-card-footer">
          <el-button type="primary" :loading="savingCard === 'notice'" @click="saveCard('notice', NOTICE_KEYS)">保存</el-button>
        </div>
      </div>

      <!-- Card 2: 联系客服配置 -->
      <div :ref="el => cardRefs[2] = el" class="ccp-card">
        <div class="ccp-card-header">
          <div>
            <h3>联系客服配置</h3>
            <p>配置用户端联系客服页面展示的联系方式和二维码</p>
          </div>
        </div>
        <el-form label-width="90px" class="ccp-form">
          <el-form-item label="页面标题">
            <el-input v-model="form.customerServiceTitle" size="large" maxlength="40" placeholder="例如：联系客服" />
          </el-form-item>
          <el-form-item label="描述文字">
            <el-input v-model="form.customerServiceDesc" type="textarea" :rows="2" maxlength="200" placeholder="页面描述文字" />
          </el-form-item>
          <el-form-item label="客服二维码">
            <el-upload
              :show-file-list="false"
              :before-upload="(file) => handleImageUpload('customerServiceQrcode', file)"
              :auto-upload="false"
              accept="image/*"
              @change="(file) => handleImageUpload('customerServiceQrcode', file)"
            >
              <div v-if="form.customerServiceQrcode" class="ccp-upload-preview">
                <img :src="form.customerServiceQrcode" alt="客服二维码" />
                <span class="ccp-upload-mask" @click.stop="form.customerServiceQrcode = ''">移除</span>
              </div>
              <div v-else class="ccp-upload-trigger">
                <span>+</span>
                <em>点击上传二维码</em>
              </div>
            </el-upload>
          </el-form-item>
          <el-form-item label="客服微信">
            <el-input v-model="form.customerServiceWechat" size="large" placeholder="微信号" />
          </el-form-item>
          <el-form-item label="客服电话">
            <el-input v-model="form.customerServicePhone" size="large" placeholder="客服电话号码" />
          </el-form-item>
          <el-form-item label="客服邮箱">
            <el-input v-model="form.customerServiceEmail" size="large" placeholder="客服邮箱地址" />
          </el-form-item>
        </el-form>
        <div class="ccp-card-footer">
          <el-button type="primary" :loading="savingCard === 'contact'" @click="saveCard('contact', CONTACT_KEYS)">保存</el-button>
        </div>
      </div>

      <!-- Card 3: 聊天卡片配置 -->
      <div :ref="el => cardRefs[3] = el" class="ccp-card">
        <div class="ccp-card-header">
          <div>
            <h3>聊天卡片配置</h3>
            <p>配置用户端首页聊天预览的头像、名称和对话内容</p>
          </div>
        </div>
        <el-form label-width="100px" class="ccp-form">
          <el-form-item label="头像与名称">
            <div class="chat-basic-row">
              <el-upload
                :show-file-list="false"
                :before-upload="(file) => handleImageUpload('homeCardAvatarUrl', file)"
                :auto-upload="false"
                accept="image/*"
                @change="(file) => handleImageUpload('homeCardAvatarUrl', file)"
              >
                <div v-if="form.homeCardAvatarUrl" class="chat-avatar-preview">
                  <img :src="form.homeCardAvatarUrl" alt="" />
                </div>
                <div v-else class="chat-avatar-trigger">+</div>
              </el-upload>
              <el-input v-model="form.homeChatName" maxlength="20" placeholder="聊天名称，如 沈知序" />
            </div>
          </el-form-item>
          <el-form-item label="对话内容">
            <div class="chat-editor">
              <div class="chat-summary" @click="chatExpanded = !chatExpanded">
                <span>{{ chatMessages.length }} 条消息</span>
                <span class="chat-expand-icon" :class="{ open: chatExpanded }">&#9654;</span>
              </div>
              <div v-show="chatExpanded" class="chat-rows">
                <div v-for="(msg, idx) in chatMessages" :key="idx" class="chat-row">
                  <span class="chat-badge" :class="msg.sender === 'AI' ? 'chat-badge-ai' : 'chat-badge-user'" @click="msg.sender = msg.sender === 'AI' ? 'USER' : 'AI'; syncConversationToForm()">
                    {{ msg.sender === 'AI' ? 'AI' : '我' }}
                  </span>
                  <input v-model="msg.text" class="chat-input" @input="onChatTextChange" />
                  <span class="chat-row-ops">
                    <span v-if="idx > 0" @click="moveChatMessage(idx, -1)">&#9650;</span>
                    <span v-if="idx < chatMessages.length - 1" @click="moveChatMessage(idx, 1)">&#9660;</span>
                    <span class="chat-del" @click="removeChatMessage(idx)">&times;</span>
                  </span>
                </div>
                <div class="chat-add-row">
                  <span class="chat-add-btn" @click="addChatMessage('AI')">+ AI</span>
                  <span class="chat-add-btn" @click="addChatMessage('USER')">+ 用户</span>
                </div>
              </div>
            </div>
          </el-form-item>
          <el-form-item label="打字速度">
            <div style="display: flex; align-items: center; gap: 8px">
              <el-input-number v-model.number="form.homeChatCharDelay" :min="50" :max="500" :step="10" controls-position="right" />
              <span style="color: #909399; font-size: 13px; white-space: nowrap">毫秒/字（越小越快）</span>
            </div>
          </el-form-item>
        </el-form>
        <div class="ccp-card-footer">
          <el-button type="primary" :loading="savingCard === 'icons'" @click="saveCard('icons', ICON_KEYS)">保存</el-button>
        </div>
      </div>

      <!-- Card 4: 对话配置 -->
      <div :ref="el => cardRefs[4] = el" class="ccp-card">
        <div class="ccp-card-header">
          <div>
            <h3>对话配置</h3>
            <p>控制每次请求发给模型的最大字符数和对话历史保留轮数。修改后立即生效，调大时注意 token 消耗。</p>
          </div>
        </div>
        <el-form label-width="140px" class="ccp-form">
          <el-form-item label="最大提示词字符">
            <div style="display: flex; align-items: center; gap: 8px">
              <el-input-number v-model.number="form.maxPromptChars" :min="5000" :max="100000" :step="1000" controls-position="right" />
              <span style="color: #909399; font-size: 13px; white-space: nowrap">字符（约 1.2~1.5 倍 token 数）</span>
            </div>
          </el-form-item>
          <el-form-item label="最大对话历史轮数">
            <div style="display: flex; align-items: center; gap: 8px">
              <el-input-number v-model.number="form.maxContextTurns" :min="1" :max="200" :step="5" controls-position="right" />
              <span style="color: #909399; font-size: 13px; white-space: nowrap">轮（每轮含用户+AI各一条消息）</span>
            </div>
          </el-form-item>
          <el-form-item label="回复最大字符">
            <div style="display: flex; align-items: center; gap: 8px">
              <el-input-number v-model.number="form.replyMaxChars" :min="10" :max="1000" :step="10" controls-position="right" />
              <span style="color: #909399; font-size: 13px; white-space: nowrap">字符（智能在标点处断句，默认 200）</span>
            </div>
          </el-form-item>
        </el-form>
        <div class="ccp-card-footer">
          <el-button type="primary" :loading="savingCard === 'chat'" @click="saveCard('chat', CHAT_CONFIG_KEYS, 'chat')">保存</el-button>
        </div>
      </div>

      <!-- Card 5: AI 模型配置 -->
      <div :ref="el => cardRefs[5] = el" class="ccp-card">
        <div class="ccp-card-header">
          <div>
            <h3>AI 模型配置</h3>
            <p>配置 API Key 负载均衡和聊天线程池大小，修改后 30-60 秒内自动生效</p>
          </div>
        </div>
        <el-form label-width="140px" class="ccp-form">
          <el-form-item label="备用 API Key">
            <el-input
              v-model="form.extraApiKeys"
              type="textarea"
              :rows="3"
              placeholder="多个 Key 用英文逗号分隔，例如：key2,key3,key4"
            />
            <div style="color: #909399; font-size: 12px; margin-top: 4px">
              与主 Key 轮询负载均衡，支持动态增减，修改后无需重启
            </div>
          </el-form-item>
          <el-form-item label="线程池最大线程">
            <div style="display: flex; align-items: center; gap: 8px">
              <el-input-number v-model.number="form.chatThreadPoolMax" :min="20" :max="500" :step="10" controls-position="right" />
              <span style="color: #909399; font-size: 13px; white-space: nowrap">同时处理的聊天请求数上限</span>
            </div>
          </el-form-item>
          <el-form-item label="核心线程上限">
            <div style="display: flex; align-items: center; gap: 8px">
              <el-input-number v-model.number="form.chatThreadPoolCoreMax" :min="4" :max="500" :step="10" controls-position="right" />
              <span style="color: #909399; font-size: 13px; white-space: nowrap">自适应扩容的上限（自动根据负载调整）</span>
            </div>
          </el-form-item>
        </el-form>
        <div class="ccp-card-footer">
          <el-button type="primary" :loading="savingCard === 'aimodel'" @click="saveCard('aimodel', AIMODEL_KEYS, 'ai_model')">保存</el-button>
        </div>
      </div>
    </div>
  </section>
</template>


<style scoped src="./ContentConfigPage.css"></style>
