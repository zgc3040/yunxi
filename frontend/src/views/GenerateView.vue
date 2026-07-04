<template>
  <main class="generate-page" :class="{ 'chat-generate-page': isChatTool }">
    <header class="generate-header">
      <button class="back-button" type="button" aria-label="返回" @click="router.back()">
        <span></span>
      </button>
      <div>
        <h1>{{ tool?.name || '工具信息加载中' }}</h1>
        <p>{{ tool?.description || '请稍候' }}</p>
      </div>
      <button
        v-if="isChatTool"
        class="chat-delete-button"
        type="button"
        aria-label="删除聊天记录"
        @click="showChatDeleteConfirm = true"
      >
        <span></span>
      </button>
    </header>

    <section class="tool-summary" :class="{ 'without-icon': !tool?.icon }">
      <span v-if="tool?.icon" class="tool-mark">
        <img :src="tool.icon" alt="" @error="clearToolIcon" />
      </span>
      <div>
        <strong>{{ tool?.name || '工具信息加载中' }}</strong>
      </div>
    </section>

    <section v-if="isChatTool" class="chat-workspace">
      <label
        v-if="toneField"
        class="form-field chat-tone-field"
        :class="{ 'select-field-open': openSelectField === toneField.field }"
      >
        <span>
          {{ toneField.label }}
          <em v-if="toneField.required">*</em>
        </span>

        <div class="custom-select" :class="{ open: openSelectField === toneField.field }" @click.stop>
          <button type="button" class="select-trigger" @click="toggleSelect(toneField.field)">
            <span>{{ displaySelectValue(toneField) }}</span>
            <i aria-hidden="true"></i>
          </button>
          <div v-if="openSelectField === toneField.field" class="select-menu">
            <button
              v-for="option in toneField.options || []"
              :key="option"
              type="button"
              :class="{ active: formState[toneField.field] === option }"
              @click="chooseSelectOption(toneField.field, option)"
            >
              {{ option }}
            </button>
            <button
              type="button"
              :class="{ active: formState[toneField.field] === OTHER_OPTION_VALUE }"
              @click="chooseSelectOption(toneField.field, OTHER_OPTION_VALUE)"
            >
              其他
            </button>
          </div>
        </div>
        <input
          v-if="formState[toneField.field] === OTHER_OPTION_VALUE"
          v-model.trim="otherInputState[toneField.field]"
          class="other-input"
          :placeholder="`请输入${toneField.label}`"
          type="text"
        />
      </label>

      <section class="chat-panel" aria-label="对话互动">
        <div ref="chatScrollRef" class="chat-scroll">
          <div v-if="chatMessages.length" class="chat-list">
            <article v-for="message in chatMessages" :key="message.id" class="chat-message" :class="message.role">
              <div class="chat-bubble markdown-body" v-html="renderMarkdown(message.content)"></div>
            </article>
            <article v-if="chatWaitingReply" class="chat-message assistant">
              <div class="chat-bubble pending">
                <img class="loading-spinner mini" :src="generateLoadingIcon" alt="" @error="useDefaultLoadingIcon" />
                <span>正在回复...</span>
              </div>
            </article>
          </div>
          <div v-else class="chat-empty">开始输入内容，与{{ tool?.name || 'AI' }}互动</div>
        </div>

        <form class="chat-composer" @submit.prevent="handleChatSend">
          <input
            v-model.trim="chatDraft"
            :disabled="loadingTool || submitting"
            :placeholder="contentField?.placeholder || '请输入你想说的话'"
            type="text"
          />
          <button type="submit" :disabled="loadingTool || submitting || !chatDraft.trim()">发送</button>
        </form>
      </section>

      <p v-if="errorMessage" class="form-error">{{ errorMessage }}</p>
    </section>

    <form v-else class="generate-form" @submit.prevent="handleSubmit">
      <label
        v-for="field in fields"
        :key="field.field"
        class="form-field"
        :class="{ 'select-field-open': openSelectField === field.field }"
      >
        <span>
          {{ field.label }}
          <em v-if="field.required">*</em>
        </span>

        <textarea
          v-if="field.type === 'textarea'"
          v-model.trim="formState[field.field]"
          :placeholder="field.placeholder"
          rows="7"
        ></textarea>

        <template v-else-if="field.type === 'select'">
          <div class="custom-select" :class="{ open: openSelectField === field.field }" @click.stop>
            <button type="button" class="select-trigger" @click="toggleSelect(field.field)">
              <span>{{ displaySelectValue(field) }}</span>
              <i aria-hidden="true"></i>
            </button>
            <div v-if="openSelectField === field.field" class="select-menu">
              <button
                v-for="option in field.options || []"
                :key="option"
                type="button"
                :class="{ active: formState[field.field] === option }"
                @click="chooseSelectOption(field.field, option)"
              >
                {{ option }}
              </button>
              <button
                type="button"
                :class="{ active: formState[field.field] === OTHER_OPTION_VALUE }"
                @click="chooseSelectOption(field.field, OTHER_OPTION_VALUE)"
              >
                其他
              </button>
            </div>
          </div>
          <input
            v-if="formState[field.field] === OTHER_OPTION_VALUE"
            v-model.trim="otherInputState[field.field]"
            class="other-input"
            :placeholder="`请输入${field.label}`"
            type="text"
          />
        </template>

        <input
          v-else
          v-model.trim="formState[field.field]"
          :inputmode="field.type === 'number' ? 'numeric' : 'text'"
          :placeholder="field.placeholder"
          :type="field.type === 'number' ? 'number' : 'text'"
        />
      </label>

      <p v-if="errorMessage" class="form-error">{{ errorMessage }}</p>

      <button class="generate-button" type="submit" :disabled="loadingTool || submitting || !fields.length">
        {{ submitting ? '生成中...' : '生成' }}
      </button>
    </form>

    <section v-if="!isChatTool" ref="resultPanelRef" class="result-panel">
      <div class="result-title">
        <h2>生成结果</h2>
        <div v-if="hasVisiblePreviewContent" class="result-actions">
          <button type="button" @click="copyResult">复制</button>
          <button type="button" @click="handleSubmit">重新生成</button>
          <button type="button" @click="clearResult">清空</button>
        </div>
      </div>
      <article v-if="hasVisiblePreviewContent" class="result-content remar-result">
        <div ref="resultRemarHostRef" class="remar-result-host"></div>
        <pre v-if="submitting && !remarRendered" class="stream-plain-fallback">{{ previewContent }}</pre>
      </article>
      <button v-if="generatedRecordId && hasVisiblePreviewContent && !submitting" class="history-link" type="button" @click="router.push(`/history/${generatedRecordId}`)">
        查看记录
      </button>
      <div v-if="!hasVisiblePreviewContent && (submitting || (!generatedRecordId && generateResultHint))" class="empty-result" :class="{ 'has-hint': !submitting && generateResultHint }">
        <img v-if="submitting" class="loading-spinner" :src="generateLoadingIcon" alt="" @error="useDefaultLoadingIcon" />
        <p v-if="submitting">正在生成内容</p>
        <p v-else class="empty-result-hint">{{ generateResultHint }}</p>
      </div>
    </section>

    <div v-if="copyTip" class="copy-toast" role="status">{{ copyTip }}</div>

    <div v-if="showChatDeleteConfirm" class="chat-confirm-mask" role="dialog" aria-modal="true" aria-labelledby="chat-delete-title">
      <section class="chat-confirm-dialog">
        <h2 id="chat-delete-title">确定删除聊天记录</h2>
        <div class="chat-confirm-actions">
          <button type="button" @click="showChatDeleteConfirm = false">取消</button>
          <button class="confirm-danger" type="button" @click="confirmClearChat">确定</button>
        </div>
      </section>
    </div>
  </main>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { generate, generateStream, getToolDetail, type AiTool, type AiToolInputField } from '@/api/ai';
