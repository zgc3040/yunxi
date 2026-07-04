<template>
  <el-card shadow="never">
    <template #header>
      <div class="table-header">
        <span>工具列表</span>
        <div class="toolbar">
          <el-input v-model="keyword" clearable placeholder="搜索工具名称/描述" style="width: 260px" @keyup.enter="loadData" />
          <el-button @click="openCategoryManager">模块管理</el-button>
          <el-button :disabled="!selectedIds.length" type="danger" plain @click="batchRemove">批量删除</el-button>
          <el-button type="primary" @click="openCreate">新增工具</el-button>
        </div>
      </div>
    </template>

    <el-tabs v-model="activeCategory" class="category-tabs" @tab-change="handleCategoryChange">
      <el-tab-pane label="全部工具" name="" />
      <el-tab-pane v-for="item in categories" :key="item.code" :name="item.code">
        <template #label>
          <span>{{ item.name }}</span>
          <el-tag v-if="item.enabled !== 1" class="tab-status" size="small" type="info">停用</el-tag>
        </template>
      </el-tab-pane>
    </el-tabs>

    <el-table :data="records" v-loading="loading" border @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="48" />
      <el-table-column label="ID" width="70">
        <template #default="{ $index }">{{ (page - 1) * pageSize + $index + 1 }}</template>
      </el-table-column>
      <el-table-column prop="name" label="工具名称" width="140" />
      <el-table-column prop="description" label="描述" min-width="220" show-overflow-tooltip />
      <el-table-column label="模块" width="150">
        <template #default="{ row }">{{ row.categoryName || row.category }}</template>
      </el-table-column>
      <el-table-column label="模型" width="160">
        <template #default="{ row }">{{ row.modelName || '-' }}</template>
      </el-table-column>
      <el-table-column prop="sortOrder" label="排序" width="80" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.enabled === 1 ? 'success' : 'info'">{{ row.enabled === 1 ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="240" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" :type="row.enabled === 1 ? 'warning' : 'success'" @click="toggleEnabled(row)">
            {{ row.enabled === 1 ? '停用' : '启用' }}
          </el-button>
          <el-popconfirm title="确认删除该工具？前台会同步不再展示。" @confirm="removeTool(row)">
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

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑工具' : '新增工具'" width="780px">
      <el-form :model="form" label-width="110px">
        <el-row :gutter="12">
          <el-col :span="24">
            <el-form-item label="工具名称">
              <el-input v-model="form.name" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="描述">
          <el-input v-model="form.description" />
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="8">
            <el-form-item label="所属模块">
              <el-select v-model="form.category" filterable style="width: 100%" @change="applyCategoryDefaultModel">
                <el-option v-for="item in categories" :key="item.code" :label="categoryOptionLabel(item)" :value="item.code" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="绑定模型">
              <el-select v-model="form.modelCode" clearable filterable style="width: 100%">
                <el-option v-for="model in models" :key="model.code" :label="model.name" :value="model.code" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="排序">
              <el-input-number v-model="form.sortOrder" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="卡片图片">
          <div class="image-upload-row">
            <el-upload
              action="#"
              accept="image/*"
              :show-file-list="false"
              :http-request="uploadToolIcon"
            >
              <el-button type="primary" plain>添加图片</el-button>
            </el-upload>
            <img v-if="form.icon" class="inline-icon-preview" :src="form.icon" alt="" />
            <el-button v-if="form.icon" link type="danger" @click="form.icon = ''">清空</el-button>
          </div>
          <div class="form-tip">上传后用户端首页工具卡片会同步使用这张图片填充展示。</div>
        </el-form-item>
        <el-form-item label="表单 JSON">
          <el-input v-model="form.inputSchema" type="textarea" :rows="5" />
        </el-form-item>
        <el-form-item label="Prompt 模板">
          <el-input v-model="form.promptTemplate" type="textarea" :rows="6" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveTool">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="categoryDialogVisible" title="模块管理" width="860px">
      <el-form :model="categoryForm" label-width="90px">
        <el-row :gutter="12">
          <el-col :span="8">
            <el-form-item label="模块名称">
              <el-input v-model="categoryForm.name" placeholder="新媒体运营" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="排序">
              <el-input-number v-model="categoryForm.sortOrder" :min="0" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="状态">
              <el-switch v-model="categoryForm.enabled" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="模块描述">
          <el-input v-model="categoryForm.description" placeholder="展示给后台识别用途，用户端按模块名称同步显示" />
        </el-form-item>
        <div class="category-actions">
          <el-button @click="resetCategoryForm">清空</el-button>
          <el-button type="primary" :loading="savingCategory" @click="saveCategory">
            {{ editingCategoryId ? '保存模块' : '新增模块' }}
          </el-button>
        </div>
      </el-form>

      <el-table :data="categories" border class="category-table">
        <el-table-column prop="name" label="模块名称" width="150" />
        <el-table-column prop="description" label="描述" min-width="220" show-overflow-tooltip />
        <el-table-column label="默认模型" width="160">
          <template #default="{ row }">{{ row.modelName || row.modelCode || '-' }}</template>
        </el-table-column>
        <el-table-column prop="sortOrder" label="排序" width="80" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.enabled === 1 ? 'success' : 'info'">{{ row.enabled === 1 ? '启用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="310" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="editCategory(row)">编辑</el-button>
            <el-button size="small" type="primary" plain @click="openCategoryModelDialog(row)">设置模型</el-button>
            <el-button size="small" :type="row.enabled === 1 ? 'warning' : 'success'" @click="toggleCategory(row)">
              {{ row.enabled === 1 ? '停用' : '启用' }}
            </el-button>
            <el-popconfirm
              :title="row.code === 'HOME_CORE' ? '首页核心工具模块不能删除' : '确认删除该模块？用户端会同步不再展示。'"
              @confirm="removeCategory(row)"
            >
              <template #reference>
                <el-button size="small" type="danger" :disabled="row.code === 'HOME_CORE'">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <el-dialog v-model="categoryModelDialogVisible" title="设置模块模型" width="420px" append-to-body>
      <el-form label-width="90px">
        <el-form-item label="模块名称">
          <span>{{ modelCategory?.name || '-' }}</span>
        </el-form-item>
        <el-form-item label="选择模型">
          <el-select v-model="selectedCategoryModel" filterable style="width: 100%">
            <el-option v-for="model in models" :key="model.code" :label="model.name" :value="model.code" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="categoryModelDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="applyingCategoryModel" @click="applyCategoryModel">应用到全部工具</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  batchDeleteTools,
  createToolCategory,
  createTool,
  deleteToolCategory,
  deleteTool,
  getModels,
  getToolCategories,
  getTools,
  uploadImage,
  updateToolCategory,
  updateToolCategoryEnabled,
  updateToolCategoryModel,
  updateTool,
  updateToolEnabled,
  type AdminModel,
  type AdminTool,
  type AdminToolCategory
} from '@/api/admin';

