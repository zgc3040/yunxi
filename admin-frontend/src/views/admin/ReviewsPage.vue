<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { fetchPendingRoleReviews, reviewAdminRole } from '../../api/adminRoles'
import { resolveApiError } from '../../api/http'
import { resolveAvatarUrl } from '../../utils/avatar'

const roles = ref([])
const total = ref(0)
const loading = ref(false)
const dialogVisible = ref(false)
const reviewingRole = ref(null)
const page = reactive({ page: 1, pageSize: 20 })
const reviewForm = reactive({ reviewStatus: 'REJECTED', reviewRemark: '' })

let loadGeneration = 0

async function loadReviews() {
  const generation = ++loadGeneration
  loading.value = true
  try {
    const response = await fetchPendingRoleReviews(page)
    if (generation !== loadGeneration) return
    roles.value = response.data.items
    total.value = response.data.total
  } catch (error) {
    if (generation !== loadGeneration) return
    ElMessage.error(resolveApiError(error, '列表加载失败'))
  } finally {
    if (generation === loadGeneration) loading.value = false
  }
}

function openReviewDialog(row, status) {
  reviewingRole.value = row
  reviewForm.reviewStatus = status
  reviewForm.reviewRemark = ''
  dialogVisible.value = true
}

async function banRole(row) {
  try {
    await ElMessageBox.confirm(`确认封禁「${row.name}」吗？封禁后该角色将被禁用。`, '封禁角色', {
      confirmButtonText: '确认封禁',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await reviewAdminRole(row.id, { reviewStatus: 'REJECTED', reviewRemark: '管理员封禁' })
    ElMessage.success('角色已封禁')
    await loadReviews()
  } catch (error) {
    if (error !== 'cancel' && error?.message !== 'cancel') {
      ElMessage.error(resolveApiError(error, '封禁失败'))
    }
  }
}

async function submitReview() {
  if (!reviewingRole.value) return
  try {
    await reviewAdminRole(reviewingRole.value.id, { ...reviewForm })
    ElMessage.success(reviewForm.reviewStatus === 'APPROVED' ? '角色已恢复' : '角色已封禁')
    dialogVisible.value = false
    await loadReviews()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '操作失败'))
  }
}

function handlePageChange(nextPage) {
  page.page = nextPage
  loadReviews()
}

function statusTag(row) {
  if (!row.enabled) return { text: '已封禁', type: 'danger' }
  if (row.reviewStatus === 'REJECTED') return { text: '已封禁', type: 'danger' }
  if (row.reviewStatus === 'APPROVED') return { text: '正常', type: 'success' }
  return { text: row.reviewStatus, type: 'info' }
}

onMounted(loadReviews)
</script>

<template>
  <section class="table-section">
    <div class="table-header">
      <div>
        <p class="eyebrow">User Roles</p>
        <h2>用户角色管理</h2>
      </div>
      <el-button :loading="loading" @click="loadReviews">刷新</el-button>
    </div>

    <el-table v-loading="loading" :data="roles" row-key="id" empty-text="暂无用户角色">
      <el-table-column label="角色" min-width="220">
        <template #default="{ row }">
          <div class="role-cell">
            <img :src="resolveAvatarUrl(row.avatarUrl)" :alt="row.name" />
            <div>
              <strong>{{ row.name }}</strong>
              <span>{{ row.description }}</span>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="标签" min-width="150">
        <template #default="{ row }">
          <div class="tag-row">
            <el-tag v-for="tag in row.tags" :key="tag" size="small">{{ tag }}</el-tag>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="modelName" label="模型" width="130" />
      <el-table-column label="创建者" width="100">
        <template #default="{ row }">
          <span>用户 #{{ row.creatorUserId }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusTag(row).type" size="small">{{ statusTag(row).text }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button v-if="!row.enabled || row.reviewStatus === 'REJECTED'" link type="success" @click="openReviewDialog(row, 'APPROVED')">恢复</el-button>
          <el-button v-else link type="danger" @click="banRole(row)">封禁</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      class="admin-pagination"
      layout="prev, pager, next, total"
      :page-size="page.pageSize"
      :current-page="page.page"
      :total="total"
      @current-change="handlePageChange"
    />

    <el-dialog
      v-model="dialogVisible"
      width="420px"
      :title="reviewForm.reviewStatus === 'APPROVED' ? '恢复角色' : '封禁角色'"
    >
      <div v-if="reviewingRole" class="review-summary">
        <strong>{{ reviewingRole.name }}</strong>
        <p>{{ reviewingRole.description }}</p>
      </div>
      <el-form label-width="60px">
        <el-form-item label="备注">
          <el-input v-model="reviewForm.reviewRemark" type="textarea" maxlength="500" :rows="3" placeholder="可选，填写封禁/恢复原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button :type="reviewForm.reviewStatus === 'APPROVED' ? 'success' : 'danger'" @click="submitReview">
          {{ reviewForm.reviewStatus === 'APPROVED' ? '确认恢复' : '确认封禁' }}
        </el-button>
      </template>
    </el-dialog>
  </section>
</template>