import { getContent, getUiIconConfig, type ContentPage, type UiIconConfig } from '@/api/system';
import { getProfile } from '@/api/user';
import { useAppCacheStore } from '@/stores/appCache';
import { useAuthStore } from '@/stores/auth';
import { useToolCacheStore } from '@/stores/toolCache';
import { renderMarkdown } from '@/utils/markdown';
import { createRemarRenderer, type RemarRendererHandle } from '@/utils/remarStreamRenderer';

const DEFAULT_LOADING_ICON = '/icons/loading-spinner.png';
const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();
const toolCache = useToolCacheStore();
const appCache = useAppCacheStore();
const tool = ref<AiTool | null>(null);
const loadingTool = ref(false);
const submitting = ref(false);
const chatWaitingReply = ref(false);
const errorMessage = ref('');
const copyTip = ref('');
const previewContent = ref('');
const generatedRecordId = ref<number | null>(null);
const generateLoadingIcon = ref(DEFAULT_LOADING_ICON);
const generateResultHint = ref('');
const formState = reactive<Record<string, string>>({});
const otherInputState = reactive<Record<string, string>>({});
const OTHER_OPTION_VALUE = '__OTHER__';
const CHAT_CACHE_PREFIX = 'yunxi_role_chat';
const CHAT_CACHE_LIMIT = 200;
const CHAT_CACHE_PRUNE_COUNT = 50;
const CHAT_REPLY_DELAY_MIN = 500;
const CHAT_REPLY_DELAY_MAX = 1000;
const openSelectField = ref('');
const chatDraft = ref('');
const chatMessages = ref<Array<{ id: number; role: 'user' | 'assistant'; content: string }>>([]);
const chatScrollRef = ref<HTMLElement | null>(null);
const resultPanelRef = ref<HTMLElement | null>(null);
const resultRemarHostRef = ref<HTMLElement | null>(null);
const remarRendered = ref(false);
const showChatDeleteConfirm = ref(false);
let chatMessageId = 0;
let chatReplyVersion = 0;
let copyTipTimer: number | undefined;
let resultRemarRenderer: RemarRendererHandle | null = null;
let resultRemarHost: HTMLElement | null = null;
// 安全修复：SSE 流可被组件卸载中断，避免卸载后仍消费网络
let streamAbortController: AbortController | null = null;

const currentToolCode = computed(() => String(route.params.toolCode || ''));
const fields = computed<AiToolInputField[]>(() => withArticleLengthField(tool.value));
const isChatTool = computed(() => ['AI_GIRLFRIEND', 'AI_BOYFRIEND'].includes(currentToolCode.value));
const toneField = computed(() => fields.value.find((field) => field.field === 'tone' || field.label.includes('语气')));
const contentField = computed(() => fields.value.find((field) => field.field === 'content' || field.label.includes('聊天内容')));
const hasVisiblePreviewContent = computed(() => previewContent.value.trim().length > 0);

onMounted(() => {
  appCache.hydrate();
  toolCache.hydrate();
  applyCachedLoadingIcon();
  applyCachedGenerateResultHint();
  applyCachedTool();
  loadTool();
  loadGenerateLoadingIcon();
  loadGenerateResultHint();
  window.addEventListener('click', closeSelect);
});