const records = ref<AdminTool[]>([]);
const selectedIds = ref<number[]>([]);
const models = ref<AdminModel[]>([]);
const categories = ref<AdminToolCategory[]>([]);
const loading = ref(false);
const saving = ref(false);
const savingCategory = ref(false);
const keyword = ref('');
const activeCategory = ref('');
const page = ref(1);
const pageSize = 10;
const total = ref(0);
const dialogVisible = ref(false);
const categoryDialogVisible = ref(false);
const categoryModelDialogVisible = ref(false);
const editingId = ref<number | null>(null);
const editingCategoryId = ref<number | null>(null);
const modelCategory = ref<AdminToolCategory | null>(null);
const selectedCategoryModel = ref('');
const applyingCategoryModel = ref(false);
let searchTimer: number | undefined;

const form = reactive({
  code: '',
  name: '',
  description: '',
  icon: '',
  category: 'HOME_CORE',
  modelCode: '',
  inputSchema: '[]',
  promptTemplate: '',
  sortOrder: 0,
  enabled: 1
});

const categoryForm = reactive({
  code: '',
  name: '',
  description: '',
  sortOrder: 0,
  enabled: 1
});

const enabledCategories = computed(() => categories.value.filter((item) => item.enabled === 1));

onMounted(() => {
  loadCategories();
  loadModels();
  loadData();
});

