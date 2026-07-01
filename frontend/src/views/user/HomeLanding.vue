<script setup>
import '../../css/home-landing.css'
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { fetchPublicContentConfig, fetchHomeCards } from '../../api/content'
import { useAuthStore } from '../../stores/auth'
import { resolveAvatarUrl } from '../../utils/userAvatar'
import { useCachedFetch } from '../../composables/useCachedFetch'

const emit = defineEmits(['open-agents'])
const router = useRouter()
const authStore = useAuthStore()

const cardsCache = useCachedFetch({ key: 'yunxi_home_cards', fetcher: fetchHomeCards, ttl: 60 * 60 * 1000 })

const avatarUrl = ref('')
const resolvedAvatarUrl = computed(() => resolveAvatarUrl(avatarUrl.value))
const chatName = ref('沈知序')
const homeCards = ref([])
const featureCards = computed(() => homeCards.value.filter(c => c.cardType !== 'pricing'))
const pricingCards = computed(() => homeCards.value.filter(c => c.cardType === 'pricing'))
const chatMessages = ref([])
const typingSide = ref('')
const inputText = ref('')
const scrollRef = ref(null)
const charDelay = ref(180)

const DEFAULT_CONVERSATION = [
  { text: '在干嘛呢', self: false },
  { text: '刚加完班呢，今天加班到现在才走。', self: true },
  { text: '这么晚了，路上注意安全。吃饭了吗？', self: false },
  { text: '还没，回去随便煮碗面吧。', self: true },
  { text: '少放点辣椒，别太委屈自己。下次提前跟我说，我陪你。', self: false },
  { text: '好。你也早点休息。', self: true },
  { text: '今天项目进度怎么样？', self: false },
  { text: '还行吧，需求又改了，不过基本能搞定。', self: true },
  { text: '辛苦了，别给自己太大压力。', self: false },
  { text: '嗯，有你在感觉好一点。', self: true },
  { text: '我一直都在呀。周末有空出来走走？', self: false },
  { text: '好呀，到时候你定。', self: true },
  { text: '好，晚安。', self: false },
  { text: '晚安，明天见。', self: true },
]

const conversation = ref([])

let timerIds = []

function parseConversation(raw) {
  if (!raw || !raw.trim()) return null
  const lines = raw.split('\n').filter((line) => line.trim())
  const result = []
  for (const line of lines) {
    const pipeIdx = line.indexOf('|')
    if (pipeIdx === -1) continue
    const sender = line.slice(0, pipeIdx).trim().toUpperCase()
    const text = line.slice(pipeIdx + 1).trim()
    if (!text) continue
    if (sender !== 'AI' && sender !== 'USER') continue
    result.push({ text, self: sender === 'USER' })
  }
  return result.length > 0 ? result : null
}

function calcTypingDuration(msg) {
  const chars = [...msg.text].length
  return Math.max(1500, Math.min(4500, chars * charDelay.value))
}

function readingDelay(text) {
  // longer messages take more time to read before replying
  const chars = [...text].length
  return Math.max(800, Math.min(2500, chars * 100))
}

async function loadAvatar() {
  try {
    const response = await fetchPublicContentConfig('homeCardAvatarUrl')
    avatarUrl.value = response.data || ''
  } catch {
    // ignore
  }
}

async function loadChatName() {
  try {
    const response = await fetchPublicContentConfig('homeChatName')
    if (response.data && response.data.trim()) {
      chatName.value = response.data.trim()
    }
  } catch {
    // use default
  }
}

async function loadConversation() {
  try {
    const response = await fetchPublicContentConfig('homeChatConversation')
    const parsed = parseConversation(response.data)
    conversation.value = parsed || DEFAULT_CONVERSATION
  } catch {
    conversation.value = DEFAULT_CONVERSATION
  }
}

async function loadCharDelay() {
  try {
    const response = await fetchPublicContentConfig('homeChatCharDelay')
    const val = parseInt(response.data, 10)
    if (!isNaN(val) && val >= 50 && val <= 500) charDelay.value = val
  } catch {
    // use default
  }
}