onBeforeUnmount(() => {
  window.removeEventListener('click', closeSelect);
  if (copyTipTimer) {
    window.clearTimeout(copyTipTimer);
  }
  // 安全修复：组件卸载时中断未完成的 SSE 流
  streamAbortController?.abort();
  streamAbortController = null;
  resultRemarRenderer?.unmount();
  resultRemarRenderer = null;
});

watch(currentToolCode, () => {
  resetChatState();
  applyCachedTool();
  loadTool();
});

watch(
  () => [chatMessages.value.length, submitting.value, chatWaitingReply.value],
  () => {
    scrollChatToBottom();
  },
  { flush: 'post' }
);

watch(
  () => [previewContent.value, submitting.value, resultRemarHostRef.value],
  () => {
    renderResultMarkdown();
  },
  { flush: 'post' }
);

function applyCachedTool() {
  const cachedTool = toolCache.getTool(currentToolCode.value);
  if (!cachedTool) {
    tool.value = null;
    return;
  }
  tool.value = { ...cachedTool };
  if (cachedTool.inputSchema.length) {
    initFormState(cachedTool.inputSchema);
  }
}

async function loadTool() {
  if (!currentToolCode.value) {
    return;
  }

  loadingTool.value = true;
  errorMessage.value = '';
  previewContent.value = '';
  generatedRecordId.value = null;
  resetChatState();
  restoreChatState();
  clearFormState();
  if (tool.value?.inputSchema.length) {
    initFormState(tool.value.inputSchema);
  }
  try {
    const result = await getToolDetail(currentToolCode.value);
    tool.value = result.data;
    toolCache.upsertTool(result.data);
    clearFormState();
    initFormState(result.data.inputSchema);
  } catch {
    if (!tool.value || tool.value.code !== currentToolCode.value) {
      tool.value = null;
    }
    errorMessage.value = '工具信息加载失败';
  } finally {
    loadingTool.value = false;
  }
}

async function loadGenerateLoadingIcon() {
  try {
    const result = await getUiIconConfig();
    generateLoadingIcon.value = result.data.generateLoadingIcon || DEFAULT_LOADING_ICON;
    appCache.set('ui-icons', result.data);
  } catch {
    if (!generateLoadingIcon.value) {
      generateLoadingIcon.value = DEFAULT_LOADING_ICON;
    }
  }
}

function applyCachedLoadingIcon() {
  const cachedIcons = appCache.get<UiIconConfig>('ui-icons');
  generateLoadingIcon.value = cachedIcons?.generateLoadingIcon || generateLoadingIcon.value;
}

async function loadGenerateResultHint() {
  try {
    const result = await getContent('GENERATE_RESULT_HINT');
    generateResultHint.value = (result.data.content || '').trim();
    appCache.set('content:GENERATE_RESULT_HINT', result.data);
  } catch {
    generateResultHint.value = '';
  }
}

function applyCachedGenerateResultHint() {
  const cachedContent = appCache.get<ContentPage>('content:GENERATE_RESULT_HINT');
  generateResultHint.value = (cachedContent?.content || '').trim();
}

function initFormState(schema: AiToolInputField[]) {
  schema.forEach((field) => {
    formState[field.field] = field.defaultValue || '';
    if (field.type === 'select') {
      otherInputState[field.field] = '';
    }
  });
}

function withArticleLengthField(currentTool: AiTool | null): AiToolInputField[] {
  const schema = currentTool?.inputSchema || [];
  if (!currentTool || !shouldShowArticleLength(currentTool, schema) || schema.some((field) => field.field === 'length')) {
    return schema;
  }

  const lengthField: AiToolInputField = {
    field: 'length',
    label: '篇幅',
    type: 'select',
    required: false,
    options: ['短篇', '中篇', '长篇']
  };
  const insertIndex = schema.findIndex((field) => field.field === 'style' || field.label.includes('风格'));
  if (insertIndex < 0) {
    return [...schema, lengthField];
  }
  return [...schema.slice(0, insertIndex + 1), lengthField, ...schema.slice(insertIndex + 1)];
}

function shouldShowArticleLength(currentTool: AiTool, schema: AiToolInputField[]) {
  if (isChatTool.value || !schema.some((field) => field.field === 'style' || field.label.includes('风格'))) {
    return false;
    }
    const code = (currentTool.code || '').toUpperCase();
    if (code === 'REMOVE_AI_TRACE') {
      return false;
    }
    const category = (currentTool.category || '').toUpperCase();
  const name = currentTool.name || '';
  const description = currentTool.description || '';
  return category === 'WECHAT_OFFICIAL'
    || category === 'TOUTIAO_CREATION'
    || category === 'XIAOHONGSHU_NOTE'
    || code.includes('ARTICLE')
    || code.startsWith('XHS_')
    || name.includes('文章')
    || name.includes('笔记')
    || description.includes('文章')
    || description.includes('笔记');
}

function clearFormState() {
  closeSelect();
  Object.keys(formState).forEach((key) => {
    delete formState[key];
  });
  Object.keys(otherInputState).forEach((key) => {
    delete otherInputState[key];
  });
}

function syncOtherInput(fieldName: string) {
  if (formState[fieldName] !== OTHER_OPTION_VALUE) {
    otherInputState[fieldName] = '';
  }
}

function toggleSelect(fieldName: string) {
  openSelectField.value = openSelectField.value === fieldName ? '' : fieldName;
}

function closeSelect() {
  openSelectField.value = '';
}

function chooseSelectOption(fieldName: string, value: string) {
  formState[fieldName] = value;
  syncOtherInput(fieldName);
  closeSelect();
}