watch(keyword, () => {
  window.clearTimeout(searchTimer);
  searchTimer = window.setTimeout(() => {
    page.value = 1;
    loadData();
  }, 300);
});

async function loadData() {
  loading.value = true;
  try {
    const result = await getTools({ page: page.value, pageSize, keyword: keyword.value, category: activeCategory.value });
    records.value = result.data.records;
    total.value = result.data.total;
    selectedIds.value = [];
  } finally {
    loading.value = false;
  }
}

async function loadCategories() {
  const result = await getToolCategories();
  categories.value = result.data;
}

async function loadModels() {
  const result = await getModels();
  models.value = result.data.filter((model) => model.enabled === 1);
}

function openCreate() {
  editingId.value = null;
  const defaultCategory = activeCategory.value || enabledCategories.value[0]?.code || categories.value[0]?.code || 'HOME_CORE';
  const categoryModelCode = categories.value.find((item) => item.code === defaultCategory)?.modelCode || '';
  const defaultModelCode = categoryModelCode || models.value.find((model) => model.code === 'DEEPSEEK_REASONER')?.code || models.value[0]?.code || '';
  Object.assign(form, {
    code: generateToolCode(),
    name: '',
    description: '',
    icon: '',
    category: defaultCategory,
    modelCode: defaultModelCode,
    inputSchema: '[]',
    promptTemplate: '',
    sortOrder: 0,
    enabled: 1
  });
  dialogVisible.value = true;
}

function openEdit(row: AdminTool) {
  editingId.value = row.id;
  Object.assign(form, {
    code: row.code,
    name: row.name,
    description: row.description,
    icon: row.icon,
    category: row.category,
    modelCode: row.modelCode || '',
    inputSchema: row.inputSchema || '[]',
    promptTemplate: row.promptTemplate,
    sortOrder: row.sortOrder,
    enabled: row.enabled
  });
  dialogVisible.value = true;
}

async function saveTool() {
  saving.value = true;
  try {
    const payload = { ...form, code: form.code || generateToolCode() };
    if (editingId.value) {
      await updateTool(editingId.value, payload);
    } else {
      await createTool(payload);
    }
    ElMessage.success('工具已保存');
    dialogVisible.value = false;
    loadData();
  } finally {
    saving.value = false;
  }
}

async function uploadToolIcon(options: { file: File }) {
  const result = await uploadImage(options.file);
  form.icon = result.data.url;
  ElMessage.success('图片已上传');
}

function generateToolCode() {
  return `TOOL_${Date.now()}`;
}

function handleCategoryChange() {
  page.value = 1;
  loadData();
}

function categoryOptionLabel(item: AdminToolCategory) {
  return item.enabled === 1 ? item.name : `${item.name}（停用）`;
}

function applyCategoryDefaultModel() {
  const categoryModelCode = categories.value.find((item) => item.code === form.category)?.modelCode || '';
  if (categoryModelCode) {
    form.modelCode = categoryModelCode;
  }
}

function openCategoryManager() {
  resetCategoryForm();
  categoryDialogVisible.value = true;
}

function resetCategoryForm() {
  editingCategoryId.value = null;
  Object.assign(categoryForm, {
    code: generateCategoryCode(),
    name: '',
    description: '',
    sortOrder: 0,
    enabled: 1
  });
}

