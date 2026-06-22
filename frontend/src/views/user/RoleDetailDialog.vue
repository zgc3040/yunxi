<script setup>
import '../../css/role-detail.css'
import { resolveAvatarUrl } from '../../utils/userAvatar'

defineProps({
  visible: Boolean,
  role: Object,
  isLoggedIn: Boolean,
  creatingBind: Boolean,
  roleProfile: Array,
})

const emit = defineEmits(['update:visible', 'bind'])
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
      <div v-if="roleProfile?.length" class="agent-profile-grid detail-profile-grid">
        <article v-for="item in roleProfile" :key="item.label">
          <span>{{ item.label }}</span>
          <strong>{{ item.value }}</strong>
        </article>
      </div>
    </div>

    <template #footer>
      <div class="role-detail-footer">
        <button class="bind-secondary-action" type="button" @click="emit('update:visible', false)">关闭</button>
        <button
          class="bind-primary-action"
          type="button"
          :disabled="creatingBind"
          @click="emit('bind', role)"
        >
          {{ isLoggedIn ? '绑定微信' : '登录后绑定' }}
        </button>
      </div>
    </template>
  </el-dialog>
</template>
