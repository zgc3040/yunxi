<script setup>
import '../../css/custom-role.css'
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { uploadRoleAvatar } from '../../api/roles'
import { resolveApiError } from '../../api/http'
import { resolveAvatarUrl } from '../../utils/userAvatar'

const props = defineProps({
  visible: Boolean,
  editingRoleId: String,
  form: {
    type: Object,
    default: () => ({ name: '', avatarUrl: '', description: '', tags: '', personality: '', background: '', speakingStyle: '', relationship: '', boundaries: '', activeMessageEnabled: false }),
  },
  saving: Boolean,
})

const emit = defineEmits(['update:visible', 'save'])

const formRef = ref(null)
const avatarUploading = ref(false)

const rules = {
  name: [{ required: true, message: '请输入角色名称', trigger: 'blur' }],
  personality: [{ required: true, message: '请输入角色性格', trigger: 'blur' }],
}

async function handleSave() {
  await formRef.value?.validate()
  emit('save')
}

async function handleAvatarUpload(options) {
  avatarUploading.value = true
  try {
    const response = await uploadRoleAvatar(options.file)
    props.form.avatarUrl = response.data.url
    ElMessage.success('头像上传成功')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '头像上传失败'))
  } finally {
    avatarUploading.value = false
  }
}
</script>

<template>
  <el-dialog
    :model-value="visible"
    class="custom-role-dialog"
    width="min(520px, 94vw)"
    :show-close="false"
    align-center
    @update:model-value="emit('update:visible', $event)"
  >
    <template #header>
      <div class="custom-role-header">
        <div>
          <h2>{{ editingRoleId ? '编辑角色' : '创建角色' }}</h2>
          <span>填写越具体，微信里的陪伴感会越稳定。</span>
        </div>
        <button class="dialog-close-icon" type="button" @click="emit('update:visible', false)">×</button>
      </div>
    </template>
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-position="top"
      class="custom-role-form"
    >
      <section class="custom-form-section">
        <div class="custom-form-section-title">
          <strong>基础信息</strong>
          <span>这些内容会展示在角色卡片上。</span>
        </div>
        <div class="custom-form-grid">
          <el-form-item label="默认名字" prop="name">
            <el-input v-model="form.name" maxlength="100" placeholder="例如：林晚晴" />
          </el-form-item>
          <el-form-item label="头像">
            <div class="custom-avatar-upload">
              <div v-if="form.avatarUrl" class="custom-avatar-preview">
                <img :src="resolveAvatarUrl(form.avatarUrl)" alt="头像" />
              </div>
              <el-upload
                :show-file-list="false"
                :http-request="handleAvatarUpload"
                accept="image/png,image/jpeg,image/webp,image/gif"
              >
                <el-button :loading="avatarUploading" size="small" plain>
                  {{ form.avatarUrl ? '更换头像' : '上传头像' }}
                </el-button>
              </el-upload>
            </div>
          </el-form-item>
        </div>
        <el-form-item label="卡片简介">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="2"
            maxlength="1000"
            placeholder="一句话讲清楚 TA 是谁、给用户什么感觉"
          />
        </el-form-item>
        <el-form-item label="标签">
          <el-input
            v-model="form.tags"
            type="textarea"
            :rows="1"
            maxlength="500"
            placeholder="用逗号分隔，比如：温柔、治愈、解压"
          />
        </el-form-item>
      </section>

      <section class="custom-form-section">
        <div class="custom-form-section-title">
          <strong>角色设定</strong>
          <span>决定 TA 在微信里如何理解你、回应你。</span>
        </div>
        <el-form-item label="人设" prop="personality">
          <el-input
            v-model="form.personality"
            type="textarea"
            :rows="3"
            maxlength="800"
            placeholder="描述 TA 的性格、说话方式、和你之间的关系"
          />
        </el-form-item>
        <el-form-item label="背景">
          <el-input
            v-model="form.background"
            type="textarea"
            :rows="3"
            maxlength="1200"
            placeholder="TA 的过往、所处的世界、和你相遇的设定"
          />
        </el-form-item>
        <el-form-item label="说话风格">
          <el-input
            v-model="form.speakingStyle"
            type="textarea"
            :rows="3"
            maxlength="800"
            placeholder="口头禅、语气、用词偏好，比如喜欢用叠词、句尾带表情"
          />
        </el-form-item>
        <el-form-item label="记忆">
          <el-input
            v-model="form.relationship"
            type="textarea"
            :rows="3"
            maxlength="500"
            placeholder="希望 TA 记住的称呼、口味、习惯、重要事件"
          />
        </el-form-item>
      </section>

      <section class="custom-form-section active-message-section">
        <div class="active-message-copy">
          <strong>主动消息</strong>
          <span>{{ form.activeMessageEnabled ? '已开启' : '已关闭' }}</span>
        </div>
        <el-switch v-model="form.activeMessageEnabled" />
      </section>
    </el-form>
    <template #footer>
      <div class="custom-dialog-footer">
        <el-button @click="emit('update:visible', false)">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">
          {{ editingRoleId ? '保存修改' : '创建角色' }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>