function displaySelectValue(field: AiToolInputField) {
  const value = formState[field.field];
  if (value === OTHER_OPTION_VALUE) {
    return '其他';
  }
  return value || '请选择';
}

async function handleSubmit() {
  const normalizedInput = buildGenerateInput();
  const missingField = fields.value.find((field) => field.required && !normalizedInput[field.field]);
  if (missingField) {
    errorMessage.value = `请填写${missingField.label}`;
    return;
  }

  submitting.value = true;
  errorMessage.value = '';
  previewContent.value = '';
  generatedRecordId.value = null;
  remarRendered.value = false;
  streamAbortController = new AbortController();
  try {
    await generateStream(
      {
        toolCode: currentToolCode.value,
        input: normalizedInput
      },
      {
        onRecord(recordId) {
          generatedRecordId.value = recordId;
        },
        onChunk(chunk) {
          previewContent.value += chunk;
          scrollResultToBottom();
        },
        onDone(recordId) {
          if (recordId && !generatedRecordId.value) {
            generatedRecordId.value = recordId;
          }
        }
      },
      streamAbortController.signal
    );
    if (!previewContent.value.trim()) {
      throw new Error('生成失败，请稍后重试');
    }
    scrollResultToBottom();
    clearHistoryCache();
    refreshUserProfile();
  } catch (error) {
    errorMessage.value = resolveErrorMessage(error, '生成失败，请稍后重试');
  } finally {
    submitting.value = false;
    renderResultMarkdown();
  }
}

function buildGenerateInput() {
  return fields.value.reduce<Record<string, string>>((input, field) => {
    const value = formState[field.field];
    input[field.field] = value === OTHER_OPTION_VALUE ? (otherInputState[field.field] || '').trim() : value;
    return input;
  }, {});
}

async function refreshUserProfile() {
  try {
    const result = await getProfile();
    authStore.setUser(result.data);
  } catch {
    // 生成结果已经成功返回，剩余次数刷新失败不影响本次使用。
  }
}

function clearResult() {
  previewContent.value = '';
  generatedRecordId.value = null;
  remarRendered.value = false;
  resultRemarRenderer?.unmount();
  resultRemarRenderer = null;
  resultRemarHost = null;
}

function renderResultMarkdown() {
  const host = resultRemarHostRef.value;
  if (!host || !previewContent.value) {
    remarRendered.value = false;
    return;
  }
  if (resultRemarHost && resultRemarHost !== host) {
    resultRemarRenderer?.unmount();
    resultRemarRenderer = null;
  }
  if (!resultRemarRenderer) {
    resultRemarRenderer = createRemarRenderer(host);
    resultRemarHost = host;
  }
  resultRemarRenderer.render({
    content: previewContent.value,
    isStreaming: submitting.value,
    theme: 'light'
  });
  window.requestAnimationFrame(() => {
    remarRendered.value = Boolean(host.textContent?.trim());
  });
}

function scrollResultToBottom() {
  if (isChatTool.value) {
    return;
  }
  nextTick(() => {
    resultPanelRef.value?.scrollIntoView({ block: 'end', behavior: 'smooth' });
  });
}

function resetChatState() {
  chatDraft.value = '';
  chatMessages.value = [];
  chatMessageId = 0;
  chatReplyVersion += 1;
  showChatDeleteConfirm.value = false;
}

function chatCacheKey() {
  const userId = authStore.user?.id || 'guest';
  return `${CHAT_CACHE_PREFIX}:${userId}:${currentToolCode.value}`;
}

function restoreChatState() {
  if (!isChatTool.value) {
    return;
  }
  const raw = localStorage.getItem(chatCacheKey());
  if (!raw) {
    return;
  }
  try {
    const cached = JSON.parse(raw) as Array<{ id?: number; role?: string; content?: string }>;
    const messages = cached
      .filter((message) => (message.role === 'user' || message.role === 'assistant') && typeof message.content === 'string')
      .slice(-CHAT_CACHE_LIMIT)
      .map((message) => ({
        id: ++chatMessageId,
        role: message.role as 'user' | 'assistant',
        content: message.content || ''
      }));
    chatMessages.value = messages;
    scrollChatToBottom();
  } catch {
    localStorage.removeItem(chatCacheKey());
  }
}

function scrollChatToBottom() {
  if (!isChatTool.value) {
    return;
  }
  nextTick(() => {
    const element = chatScrollRef.value;
    if (element) {
      element.scrollTop = element.scrollHeight;
    }
  });
}

function saveChatState() {
  if (!isChatTool.value) {
    return;
  }
  pruneChatMessages();
  const messages = chatMessages.value.map((message) => ({
    role: message.role,
    content: message.content
  }));
  localStorage.setItem(chatCacheKey(), JSON.stringify(messages));
}

function clearChatState() {
  chatReplyVersion += 1;
  chatWaitingReply.value = false;
  chatDraft.value = '';
  chatMessages.value = [];
  chatMessageId = 0;
  localStorage.removeItem(chatCacheKey());
}

function confirmClearChat() {
  clearChatState();
  showChatDeleteConfirm.value = false;
}

function pruneChatMessages() {
  if (chatMessages.value.length <= CHAT_CACHE_LIMIT) {
    return;
  }
  const removeCount = Math.min(CHAT_CACHE_PRUNE_COUNT, chatMessages.value.length - CHAT_CACHE_LIMIT + CHAT_CACHE_PRUNE_COUNT);
  chatMessages.value = chatMessages.value.slice(removeCount);
}