function editCategory(row: AdminToolCategory) {
  editingCategoryId.value = row.id;
  Object.assign(categoryForm, {
    code: row.code,
    name: row.name,
    description: row.description || '',
    sortOrder: row.sortOrder,
    enabled: row.enabled
  });
}

async function saveCategory() {
  savingCategory.value = true;
  try {
    const payload = { ...categoryForm, code: categoryForm.code || generateCategoryCode() };
    if (editingCategoryId.value) {
      await updateToolCategory(editingCategoryId.value, payload);
    } else {
      await createToolCategory(payload);
    }
    ElMessage.success('模块已保存');
    await loadCategories();
    if (editingCategoryId.value && activeCategory.value === categoryForm.code) {
      loadData();
    }
    resetCategoryForm();
  } finally {
    savingCategory.value = false;
  }
}

function generateCategoryCode() {
  return `MODULE_${Date.now()}`;
}

async function toggleCategory(row: AdminToolCategory) {
  await updateToolCategoryEnabled(row.id, row.enabled === 1 ? 0 : 1);
  ElMessage.success(row.enabled === 1 ? '模块已停用，用户端不再展示' : '模块已启用');
  await loadCategories();
  loadData();
}

function openCategoryModelDialog(row: AdminToolCategory) {
  modelCategory.value = row;
  selectedCategoryModel.value = row.modelCode || models.value.find((model) => model.code === 'DEEPSEEK_REASONER')?.code || models.value[0]?.code || '';
  categoryModelDialogVisible.value = true;
}

async function applyCategoryModel() {
  if (!modelCategory.value || !selectedCategoryModel.value) {
    ElMessage.warning('请选择模型');
    return;
  }
  applyingCategoryModel.value = true;
  try {
    await updateToolCategoryModel(modelCategory.value.id, selectedCategoryModel.value);
    ElMessage.success('该模块下所有工具的模型已更新');
    categoryModelDialogVisible.value = false;
    await loadCategories();
    loadData();
  } finally {
    applyingCategoryModel.value = false;
  }
}

async function removeCategory(row: AdminToolCategory) {
  if (row.code === 'HOME_CORE') {
    return;
  }
  await deleteToolCategory(row.id);
  ElMessage.success('模块已删除，用户端已同步隐藏');
  if (activeCategory.value === row.code) {
    activeCategory.value = '';
  }
  await loadCategories();
  loadData();
}

async function toggleEnabled(row: AdminTool) {
  await updateToolEnabled(row.id, row.enabled === 1 ? 0 : 1);
  ElMessage.success(row.enabled === 1 ? '工具已停用' : '工具已启用');
  loadData();
}

async function removeTool(row: AdminTool) {
  await deleteTool(row.id);
  ElMessage.success('工具已删除');
  loadData();
}

function handleSelectionChange(rows: AdminTool[]) {
  selectedIds.value = rows.map((row) => row.id);
}

async function batchRemove() {
  await ElMessageBox.confirm(`确认删除选中的 ${selectedIds.value.length} 个工具？前台会同步不再展示。`, '批量删除', { type: 'warning' });
  await batchDeleteTools(selectedIds.value);
  ElMessage.success('工具已删除');
  loadData();
}

function handlePageChange(value: number) {
  page.value = value;
  loadData();
}
</script>

<style scoped>
.category-tabs {
  margin-bottom: 12px;
}

.tab-status {
  margin-left: 6px;
}

.category-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-bottom: 16px;
}

.category-table {
  margin-top: 8px;
}

.form-tip {
  margin-top: 6px;
  color: #909399;
  font-size: 12px;
  line-height: 1.5;
}

.image-upload-row {
  display: flex;
  align-items: center;
  gap: 12px;
  min-height: 34px;
}

.inline-icon-preview {
  width: 38px;
  height: 38px;
  object-fit: contain;
  border: 1px solid #e5e7eb;
  border-radius: 6px;
  background: #f9fafb;
}
</style>
