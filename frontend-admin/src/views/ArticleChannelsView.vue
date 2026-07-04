<template>
  <el-card shadow="never">
    <template #header>
      <div class="table-header">
        <span>文章频道</span>
        <el-button type="primary" @click="openCreate">新增频道</el-button>
      </div>
    </template>

    <el-table :data="records" v-loading="loading" border>
      <el-table-column label="ID" width="80">
        <template #default="{ $index }">{{ $index + 1 }}</template>
      </el-table-column>
      <el-table-column prop="name" label="频道名称" min-width="180" />
      <el-table-column label="热门标记" width="110">
        <template #default="{ row }">
          <el-tag :type="row.hot === 1 ? 'danger' : 'info'">{{ row.hot === 1 ? '显示' : '隐藏' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="sortOrder" label="排序" width="90" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.enabled === 1 ? 'success' : 'info'">{{ row.enabled === 1 ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" width="170">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="230" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" :type="row.enabled === 1 ? 'warning' : 'success'" @click="toggleEnabled(row)">
            {{ row.enabled === 1 ? '停用' : '启用' }}
          </el-button>
          <el-popconfirm title="确认删除该频道？用户端会同步不再展示。" @confirm="removeChannel(row)">
            <template #reference>
              <el-button size="small" type="danger">删除</el-button>
            </template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑频道' : '新增频道'" width="460px">
      <el-form :model="form" label-width="92px">
        <el-form-item label="频道名称">
          <el-input v-model="form.name" maxlength="50" placeholder="例如：科技" />
        </el-form-item>
        <el-form-item label="热门标记">
          <el-switch v-model="form.hot" :active-value="1" :inactive-value="0" active-text="显示" inactive-text="隐藏" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveChannel">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import {
  createArticleChannel,
  deleteArticleChannel,
  getArticleChannels,
  updateArticleChannel,
  updateArticleChannelEnabled,
  type AdminArticleChannel
} from '@/api/admin';
import { formatDateTime } from '@/utils/date';

const records = ref<AdminArticleChannel[]>([]);
const loading = ref(false);
const saving = ref(false);
const dialogVisible = ref(false);
const editingId = ref<number | null>(null);

const form = reactive({
  name: '',
  hot: 1,
  sortOrder: 0,
  enabled: 1
});

onMounted(loadData);

async function loadData() {
  loading.value = true;
  try {
    const result = await getArticleChannels();
    records.value = result.data;
  } finally {
    loading.value = false;
  }
}

function openCreate() {
  editingId.value = null;
  Object.assign(form, {
    name: '',
    hot: 1,
    sortOrder: records.value.length ? (records.value.length + 1) * 10 : 10,
    enabled: 1
  });
  dialogVisible.value = true;
}

function openEdit(row: AdminArticleChannel) {
  editingId.value = row.id;
  Object.assign(form, {
    name: row.name,
    hot: row.hot,
    sortOrder: row.sortOrder,
    enabled: row.enabled
  });
  dialogVisible.value = true;
}

async function saveChannel() {
  saving.value = true;
  try {
    if (editingId.value) {
      await updateArticleChannel(editingId.value, form);
    } else {
      await createArticleChannel(form);
    }
    ElMessage.success('频道已保存');
    dialogVisible.value = false;
    loadData();
  } finally {
    saving.value = false;
  }
}

async function toggleEnabled(row: AdminArticleChannel) {
  await updateArticleChannelEnabled(row.id, row.enabled === 1 ? 0 : 1);
  ElMessage.success(row.enabled === 1 ? '频道已停用' : '频道已启用');
  loadData();
}

async function removeChannel(row: AdminArticleChannel) {
  await deleteArticleChannel(row.id);
  ElMessage.success('频道已删除');
  loadData();
}
</script>

<style scoped>
.table-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
</style>
