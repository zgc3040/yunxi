<template>
  <MobileLayout :show-tabbar="false">
    <main class="feedback-page">
      <header class="feedback-header">
        <button class="back-button" type="button" aria-label="返回" @click="router.back()">
          <span></span>
        </button>
        <div>
          <h1>意见反馈</h1>
          <p>告诉我们遇到的问题或建议</p>
        </div>
      </header>

      <section class="feedback-card">
        <div class="section-title">
          <h2>反馈类型</h2>
        </div>
        <div class="type-row">
          <button
            v-for="item in types"
            :key="item.value"
            :class="{ selected: form.feedbackType === item.value }"
            type="button"
            @click="form.feedbackType = item.value"
          >
            {{ item.label }}
          </button>
        </div>
      </section>

      <section class="feedback-card">
        <div class="section-title">
          <h2>反馈内容</h2>
          <small>必填</small>
        </div>
        <label class="textarea-wrap">
          <textarea v-model.trim="form.content" maxlength="500" placeholder="请详细描述您的问题或建议..." />
          <span>{{ form.content.length }}/500</span>
        </label>
      </section>

      <section class="feedback-card">
        <div class="section-title">
          <h2>联系方式</h2>
          <small>选填</small>
        </div>
        <input v-model.trim="form.contact" maxlength="100" placeholder="请输入手机号、微信号或邮箱" />
        <p>支持手机、微信、邮箱</p>
      </section>

      <p v-if="message" class="feedback-message" :class="{ success: messageType === 'success' }">{{ message }}</p>

      <button class="submit-button" type="button" :disabled="submitting || !canSubmit" @click="submit">
        {{ submitting ? '提交中...' : '提交反馈' }}
      </button>
    </main>
  </MobileLayout>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import MobileLayout from '@/layouts/MobileLayout.vue';
import { submitFeedback } from '@/api/system';

const router = useRouter();
const submitting = ref(false);
const message = ref('');
const messageType = ref<'error' | 'success'>('error');
const form = reactive({
  feedbackType: 'FAULT',
  content: '',
  contact: ''
});

const types = [
  { label: '故障', value: 'FAULT' },
  { label: '建议', value: 'SUGGESTION' },
  { label: '投诉', value: 'COMPLAINT' },
  { label: '咨询', value: 'CONSULT' }
];

const canSubmit = computed(() => form.content.length > 0);
let backTimer: number | undefined;

onBeforeUnmount(() => {
  // 安全修复：清理未完成的返回定时器，避免组件卸载后仍触发路由跳转
  if (backTimer) {
    window.clearTimeout(backTimer);
  }
});

async function submit() {
  if (!canSubmit.value) {
    return;
  }
  submitting.value = true;
  message.value = '';
  try {
    await submitFeedback(form);
    messageType.value = 'success';
    message.value = '反馈已提交，感谢您的建议';
    form.content = '';
    form.contact = '';
    backTimer = window.setTimeout(() => {
      router.back();
    }, 700);
  } catch (error: any) {
    messageType.value = 'error';
    message.value = error?.message || '提交失败，请稍后再试';
  } finally {
    submitting.value = false;
  }
}
</script>

<style scoped>
.feedback-page {
  min-height: 100vh;
  overflow-x: hidden;
  margin: calc(-1 * clamp(14px, 4vw, 18px)) calc(-1 * clamp(12px, 4vw, 16px)) -82px;
  padding: clamp(16px, 5vw, 22px) clamp(12px, 4vw, 16px) 40px;
  background: var(--app-bg);
  color: var(--app-text);
}

.feedback-header {
  display: grid;
  grid-template-columns: clamp(38px, 11vw, 42px) minmax(0, 1fr);
  align-items: center;
  gap: clamp(10px, 3.5vw, 14px);
  margin-bottom: clamp(16px, 5vw, 22px);
}

.back-button {
  display: grid;
  width: clamp(38px, 11vw, 42px);
  height: clamp(38px, 11vw, 42px);
  place-items: center;
  border: 0;
  border-radius: 50%;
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

.feedback-header h1 {
  margin: 0;
  font-size: clamp(22px, 6.2vw, 25px);
  font-weight: 650;
}

.feedback-header p {
  margin: 5px 0 0;
  color: var(--app-text-muted);
  font-size: 14px;
  line-height: 1.4;
}

.feedback-card {
  display: grid;
  gap: clamp(13px, 4vw, 16px);
  margin-top: clamp(12px, 4vw, 16px);
  border-radius: 8px;
  padding: clamp(16px, 5vw, 20px);
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
}

.section-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.section-title h2 {
  margin: 0;
  font-size: clamp(17px, 4.8vw, 19px);
  font-weight: 600;
}

.section-title small {
  color: var(--app-text-muted);
  font-size: 13px;
}

.type-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: clamp(8px, 2.7vw, 10px);
}

.type-row button {
  height: clamp(38px, 11vw, 44px);
  border: 1px solid transparent;
  border-radius: 22px;
  outline: 0;
  background: var(--app-surface-strong);
  color: var(--app-text-muted);
  font-size: clamp(14px, 4vw, 16px);
  -webkit-tap-highlight-color: transparent;
}

.type-row button.selected {
  border-color: color-mix(in srgb, var(--app-primary) 42%, transparent);
  background: var(--app-primary-soft);
  color: var(--app-primary);
  font-weight: 650;
}

.type-row button:focus-visible {
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--app-primary) 18%, transparent);
}

.textarea-wrap {
  position: relative;
  display: block;
}

textarea,
input {
  width: 100%;
  border: 1px solid var(--app-border);
  border-radius: 8px;
  background: var(--app-surface-soft);
  color: var(--app-text);
  outline: 0;
}

textarea {
  min-height: clamp(150px, 42vw, 176px);
  resize: none;
  padding: 15px 15px 34px;
  line-height: 1.7;
}

input {
  height: clamp(48px, 13vw, 54px);
  padding: 0 15px;
}

textarea:focus,
input:focus {
  border-color: var(--app-primary);
  background: var(--app-surface);
}

textarea::placeholder,
input::placeholder {
  color: var(--app-text-subtle);
}

.textarea-wrap span {
  position: absolute;
  right: 16px;
  bottom: 12px;
  color: var(--app-text-muted);
  font-size: 12px;
}

.feedback-card p {
  margin: -4px 0 0;
  color: var(--app-text-muted);
  font-size: 14px;
}

.feedback-message {
  margin: 14px 2px 0;
  color: var(--app-danger);
  font-size: 14px;
  text-align: center;
}

.feedback-message.success {
  color: var(--app-success);
}

.submit-button {
  width: 100%;
  height: clamp(50px, 14vw, 56px);
  margin-top: clamp(22px, 7vw, 30px);
  border: 0;
  border-radius: 28px;
  background: var(--app-primary);
  color: #fff;
  font-size: clamp(17px, 5vw, 19px);
  font-weight: 650;
}

.submit-button:disabled {
  background: var(--app-surface-strong);
  color: var(--app-text-subtle);
}

@media (max-width: 360px) {
  .type-row {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
