<template>
  <el-card shadow="never">
    <template #header>
      <div class="table-header">
        <span>公告管理</span>
        <div class="toolbar">
          <el-select v-model="enabledFilter" clearable placeholder="状态" style="width: 130px" @change="reload">
            <el-option label="已发布" :value="1" />
            <el-option label="草稿" :value="0" />
          </el-select>
          <el-input v-model="keyword" clearable placeholder="搜索标题/内容" style="width: 240px" @keyup.enter="loadData" />
          <el-button :disabled="!selectedIds.length" type="danger" plain @click="batchRemove">批量删除</el-button>
          <el-button type="primary" @click="openCreate">新增公告</el-button>
        </div>
      </div>
    </template>

    <el-table :data="records" v-loading="loading" border @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="48" />
      <el-table-column label="ID" width="80">
        <template #default="{ $index }">{{ (page - 1) * pageSize + $index + 1 }}</template>
      </el-table-column>
      <el-table-column prop="title" label="标题" min-width="180" />
      <el-table-column prop="content" label="内容" min-width="260" show-overflow-tooltip />
      <el-table-column prop="sortOrder" label="排序" width="80" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.enabled === 1 ? 'success' : 'info'">{{ row.enabled === 1 ? '已发布' : '草稿' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" width="170">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="250" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" :type="row.enabled === 1 ? 'warning' : 'success'" @click="toggleEnabled(row)">
            {{ row.enabled === 1 ? '下线' : '发布' }}
          </el-button>
          <el-popconfirm title="确认删除该公告？用户端将不再展示。" @confirm="remove(row)">
            <template #reference>
              <el-button size="small" type="danger">删除</el-button>
            </template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      class="pager"
      layout="total, prev, pager, next"
      :current-page="page"
      :page-size="pageSize"
      :total="total"
      @current-change="handlePageChange"
    />

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑公告' : '新增公告'" width="680px">
      <el-form :model="form" label-width="86px">
        <el-form-item label="标题">
          <el-input v-model="form.title" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="form.content" type="textarea" :rows="8" maxlength="2000" show-word-limit />
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="排序">
              <el-input-number v-model="form.sortOrder" :min="0" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" active-text="发布" inactive-text="草稿" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  batchDeleteAnnouncements,
  createAnnouncement,
  deleteAnnouncement,
  getAnnouncements,
  updateAnnouncement,
  updateAnnouncementEnabled,
  type AdminAnnouncement
} from '@/api/admin';
import { formatDateTime } from '@/utils/date';

const records = ref<AdminAnnouncement[]>([]);
const selectedIds = ref<number[]>([]);
const loading = ref(false);
const saving = ref(false);
const keyword = ref('');
const enabledFilter = ref<number | ''>('');
const page = ref(1);
const pageSize = 10;
const total = ref(0);
const dialogVisible = ref(false);
const editingId = ref<number | null>(null);
let searchTimer: number | undefined;

const form = reactive({
  title: '',
  content: '',
  enabled: 0,
  sortOrder: 0
});

onMounted(loadData);

watch(keyword, () => {
  window.clearTimeout(searchTimer);
  searchTimer = window.setTimeout(reload, 300);
});

function reload() {
  page.value = 1;
  loadData();
}

async function loadData() {
  loading.value = true;
  try {
    const result = await getAnnouncements({
      page: page.value,
      pageSize,
      keyword: keyword.value,
      enabled: enabledFilter.value
    });
    records.value = result.data.records;
    total.value = result.data.total;
    selectedIds.value = [];
  } finally {
    loading.value = false;
  }
}

function openCreate() {
  editingId.value = null;
  Object.assign(form, { title: '', content: '', enabled: 0, sortOrder: 0 });
  dialogVisible.value = true;
}

function openEdit(row: AdminAnnouncement) {
  editingId.value = row.id;
  Object.assign(form, {
    title: row.title,
    content: row.content,
    enabled: row.enabled,
    sortOrder: row.sortOrder
  });
  dialogVisible.value = true;
}

async function save() {
  saving.value = true;
  try {
    const payload = { ...form };
    if (editingId.value) {
      await updateAnnouncement(editingId.value, payload);
    } else {
      await createAnnouncement(payload);
    }
    ElMessage.success('公告已保存');
    dialogVisible.value = false;
    loadData();
  } finally {
    saving.value = false;
  }
}

async function toggleEnabled(row: AdminAnnouncement) {
  await updateAnnouncementEnabled(row.id, row.enabled === 1 ? 0 : 1);
  ElMessage.success(row.enabled === 1 ? '公告已下线' : '公告已发布');
  loadData();
}

async function remove(row: AdminAnnouncement) {
  await deleteAnnouncement(row.id);
  ElMessage.success('公告已删除');
  loadData();
}

function handleSelectionChange(rows: AdminAnnouncement[]) {
  selectedIds.value = rows.map((row) => row.id);
}

async function batchRemove() {
  await ElMessageBox.confirm(`确认删除选中的 ${selectedIds.value.length} 条公告？`, '批量删除', { type: 'warning' });
  await batchDeleteAnnouncements(selectedIds.value);
  ElMessage.success('公告已删除');
  loadData();
}

function handlePageChange(value: number) {
  page.value = value;
  loadData();
}
</script>