async function handleChatSend() {
  const content = chatDraft.value.trim();
  if (!content) {
    return;
  }

  const userMessage = { id: ++chatMessageId, role: 'user' as const, content };
  chatMessages.value.push(userMessage);
  saveChatState();
  chatDraft.value = '';
  submitting.value = true;
  chatWaitingReply.value = true;
  errorMessage.value = '';
  generatedRecordId.value = null;
  const replyVersion = chatReplyVersion;

  try {
    const result = await generate({
      toolCode: currentToolCode.value,
      input: buildChatGenerateInput(content)
    });
    generatedRecordId.value = result.data.recordId;
    clearHistoryCache();
    refreshUserProfile();
    chatWaitingReply.value = false;
    await appendAssistantReplies(splitAssistantReply(result.data.content), replyVersion);
  } catch (error) {
    chatWaitingReply.value = false;
    chatMessages.value = chatMessages.value.filter((message) => message.id !== userMessage.id);
    saveChatState();
    chatDraft.value = content;
    errorMessage.value = resolveErrorMessage(error, '发送失败，请稍后重试');
  } finally {
    submitting.value = false;
  }
}

async function appendAssistantReplies(replies: string[], replyVersion: number) {
  for (const reply of replies) {
    await wait(randomChatReplyDelay());
    if (replyVersion !== chatReplyVersion) {
      return;
    }
    chatMessages.value.push({
      id: ++chatMessageId,
      role: 'assistant',
      content: reply
    });
    saveChatState();
  }
}

function randomChatReplyDelay() {
  return CHAT_REPLY_DELAY_MIN + Math.floor(Math.random() * (CHAT_REPLY_DELAY_MAX - CHAT_REPLY_DELAY_MIN + 1));
}

function wait(duration: number) {
  return new Promise<void>((resolve) => {
    window.setTimeout(resolve, duration);
  });
}

function buildChatGenerateInput(latestContent: string) {
  const input = buildGenerateInput();
  const contentKey = contentField.value?.field || 'content';
  const historyText = chatMessages.value
    .map((message) => `${message.role === 'user' ? '用户' : 'AI'}：${message.content}`)
    .join('\n');
  input[contentKey] = chatMessages.value.length > 1 ? `以下是当前对话，请根据上下文自然回复。\n${historyText}` : latestContent;
  input._latestMessageTitle = latestContent;
  return input;
}

function clearHistoryCache() {
  appCache.remove(`history:first-page:${authStore.user?.id || 'guest'}`);
}

function splitAssistantReply(content: string) {
  const plainText = (content || '').replace(/\r\n/g, '\n').trim();
  if (!plainText) {
    return [];
  }
  const lineParts = plainText
    .split(/\n+/)
    .map((line) => line.trim())
    .filter(Boolean);
  if (lineParts.length > 1) {
    return lineParts.slice(0, 4);
  }
  const sentenceParts = plainText
    .split(/(?<=[。！？!?~～])\s*/)
    .map((line) => line.trim())
    .filter(Boolean);
  return (sentenceParts.length > 1 ? sentenceParts : [plainText]).slice(0, 4);
}

function clearToolIcon() {
  if (tool.value) {
    tool.value.icon = '';
  }
}

function useDefaultLoadingIcon() {
  generateLoadingIcon.value = DEFAULT_LOADING_ICON;
}

async function copyResult() {
  if (!previewContent.value) {
    return;
  }
  const text = previewContent.value.trim();
  try {
    await navigator.clipboard.writeText(text);
    errorMessage.value = '';
    showCopyTip('复制成功');
  } catch {
    try {
      copyTextFallback(text);
      errorMessage.value = '';
      showCopyTip('复制成功');
    } catch {
      showCopyTip('复制失败，请手动选择内容复制');
    }
  }
}

function copyTextFallback(text: string) {
  const textarea = document.createElement('textarea');
  textarea.value = text;
  textarea.setAttribute('readonly', 'readonly');
  textarea.style.position = 'fixed';
  textarea.style.left = '0';
  textarea.style.top = '0';
  textarea.style.width = '1px';
  textarea.style.height = '1px';
  textarea.style.opacity = '0';
  document.body.appendChild(textarea);
  textarea.focus();
  textarea.select();
  textarea.setSelectionRange(0, textarea.value.length);
  document.execCommand('copy');
  document.body.removeChild(textarea);
}

function showCopyTip(message: string) {
  copyTip.value = message;
  if (copyTipTimer) {
    window.clearTimeout(copyTipTimer);
  }
  copyTipTimer = window.setTimeout(() => {
    copyTip.value = '';
  }, 1400);
}

function resolveErrorMessage(error: unknown, fallback: string) {
  if (typeof error === 'object' && error && 'message' in error) {
    const code = (error as { code?: number }).code;
    if (code === 20002) {
      return '账号无调用权限请联系客服';
    }
    const message = (error as { message?: string }).message;
    if (message && /timeout/i.test(message)) {
      return '生成时间较长，请稍后在历史记录中查看结果';
    }
    if (message) {
      return message;
    }
  }
  return fallback;
}

</script>

<style scoped>
.generate-page {
  width: 100%;
  min-height: 100vh;
  overflow-x: hidden;
  padding: clamp(14px, 4vw, 18px) clamp(12px, 4vw, 16px) clamp(28px, 8vw, 36px);
  background: var(--app-bg);
  color: var(--app-text);
}

.generate-page.chat-generate-page {
  display: grid;
  height: 100dvh;
  min-height: 0;
  grid-template-rows: auto auto minmax(0, 1fr);
  overflow: hidden;
  padding-bottom: max(12px, env(safe-area-inset-bottom));
}

