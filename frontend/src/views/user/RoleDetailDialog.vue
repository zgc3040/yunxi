<script setup>
import '../../css/role-detail.css'
import { reactive, ref, watch, nextTick } from 'vue'
import { resolveAvatarUrl } from '../../utils/userAvatar'

const props = defineProps({
  visible: Boolean,
  role: Object,
  isLoggedIn: Boolean,
  creatingBind: Boolean,
  roleProfile: Array,
  bindStatus: String,
  editMode: Boolean,
  saving: Boolean,
})

const emit = defineEmits(['update:visible', 'bind', 'save', 'cancel'])

const textareaRefs = ref([])

const editForm = reactive({
  description: '',
  name: '',
  personality: '',
  background: '',
  speakingStyle: '',
  relationship: '',
})

function syncFormFromRole() {
  if (props.role) {
    editForm.description = props.role.description || ''
    editForm.name = props.role.name || ''
    editForm.personality = props.role.personality || ''
    editForm.background = props.role.background || ''
    editForm.speakingStyle = props.role.speakingStyle || ''
    editForm.relationship = props.role.relationship || ''
  }
}

function autoResize(e) {
  const el = e.target || e
  el.style.height = 'auto'
  el.style.height = el.scrollHeight + 'px'
}

function onEditModeEnter() {
  syncFormFromRole()
  nextTick(() => {
    Object.values(textareaRefs.value).forEach((el) => { if (el) autoResize(el) })
  })
}

watch(() => props.editMode, (val) => { if (val) onEditModeEnter() }, { immediate: true })
watch(() => props.visible, (val) => { if (val && props.editMode) onEditModeEnter() })

function handleSave() {
  emit('save', { ...editForm })
}

const editFields = [
  { key: 'description', label: '卡片简介', placeholder: '输入角色简介...' },
  { key: 'name', label: '默认名字或昵称', placeholder: '输入角色名字...' },
  { key: 'personality', label: '人设', placeholder: '输入角色性格...' },
  { key: 'background', label: '背景', placeholder: '输入角色背景...' },
  { key: 'speakingStyle', label: '说话风格', placeholder: '输入说话风格...' },
  { key: 'relationship', label: '记忆', placeholder: '输入长期记忆...' },
]
</script>

<template>
  <el-dialog
    :model-value="visible"
    class="role-detail-dialog"
    width="min(480px, 94vw)"
    :show-close="false"
    align-center
    @update:model-value="emit('update:visible', $event)"
  >
    <template #header>
      <div class="role-detail-header">
        <img
          class="role-hero-avatar"
          :src="resolveAvatarUrl(role?.avatarUrl)"
          :alt="role?.name"
        />
        <div class="role-hero-info">
          <h2>{{ role?.name || '角色详情' }}</h2>
          <p class="role-hero-desc">{{ role?.description || '这个角色还没有填写简介。' }}</p>
          <div v-if="role?.tags?.length" class="tag-row role-hero-tags">
            <span v-for="tag in role.tags" :key="tag">{{ tag }}</span>
          </div>
        </div>
        <button class="dialog-close-icon" type="button" @click="emit('update:visible', false)">×</button>
      </div>
    </template>

    <div v-if="role" class="detail-dialog">
      <!-- View mode -->
      <div v-if="!editMode && roleProfile?.length" class="agent-profile-grid detail-profile-grid">
        <article v-for="item in roleProfile" :key="item.label">
          <span>{{ item.label }}</span>
          <strong>{{ item.value }}</strong>
        </article>
      </div>

      <!-- Edit mode -->
      <div v-if="editMode" class="detail-edit-grid">
        <div v-for="field in editFields" :key="field.key" class="detail-edit-field">
          <label>{{ field.label }}</label>
          <textarea
            :ref="el => { if (el) textareaRefs.value[field.key] = el }"
            v-model="editForm[field.key]"
            :placeholder="field.placeholder"
            rows="2"
            @input="autoResize"
          />
        </div>
      </div>
    </div>

    <template #footer>
      <div class="role-detail-footer">
        <!-- View mode footer -->
        <template v-if="!editMode">
          <button class="bind-secondary-action" type="button" @click="emit('update:visible', false)">关闭</button>
          <button
            v-if="bindStatus === 'ACTIVE'"
            class="bind-primary-action bind-activated"
            type="button"
            disabled
          >
            已激活
          </button>
          <button
            v-else
            class="bind-primary-action"
            type="button"
            :disabled="creatingBind"
            @click="emit('bind', role)"
          >
            {{ isLoggedIn ? (bindStatus === 'INACTIVE' ? '待激活' : '绑定微信') : '登录后绑定' }}
          </button>
        </template>

        <!-- Edit mode footer -->
        <template v-else>
          <button class="bind-secondary-action" type="button" @click="emit('update:visible', false)">关闭</button>
          <button
            class="bind-primary-action"
            type="button"
            :disabled="saving"
            @click="handleSave"
          >
            {{ saving ? '保存中...' : '保存' }}
          </button>
        </template>
      </div>
    </template>
  </el-dialog>
</template>