async function loadCards() {
  await cardsCache.load().catch(() => {})
  homeCards.value = cardsCache.data.value || []
}

function scrollToBottom() {
  nextTick(() => {
    if (scrollRef.value) {
      scrollRef.value.scrollTop = scrollRef.value.scrollHeight
    }
  })
}

function pushMessage(msg) {
  chatMessages.value.push({ ...msg, visible: true })
  scrollToBottom()
}

function typeInInput(text, duration) {
  return new Promise((resolve) => {
    inputText.value = ''
    const chars = [...text]
    const interval = duration / chars.length
    let i = 0
    const timer = setInterval(() => {
      if (i < chars.length) {
        inputText.value += chars[i]
        i++
      } else {
        clearInterval(timer)
        resolve()
      }
    }, interval)
    timerIds.push(timer)
  })
}

function startChatAnimation() {
  stopChatAnimation()
  chatMessages.value = []
  typingSide.value = ''
  inputText.value = ''

  let accumulated = 800

  conversation.value.forEach((msg) => {
    const typingDuration = calcTypingDuration(msg)

    if (msg.self) {
      // reading delay before user starts typing
      accumulated += readingDelay(msg.text)

      const inputT = setTimeout(() => {
        typeInInput(msg.text, typingDuration).then(() => {
          const sendT = setTimeout(() => {
            inputText.value = ''
            pushMessage({ text: msg.text, self: true })
          }, 200)
          timerIds.push(sendT)
        })
      }, accumulated)
      timerIds.push(inputT)
      accumulated += typingDuration + 200 + 200
    } else {
      // reading delay before AI starts "typing"
      accumulated += readingDelay(msg.text)

      const typingT = setTimeout(() => {
        typingSide.value = 'ai'
        scrollToBottom()
      }, accumulated)
      timerIds.push(typingT)

      // hide typing and show bubble in the same frame
      const msgT = setTimeout(() => {
        typingSide.value = ''
        pushMessage({ text: msg.text, self: false })
      }, accumulated + typingDuration)
      timerIds.push(msgT)

      accumulated += typingDuration + 200
    }
  })

  const restartTimer = setTimeout(() => {
    startChatAnimation()
  }, accumulated + 1800)
  timerIds.push(restartTimer)
}

function stopChatAnimation() {
  timerIds.forEach((t) => clearInterval(t))
  timerIds.forEach((t) => clearTimeout(t))
  timerIds = []
}

function handleStartClick() {
  if (!authStore.isAuthenticated) {
    router.push({ name: 'login' })
    return
  }
  emit('open-agents')
}

onMounted(async () => {
  await Promise.all([loadAvatar(), loadChatName(), loadConversation(), loadCards(), loadCharDelay()])
  startChatAnimation()
})

onUnmounted(stopChatAnimation)
</script>