.generate-header {
  display: flex;
  align-items: center;
  gap: clamp(10px, 3.5vw, 14px);
  margin-bottom: clamp(14px, 4vw, 18px);
}

.generate-header > div {
  min-width: 0;
  flex: 1 1 auto;
}

.back-button {
  display: grid;
  width: clamp(38px, 11vw, 42px);
  height: clamp(38px, 11vw, 42px);
  flex: 0 0 auto;
  place-items: center;
  border: 0;
  border-radius: 21px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
}

.back-button span {
  width: 13px;
  height: 13px;
  border-bottom: 3px solid var(--app-text);
  border-left: 3px solid var(--app-text);
  transform: rotate(45deg);
}

.chat-delete-button {
  display: grid;
  width: 34px;
  height: 34px;
  flex: 0 0 auto;
  place-items: center;
  border: 0;
  border-radius: 17px;
  background: transparent;
  -webkit-tap-highlight-color: transparent;
}

.chat-delete-button span {
  width: 18px;
  height: 18px;
  background: var(--app-danger);
  mask: url('/icons/delete-record.svg') center / contain no-repeat;
  -webkit-mask: url('/icons/delete-record.svg') center / contain no-repeat;
}

.chat-delete-button:active {
  opacity: 0.72;
}

.generate-header h1 {
  margin: 0;
  font-size: clamp(21px, 6vw, 24px);
  font-weight: 650;
}

.generate-header p {
  margin: 6px 0 0;
  color: var(--app-text-muted);
  font-size: 14px;
  line-height: 1.45;
}

.tool-summary {
  display: flex;
  align-items: center;
  gap: clamp(10px, 3.5vw, 14px);
  min-height: clamp(68px, 20vw, 78px);
  border-radius: 8px;
  padding: clamp(13px, 4vw, 16px);
  background:
    linear-gradient(135deg, color-mix(in srgb, var(--app-primary) 16%, transparent), color-mix(in srgb, var(--app-success) 12%, transparent)),
    var(--app-surface);
  box-shadow: var(--app-shadow);
}

.tool-summary.without-icon {
  min-height: 64px;
}

.tool-mark {
  display: grid;
  width: 48px;
  height: 48px;
  flex: 0 0 auto;
  place-items: center;
}

.tool-mark img {
  display: block;
  width: 42px;
  height: 42px;
  filter: none;
  object-fit: contain;
}

.tool-summary strong {
  display: block;
}

.tool-summary strong {
  font-size: 18px;
}

.generate-form {
  display: grid;
  gap: 16px;
  margin-top: 18px;
}

.chat-workspace {
  display: grid;
  gap: 14px;
  margin-top: 18px;
}

.chat-generate-page .chat-workspace {
  display: flex;
  min-height: 0;
  height: 100%;
  flex-direction: column;
  overflow: hidden;
}

.chat-tone-field {
  padding: 14px;
  border-radius: 8px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
}

.chat-panel {
  display: grid;
  grid-template-rows: minmax(0, 1fr) auto;
  height: clamp(360px, 58vh, 620px);
  min-height: 0;
  border-radius: 8px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
  overflow: hidden;
}

.chat-generate-page .chat-panel {
  height: auto;
  min-height: 0;
  flex: 1 1 auto;
  margin: 0 2px 8px;
}

.chat-scroll {
  display: flex;
  min-height: 0;
  max-height: 100%;
  overflow-x: hidden;
  overflow-y: auto;
  overscroll-behavior: contain;
  padding: 12px 12px 12px;
  -webkit-overflow-scrolling: touch;
}

.chat-list {
  display: grid;
  width: 100%;
  align-content: start;
  gap: 12px;
}

.chat-message {
  display: flex;
  width: 100%;
}

.chat-message.user {
  justify-content: flex-end;
}

.chat-message.assistant {
  justify-content: flex-start;
}

.chat-bubble {
  max-width: min(82%, 560px);
  border-radius: 8px;
  padding: 10px 12px;
  color: var(--app-text);
  font-size: 15px;
  line-height: 1.65;
  word-break: break-word;
}

.chat-message.user .chat-bubble {
  background: var(--app-primary);
  color: #fff;
  border-bottom-right-radius: 3px;
}

.chat-message.assistant .chat-bubble {
  background: var(--app-surface-strong);
  border-bottom-left-radius: 3px;
}

.chat-bubble :deep(p) {
  margin: 0 0 8px;
}

.chat-bubble :deep(p:last-child) {
  margin-bottom: 0;
}

.markdown-body :deep(h1),
.markdown-body :deep(h2),
.markdown-body :deep(h3),
.markdown-body :deep(h4) {
  margin: 0.8em 0 0.45em;
  line-height: 1.35;
  font-weight: 700;
}

.markdown-body :deep(h1) {
  font-size: 1.24em;
}

.markdown-body :deep(h2) {
  font-size: 1.16em;
}

.markdown-body :deep(h3) {
  font-size: 1.08em;
}

.markdown-body :deep(h4) {
  font-size: 1em;
}

.markdown-body :deep(p) {
  margin: 0 0 0.85em;
  line-height: 1.75;
}

.markdown-body :deep(p:last-child),
.markdown-body :deep(ul:last-child),
.markdown-body :deep(ol:last-child),
.markdown-body :deep(blockquote:last-child),
.markdown-body :deep(pre:last-child) {
  margin-bottom: 0;
}

.markdown-body :deep(strong) {
  font-weight: 650;
}

