<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createHomeCard,
  deleteHomeCard,
  fetchHomeCards,
  updateHomeCard,
  updateHomeCardEnabled,
} from '../../api/adminHomeCards'
import { resolveApiError } from '../../api/http'

const loading = ref(false)
const cards = ref([])

const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref(null)
const form = reactive({ sortOrder: 0, cardType: 'feature', title: '', description: '', enabled: true })
const formRules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  description: [{ required: true, message: '请输入描述', trigger: 'blur' }],
}

async function loadCards() {
  loading.value = true
  try {
    const response = await fetchHomeCards()
    cards.value = response.data
  } catch (error) {
    ElMessage.error(resolveApiError(error, '加载失败'))
  } finally {
    loading.value = false
  }
}

function openCreateDialog() {
  editingId.value = null
  form.sortOrder = cards.value.length
  form.cardType = 'feature'
  form.title = ''
  form.description = ''
  form.enabled = true
  dialogVisible.value = true
}

function openEditDialog(card) {
  editingId.value = card.id
  form.sortOrder = card.sortOrder
  form.cardType = card.cardType || 'feature'
  form.title = card.title
  form.description = card.description
  form.enabled = card.enabled
  dialogVisible.value = true
}

async function submit() {
  try { await formRef.value?.validate() } catch { return }
  try {
    if (editingId.value) {
      await updateHomeCard(editingId.value, { ...form })
      ElMessage.success('已保存')
    } else {
      await createHomeCard({ ...form })
      ElMessage.success('已创建')
    }
    dialogVisible.value = false
    await loadCards()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  }
}

async function toggleEnabled(card) {
  try {
    await updateHomeCardEnabled(card.id, !card.enabled)
    await loadCards()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '操作失败'))
  }
}

async function removeCard(card) {
  try {
    await ElMessageBox.confirm(`确认删除卡片「${card.title}」吗？`, '删除卡片', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
      appendTo: 'body',
    })
    await deleteHomeCard(card.id)
    ElMessage.success('已删除')
    await loadCards()
  } catch (error) {
    if (error !== 'cancel') ElMessage.error(resolveApiError(error, '删除失败'))
  }
}

onMounted(loadCards)
</script>

<template>
  <section class="table-section" v-loading="loading">
    <div class="table-header">
      <div>
        <p class="eyebrow">Home Cards</p>
        <h2>首页卡片管理</h2>
        <p style="color: #888; margin-top: 4px; font-size: 13px">
          管理首页下方展示的所有卡片（特色卡片和定价卡片），按排序顺序展示，仅启用的卡片会显示在前端。
        </p>
      </div>
      <el-button type="primary" @click="openCreateDialog">新增卡片</el-button>
    </div>

    <div v-if="cards.length === 0 && !loading" class="pack-empty">
      <p>暂无卡片，点击右上角「新增卡片」创建</p>
    </div>

    <div v-else class="ccp-cards" style="margin-top: 16px">
      <div v-for="(card, idx) in cards" :key="card.id" class="ccp-card">
        <div class="ccp-card-header">
          <div>
            <h3>
              <span style="color: #a35f45; margin-right: 8px">{{ String(idx + 1).padStart(2, '0') }}</span>
              {{ card.title }}
            </h3>
            <p>{{ card.description }}</p>
          </div>
          <div style="display: flex; gap: 6px">
            <el-tag size="small" :type="card.cardType === 'pricing' ? 'warning' : ''">
              {{ card.cardType === 'pricing' ? '定价' : '特色' }}
            </el-tag>
            <el-tag :type="card.enabled ? 'success' : 'info'" size="small">
              {{ card.enabled ? '已启用' : '已禁用' }}
            </el-tag>
          </div>
        </div>
        <div class="ccp-card-footer">
          <el-button size="small" @click="openEditDialog(card)">编辑</el-button>
          <el-button size="small" :type="card.enabled ? 'warning' : 'success'" @click="toggleEnabled(card)">
            {{ card.enabled ? '禁用' : '启用' }}
          </el-button>
          <el-button size="small" type="danger" @click="removeCard(card)">删除</el-button>
        </div>
      </div>
    </div>

    <!-- Dialog -->
    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑卡片' : '新增卡片'" width="480px" :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="80px">
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" :max="9999" controls-position="right" />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.cardType" style="width: 100%">
            <el-option label="特色卡片" value="feature" />
            <el-option label="定价卡片" value="pricing" />
          </el-select>
        </el-form-item>
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="如 唯一、微信直连" maxlength="120" />
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :autosize="{ minRows: 3, maxRows: 6 }"
            placeholder="卡片描述文字"
            maxlength="500"
          />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="form.enabled" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<style scoped src="./ContentConfigPage.css"></style>