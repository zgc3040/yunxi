<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createAnnouncement,
  deleteAnnouncement,
  fetchAnnouncements,
  updateAnnouncement,
  updateAnnouncementEnabled,
} from '../../api/adminPlatform'
import { resolveApiError } from '../../api/http'

const announcements = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const editingId = ref(null)
const form = reactive({ title: '', content: '', enabled: false })

function formatTime(dateStr) {
  if (!dateStr) return '-'
  const d = new Date(dateStr)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

async function loadAnnouncements() {
  loading.value = true
  try {
    const response = await fetchAnnouncements()
    announcements.value = [...response.data].sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt))
  } catch (error) {
    ElMessage.error(resolveApiError(error, '公告加载失败'))
  } finally {
    loading.value = false
  }
}

function openCreateDialog() {
  editingId.value = null
  Object.assign(form, { title: '', content: '', enabled: false })
  dialogVisible.value = true
}

function openEditDialog(row) {
  editingId.value = row.id
  Object.assign(form, row)
  dialogVisible.value = true
}

async function saveAnnouncement() {
  try {
    if (editingId.value) await updateAnnouncement(editingId.value, { ...form })
    else await createAnnouncement({ ...form })
    ElMessage.success('公告已保存')
    dialogVisible.value = false
    await loadAnnouncements()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  }
}

async function toggleAnnouncement(row) {
  const enabled = !row.enabled
  try {
    await updateAnnouncementEnabled(row.id, enabled)
    ElMessage.success(enabled ? '公告已发布' : '公告已下线')
    await loadAnnouncements()
  } catch (error) {
    ElMessage.error(resolveApiError(error, enabled ? '发布失败' : '下线失败'))
  }
}

async function removeAnnouncement(row) {
  try {
    await ElMessageBox.confirm(`确认删除公告「${row.title}」吗？`, '删除公告')
    await deleteAnnouncement(row.id)
    ElMessage.success('公告已删除')
    await loadAnnouncements()
  } catch (error) {
    if (error !== 'cancel') ElMessage.error(resolveApiError(error, '删除失败'))
  }
}

onMounted(loadAnnouncements)
</script>

<template>
  <section class="table-section">
    <div class="table-header">
      <div>
        <p class="eyebrow">Announcements</p>
        <h2>用户端公告</h2>
      </div>
      <div class="admin-actions">
        <el-button :loading="loading" @click="loadAnnouncements">刷新</el-button>
        <el-button type="primary" @click="openCreateDialog">新增公告</el-button>
      </div>
    </div>
    <div v-loading="loading" class="announcement-card-grid">
      <div v-if="!announcements.length && !loading" class="announcement-empty">暂无公告</div>
      <div v-for="row in announcements" :key="row.id" class="announcement-card" :class="{ published: row.enabled }">
        <div class="announcement-card-header">
          <strong>{{ row.title }}</strong>
          <el-tag :type="row.enabled ? 'success' : 'info'" size="small">
            {{ row.enabled ? '已发布' : '已下线' }}
          </el-tag>
        </div>
        <p class="announcement-card-content">{{ row.content }}</p>
        <p class="announcement-card-time">创建时间：{{ formatTime(row.createdAt) }}</p>
        <div class="announcement-card-actions">
          <el-button size="small" type="primary" plain @click="openEditDialog(row)">编辑</el-button>
          <el-button
            size="small"
            :type="row.enabled ? 'warning' : 'success'"
            plain
            @click="toggleAnnouncement(row)"
          >
            {{ row.enabled ? '下线' : '发布' }}
          </el-button>
          <el-button size="small" type="danger" plain @click="removeAnnouncement(row)">删除</el-button>
        </div>
      </div>
    </div>
    <el-dialog v-model="dialogVisible" width="620px" :title="editingId ? '编辑公告' : '新增公告'">
      <el-form label-width="90px">
        <el-form-item label="标题"><el-input v-model="form.title" maxlength="120" /></el-form-item>
        <el-form-item label="内容"><el-input v-model="form.content" type="textarea" :rows="5" maxlength="2000" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveAnnouncement">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>