.markdown-body :deep(ul),
.markdown-body :deep(ol) {
  margin: 0 0 0.85em;
  padding-left: 1.35em;
}

.markdown-body :deep(li) {
  margin: 0.28em 0;
  line-height: 1.7;
}

.markdown-body :deep(blockquote) {
  margin: 0 0 0.85em;
  padding: 0.1em 0 0.1em 0.85em;
  border-left: 3px solid var(--app-border);
  color: var(--app-text-muted);
}

.markdown-body :deep(code) {
  border-radius: 5px;
  padding: 0.12em 0.36em;
  background: rgba(148, 163, 184, 0.18);
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, "Liberation Mono", monospace;
  font-size: 0.92em;
}

.markdown-body :deep(pre) {
  max-width: 100%;
  margin: 0 0 0.95em;
  overflow-x: auto;
  border-radius: 8px;
  padding: 12px;
  background: #f6f8fa;
  color: #24292f;
}

.markdown-body :deep(pre code) {
  display: block;
  padding: 0;
  background: transparent;
  white-space: pre;
}

.markdown-body :deep(a) {
  color: var(--app-primary);
  word-break: break-all;
}

.chat-message.user .markdown-body :deep(a),
.chat-message.user .markdown-body :deep(blockquote) {
  color: rgba(255, 255, 255, 0.9);
}

.chat-message.user .markdown-body :deep(code) {
  background: rgba(255, 255, 255, 0.18);
}

.chat-bubble.pending {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: var(--app-text-muted);
}

.loading-spinner.mini {
  width: 18px;
  height: 18px;
}

.chat-empty {
  display: grid;
  width: 100%;
  place-items: center;
  color: var(--app-text-muted);
  text-align: center;
  font-size: 15px;
}

.chat-composer {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 76px;
  flex: 0 0 auto;
  gap: 10px;
  border-top: 1px solid var(--app-border);
  padding: 12px;
  background: color-mix(in srgb, var(--app-surface) 92%, var(--app-bg));
}

.chat-composer input {
  width: 100%;
  height: 46px;
  border: 1px solid var(--app-border);
  border-radius: 8px;
  outline: 0;
  background: var(--app-bg);
  color: var(--app-text);
  padding: 0 14px;
  font-size: 15px;
}

.chat-composer input:focus {
  border-color: var(--app-primary);
}

.chat-composer input::placeholder {
  color: var(--app-text-subtle);
}

.chat-composer button {
  height: 46px;
  border: 0;
  border-radius: 8px;
  background: var(--app-primary);
  color: #fff;
  font-size: 15px;
  font-weight: 650;
}

.chat-composer button:disabled {
  opacity: 0.55;
}

.chat-confirm-mask {
  position: fixed;
  inset: 0;
  z-index: 50;
  display: grid;
  place-items: center;
  padding: 24px;
  background: rgba(15, 23, 42, 0.38);
}

.chat-confirm-dialog {
  width: min(300px, 100%);
  border-radius: 10px;
  padding: 22px 20px 18px;
  background: var(--app-surface);
  box-shadow: 0 18px 48px rgba(15, 23, 42, 0.24);
}

.chat-confirm-dialog h2 {
  margin: 0;
  color: var(--app-text);
  text-align: center;
  font-size: 18px;
  font-weight: 650;
}

.chat-confirm-actions {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin-top: 20px;
}

.chat-confirm-actions button {
  height: 40px;
  border: 0;
  border-radius: 8px;
  background: var(--app-surface-strong);
  color: var(--app-text);
  font-size: 15px;
}

.chat-confirm-actions .confirm-danger {
  background: var(--app-danger);
  color: #fff;
}

.form-field {
  position: relative;
  z-index: 1;
  display: grid;
  gap: 10px;
  min-width: 0;
}

.form-field.select-field-open {
  z-index: 60;
}

.form-field span {
  color: var(--app-text);
  font-size: 15px;
}

.form-field em {
  color: var(--app-danger);
  font-style: normal;
}

.form-field input,
.form-field textarea {
  width: 100%;
  border: 1px solid var(--app-border);
  border-radius: 8px;
  outline: 0;
  background: var(--app-surface);
  color: var(--app-text);
  font-size: 15px;
}

.form-field input,
.select-trigger {
  height: 48px;
  padding: 0 14px;
}

.form-field textarea {
  min-height: 152px;
  resize: vertical;
  padding: 14px;
  line-height: 1.6;
}

.form-field input:focus,
.form-field textarea:focus {
  border-color: var(--app-primary);
}

.custom-select {
  position: relative;
  width: 100%;
  min-width: 0;
  max-width: 100%;
  z-index: 2;
}

.select-trigger {
  display: grid;
  width: 100%;
  min-width: 0;
  max-width: 100%;
  grid-template-columns: minmax(0, 1fr) 16px;
  align-items: center;
  gap: 10px;
  border: 1px solid var(--app-border);
  border-radius: 8px;
  background: var(--app-surface);
  color: var(--app-text);
  font-size: 15px;
  text-align: left;
}

.select-trigger:focus-visible {
  border-color: var(--app-primary);
  outline: 0;
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--app-primary) 14%, transparent);
}

.custom-select.open .select-trigger {
  border-color: var(--app-primary);
  position: relative;
  z-index: 2;
}