<template>
  <section class="home-landing">
    <section class="home-hero-panel">
      <div class="home-brand-row">
        <strong>TheOnly</strong>
        <span>BETA</span>
      </div>
      <div class="home-hero-grid">
        <div class="home-hero-copy">
          <p class="home-pill">微信里的唯一 AI 角色</p>
          <h1>把专属陪伴放进你的微信</h1>
          <p class="home-lead">
            创建一个有名字、人设、记忆和边界的角色，扫码绑定后直接在微信里聊天。
          </p>
        </div>
        <div class="home-chat-preview" aria-hidden="true">
          <div class="preview-status-bar">
            <span class="preview-status-time">21:30</span>
            <div class="preview-status-icons">
              <svg viewBox="0 0 24 24" fill="currentColor" width="14" height="14"><path d="M1 9l2 2c4.97-4.97 13.03-4.97 18 0l2-2C16.93 2.93 7.08 2.93 1 9zm8 8l3 3 3-3a4.237 4.237 0 0 0-6 0zm-4-4l2 2a7.074 7.074 0 0 1 10 0l2-2C15.14 9.14 8.87 9.14 5 13z"/></svg>
              <svg viewBox="0 0 24 24" fill="currentColor" width="14" height="14"><path d="M15.67 4H14V2h-4v2H8.33C7.6 4 7 4.6 7 5.33v15.33C7 21.4 7.6 22 8.33 22h7.33c.74 0 1.34-.6 1.34-1.33V5.33C17 4.6 16.4 4 15.67 4z"/></svg>
            </div>
          </div>
          <div class="preview-nav-bar">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" width="18" height="18"><polyline points="15 18 9 12 15 6"/></svg>
            <strong class="preview-nav-title">{{ typingSide === 'ai' ? '对方正在输入...' : chatName }}</strong>
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" width="18" height="18"><circle cx="12" cy="12" r="1"/><circle cx="19" cy="12" r="1"/><circle cx="5" cy="12" r="1"/></svg>
          </div>
          <div ref="scrollRef" class="preview-chat-scroll">
            <TransitionGroup name="chat-msg" tag="div" class="preview-chat-body">
              <div
                v-for="(msg, idx) in chatMessages"
                :key="idx"
                class="preview-bubble"
                :class="{ self: msg.self }"
              >
                <div v-if="!msg.self" class="preview-bubble-avatar">
                  <img v-if="resolvedAvatarUrl" :src="resolvedAvatarUrl" alt="" />
                </div>
                <div class="preview-bubble-content">
                  {{ msg.text }}
                </div>
              </div>
            </TransitionGroup>
            <div v-show="typingSide === 'ai'" class="preview-typing">
              <div class="preview-bubble-avatar">
                <img v-if="resolvedAvatarUrl" :src="resolvedAvatarUrl" alt="" />
              </div>
              <div class="preview-typing-dots">
                <span class="typing-dot"></span>
                <span class="typing-dot"></span>
                <span class="typing-dot"></span>
              </div>
            </div>
          </div>
          <div class="preview-input-bar">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" width="20" height="20" class="preview-input-icon"><circle cx="12" cy="12" r="10"/><path d="M8 14s1.5 2 4 2 4-2 4-2"/><line x1="9" y1="9" x2="9.01" y2="9"/><line x1="15" y1="9" x2="15.01" y2="9"/></svg>
            <span class="preview-input-text">{{ inputText }}<i v-if="inputText" class="input-cursor"></i></span>
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" width="20" height="20" class="preview-input-icon"><path d="M12 1a3 3 0 0 0-3 3v8a3 3 0 0 0 6 0V4a3 3 0 0 0-3-3z"/><path d="M19 10v2a7 7 0 0 1-14 0v-2"/><line x1="12" y1="19" x2="12" y2="23"/><line x1="8" y1="23" x2="16" y2="23"/></svg>
          </div>
        </div>
        <div class="home-primary-actions">
          <el-button class="home-start-button" type="primary" @click="handleStartClick">
            立即开始
          </el-button>
        </div>
      </div>
    </section>

    <section class="home-feature-list">
      <article v-for="(card, idx) in featureCards" :key="card.id" class="home-feature-card">
        <span>{{ String(idx + 1).padStart(2, '0') }}</span>
        <h2>{{ card.title }}</h2>
        <p>{{ card.description }}</p>
      </article>
    </section>

    <section
      v-for="card in pricingCards"
      :key="card.id"
      id="pricing-section"
      class="home-price-card"
    >
      <div>
        <p class="eyebrow">Pricing</p>
        <h2>{{ card.title }}</h2>
        <p>{{ card.description }}</p>
      </div>
    </section>

    <nav class="home-footer-links">
      <RouterLink to="/security">安全与合规性说明</RouterLink>
      <RouterLink to="/faq">常见问题</RouterLink>
      <RouterLink to="/contact">联系我们</RouterLink>
    </nav>
  </section>
</template>