.select-trigger span {
  min-width: 0;
  overflow: hidden;
  color: inherit;
  font-size: inherit;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.select-trigger i {
  width: 9px;
  height: 9px;
  border-right: 2px solid var(--app-text-muted);
  border-bottom: 2px solid var(--app-text-muted);
  transform: rotate(45deg) translateY(-2px);
}

.select-menu {
  position: absolute;
  top: calc(100% + 6px);
  right: 0;
  left: 0;
  z-index: 80;
  width: 100%;
  min-width: 0;
  max-width: 100%;
  box-sizing: border-box;
  overflow: hidden auto;
  max-height: 242px;
  border: 1px solid var(--app-border);
  border-radius: 8px;
  background: var(--app-surface);
  box-shadow: 0 12px 28px rgba(21, 42, 74, 0.14);
}

.select-menu button {
  display: block;
  width: 100%;
  min-height: 42px;
  border: 0;
  background: transparent;
  color: var(--app-text);
  padding: 0 14px;
  font-size: 15px;
  text-align: left;
}

.select-menu button.active {
  background: var(--app-primary-soft);
  color: var(--app-primary);
  font-weight: 650;
}

.select-menu button:active {
  background: var(--app-surface-strong);
}

.other-input {
  margin-top: 10px;
}

.form-field input::placeholder,
.form-field textarea::placeholder {
  color: var(--app-text-subtle);
}

.form-error {
  margin: 0;
  color: var(--app-danger);
  font-size: 14px;
}

.generate-button {
  height: 52px;
  border: 0;
  border-radius: 26px;
  background: var(--app-primary);
  color: #fff;
  font-size: 18px;
  font-weight: 650;
}

.generate-button:disabled {
  opacity: 0.65;
}

.result-panel {
  margin-top: 24px;
  border-radius: 8px;
  padding: 16px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
}

.result-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
}

.result-title h2 {
  margin: 0;
  font-size: 18px;
}

.result-actions {
  display: flex;
  flex-wrap: wrap;
  gap: clamp(6px, 2.5vw, 10px);
}

.result-actions button {
  border: 0;
  background: transparent;
  color: var(--app-primary);
}

.result-content {
  margin-top: 14px;
  color: var(--app-text);
  font-size: 15px;
  line-height: 1.7;
}

.remar-result-host {
  min-width: 0;
}

.stream-plain-fallback {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-word;
  color: var(--app-text);
  font: inherit;
  line-height: 1.75;
}

.remar-result-host :deep(.yunxi-remar-markdown) {
  color: var(--app-text);
  font-size: 15px;
  line-height: 1.75;
  word-break: break-word;
}

.remar-result-host :deep(.yunxi-remar-markdown p) {
  margin: 0 0 14px;
}

.remar-result-host :deep(.yunxi-remar-markdown p:last-child) {
  margin-bottom: 0;
}

.remar-result-host :deep(.yunxi-remar-markdown h1),
.remar-result-host :deep(.yunxi-remar-markdown h2),
.remar-result-host :deep(.yunxi-remar-markdown h3) {
  margin: 18px 0 10px;
  color: var(--app-text);
  line-height: 1.35;
}

.remar-result-host :deep(.yunxi-remar-markdown h1) {
  font-size: 20px;
}

.remar-result-host :deep(.yunxi-remar-markdown h2) {
  font-size: 18px;
}

.remar-result-host :deep(.yunxi-remar-markdown h3) {
  font-size: 16px;
}

.remar-result-host :deep(.yunxi-remar-markdown ul),
.remar-result-host :deep(.yunxi-remar-markdown ol) {
  margin: 8px 0 14px;
  padding-left: 1.4em;
}

.remar-result-host :deep(.yunxi-remar-markdown li) {
  margin: 4px 0;
}

.remar-result-host :deep(.yunxi-remar-markdown code) {
  border-radius: 5px;
  padding: 2px 5px;
  background: var(--app-primary-soft);
  font-size: 0.92em;
}

.remar-result-host :deep(.yunxi-remar-markdown pre) {
  overflow-x: auto;
  border-radius: 8px;
  padding: 12px;
  background: #f6f8fb;
}

.remar-result-host :deep(.yunxi-remar-markdown pre code) {
  padding: 0;
  background: transparent;
}

.remar-result-host :deep(.yunxi-remar-markdown blockquote) {
  margin: 12px 0;
  border-left: 3px solid var(--app-primary);
  padding-left: 12px;
  color: var(--app-text-muted);
}

.history-link {
  width: 100%;
  height: 42px;
  margin-top: 16px;
  border: 0;
  border-radius: 21px;
  background: var(--app-primary-soft);
  color: var(--app-primary);
}

.copy-tip {
  margin: 10px 0 0;
  color: var(--app-text-muted);
  font-size: 12px;
  text-align: center;
}

.copy-toast {
  position: fixed;
  left: 50%;
  top: 50%;
  z-index: 90;
  border-radius: 999px;
  padding: 10px 18px;
  background: rgba(20, 35, 58, 0.88);
  color: #fff;
  font-size: 14px;
  box-shadow: 0 10px 26px rgba(20, 35, 58, 0.18);
  transform: translate(-50%, -50%);
  pointer-events: none;
}

.empty-result {
  display: grid;
  min-height: 142px;
  place-items: center;
  padding: 22px 12px;
  color: var(--app-text-muted);
  text-align: center;
}

.empty-result.has-hint {
  min-height: 156px;
}

.loading-spinner {
  width: 32px;
  height: 32px;
  object-fit: contain;
  animation: result-spinner 0.9s linear infinite;
}

.empty-result p {
  margin: 10px 0 0;
}

.empty-result-hint {
  max-width: 26em;
  white-space: pre-line;
  font-size: clamp(15px, 4.2vw, 17px);
  line-height: 1.85;
}

@keyframes result-spinner {
  to {
    transform: rotate(360deg);
  }
}
</style>
