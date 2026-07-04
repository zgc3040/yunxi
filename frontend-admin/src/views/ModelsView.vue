<template>
  <el-card shadow="never">
    <template #header>
      <div class="table-header">
        <span>模型管理</span>
        <div class="toolbar">
          <el-button :disabled="!selectedIds.length" type="danger" plain @click="batchRemove">批量删除</el-button>
          <el-button @click="providerDialogVisible = true">供应商管理</el-button>
          <el-button type="primary" @click="openCreate">新增模型</el-button>
        </div>
      </div>
    </template>

    <el-alert
      class="model-tip"
      type="info"
      show-icon
      :closable="false"
      title="模型密钥仅用于后端调用，列表不显示；编辑已有模型时留空表示不修改原密钥。"
    />

    <el-table :data="records" v-loading="loading" border @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="48" />
      <el-table-column prop="name" label="展示名称" width="160" />
      <el-table-column prop="provider" label="供应商" width="120" />
      <el-table-column prop="modelName" label="模型名" min-width="180" />
      <el-table-column prop="baseUrl" label="Base URL" min-width="220" />
      <el-table-column label="状态" width="100">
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
          <el-popconfirm title="确认删除该模型？已绑定工具会清空模型绑定。" @confirm="removeModel(row)">
            <template #reference>
              <el-button size="small" type="danger">删除</el-button>
            </template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑模型' : '新增模型'" width="560px">
      <el-form :model="form" label-width="110px">
        <el-form-item label="展示名称">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="供应商">
          <el-select v-model="form.provider" style="width: 100%" @change="applyProviderDefaults">
            <el-option
              v-for="provider in enabledProviders"
              :key="provider.code"
              :label="provider.name"
              :value="provider.code"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="模型名">
          <el-select v-model="selectedModelName" filterable style="width: 100%" @change="handleModelNameChange">
            <el-option
              v-for="option in modelNameOptions"
              :key="option.value"
              :label="option.label"
              :value="option.value"
            />
            <el-option label="其他" :value="OTHER_MODEL_VALUE" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="selectedModelName === OTHER_MODEL_VALUE" label="自定义模型名">
          <el-input v-model.trim="form.modelName" placeholder="请输入供应商控制台中的模型名或 Model ID" />
        </el-form-item>
        <el-form-item label="Base URL">
          <el-input v-model="form.baseUrl" placeholder="https://api.xxx.com/v1 或完整 /chat/completions" />
        </el-form-item>
        <el-form-item label="模型密钥">
          <el-input
            v-model="form.apiKey"
            type="password"
            show-password
            autocomplete="new-password"
            :placeholder="editingId ? keyPlaceholder : '请输入该模型的 API Key'"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>
      </el-form>
      <el-alert
        v-if="testResult"
        class="test-result"
        :type="testResult.available ? 'success' : 'error'"
        show-icon
        :closable="false"
        :title="testResult.message"
      />
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button :loading="testing" @click="handleTestModel">测试模型</el-button>
        <el-button type="primary" :loading="saving" @click="saveModel">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="providerDialogVisible" title="供应商管理" width="760px">
      <div class="provider-toolbar">
        <el-button type="primary" @click="openProviderCreate">新增供应商</el-button>
      </div>
      <el-table :data="providers" border>
        <el-table-column prop="name" label="供应商" width="150" />
        <el-table-column prop="baseUrl" label="默认 Base URL" min-width="220" show-overflow-tooltip />
        <el-table-column prop="apiKeyEnv" label="默认密钥变量" width="150" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.enabled === 1 ? 'success' : 'info'">{{ row.enabled === 1 ? '启用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="openProviderEdit(row)">编辑</el-button>
            <el-popconfirm title="确认删除该供应商？已使用该供应商的模型可能不可保存。" @confirm="removeProvider(row)">
              <template #reference>
                <el-button size="small" type="danger">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <el-dialog v-model="providerFormVisible" :title="providerEditingId ? '编辑供应商' : '新增供应商'" width="520px">
      <el-form :model="providerForm" label-width="110px">
        <el-form-item label="供应商名称">
          <el-input v-model="providerForm.name" />
        </el-form-item>
        <el-form-item label="默认 Base URL">
          <el-input v-model="providerForm.baseUrl" placeholder="https://api.xxx.com/v1" />
        </el-form-item>
        <el-form-item label="密钥变量">
          <el-input v-model="providerForm.apiKeyEnv" placeholder="例如 MIMO_API_KEY，可留空" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="providerForm.sortOrder" :min="0" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="providerForm.enabled" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="providerFormVisible = false">取消</el-button>
        <el-button type="primary" :loading="providerSaving" @click="saveProvider">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  batchDeleteModels,
  createProvider,
  createModel,
  deleteProvider,
  deleteModel,
  getModels,
  getProviders,
  testModel,
  updateProvider,
  updateModel,
  updateModelEnabled,
  type AdminModel,
  type AdminModelTestResult,
  type AdminProvider
} from '@/api/admin';

const records = ref<AdminModel[]>([]);
const selectedIds = ref<number[]>([]);
const loading = ref(false);
const saving = ref(false);
const testing = ref(false);
const dialogVisible = ref(false);
const editingId = ref<number | null>(null);
const testResult = ref<AdminModelTestResult | null>(null);
const providers = ref<AdminProvider[]>([]);
const providerDialogVisible = ref(false);
const providerFormVisible = ref(false);
const providerSaving = ref(false);
const providerEditingId = ref<number | null>(null);
const OTHER_MODEL_VALUE = '__OTHER_MODEL__';
const selectedModelName = ref('');

interface ModelNameOption {
  label: string;
  value: string;
  baseUrl?: string;
  apiKeyEnv?: string;
  temperature?: number;
  maxTokens?: number;
}

const modelCatalog: Record<string, ModelNameOption[]> = {
  DEEPSEEK: [
    { label: 'DeepSeek V4 Flash', value: 'deepseek-v4-flash', baseUrl: 'https://api.deepseek.com', apiKeyEnv: 'DEEPSEEK_API_KEY', temperature: 0.7, maxTokens: 4096 },
    { label: 'DeepSeek V4 Pro', value: 'deepseek-v4-pro', baseUrl: 'https://api.deepseek.com', apiKeyEnv: 'DEEPSEEK_API_KEY', temperature: 0.6, maxTokens: 4096 },
    { label: 'DeepSeek Chat', value: 'deepseek-chat', baseUrl: 'https://api.deepseek.com', apiKeyEnv: 'DEEPSEEK_API_KEY', temperature: 0.7, maxTokens: 2048 },
    { label: 'DeepSeek Reasoner', value: 'deepseek-reasoner', baseUrl: 'https://api.deepseek.com', apiKeyEnv: 'DEEPSEEK_API_KEY', temperature: 0.6, maxTokens: 4096 }
  ],
  QWEN: [
    { label: '通义千问 Plus', value: 'qwen-plus', baseUrl: 'https://dashscope.aliyuncs.com/compatible-mode/v1', apiKeyEnv: 'DASHSCOPE_API_KEY', temperature: 0.7, maxTokens: 2048 },
    { label: '通义千问 Plus Latest', value: 'qwen-plus-latest', baseUrl: 'https://dashscope.aliyuncs.com/compatible-mode/v1', apiKeyEnv: 'DASHSCOPE_API_KEY', temperature: 0.7, maxTokens: 4096 },
    { label: '通义千问 Max', value: 'qwen-max', baseUrl: 'https://dashscope.aliyuncs.com/compatible-mode/v1', apiKeyEnv: 'DASHSCOPE_API_KEY', temperature: 0.7, maxTokens: 4096 },
    { label: '通义千问 Turbo', value: 'qwen-turbo', baseUrl: 'https://dashscope.aliyuncs.com/compatible-mode/v1', apiKeyEnv: 'DASHSCOPE_API_KEY', temperature: 0.7, maxTokens: 2048 }
  ],
  DOUBAO: [
    { label: '豆包 Seed 2.0 Lite 260428', value: 'doubao-seed-2-0-lite-260428', baseUrl: 'https://ark.cn-beijing.volces.com/api/v3', apiKeyEnv: 'ARK_API_KEY', temperature: 0.7, maxTokens: 4096 },
    { label: '豆包 Seed 2.0 Mini 260428', value: 'doubao-seed-2-0-mini-260428', baseUrl: 'https://ark.cn-beijing.volces.com/api/v3', apiKeyEnv: 'ARK_API_KEY', temperature: 0.7, maxTokens: 4096 },
    { label: '豆包 Seed 2.0 Pro', value: 'doubao-seed-2-0-pro-260215', baseUrl: 'https://ark.cn-beijing.volces.com/api/v3', apiKeyEnv: 'ARK_API_KEY', temperature: 0.7, maxTokens: 4096 },
    { label: '豆包 Seed 2.0 Lite 260215', value: 'doubao-seed-2-0-lite-260215', baseUrl: 'https://ark.cn-beijing.volces.com/api/v3', apiKeyEnv: 'ARK_API_KEY', temperature: 0.7, maxTokens: 4096 },
    { label: '豆包 Seed 2.0 Mini 260215', value: 'doubao-seed-2-0-mini-260215', baseUrl: 'https://ark.cn-beijing.volces.com/api/v3', apiKeyEnv: 'ARK_API_KEY', temperature: 0.7, maxTokens: 4096 },
    { label: '豆包 Seed 2.0 Code Preview', value: 'doubao-seed-2-0-code-preview-260215', baseUrl: 'https://ark.cn-beijing.volces.com/api/v3', apiKeyEnv: 'ARK_API_KEY', temperature: 0.7, maxTokens: 4096 },
    { label: '豆包 Seed 1.8', value: 'doubao-seed-1-8-251228', baseUrl: 'https://ark.cn-beijing.volces.com/api/v3', apiKeyEnv: 'ARK_API_KEY', temperature: 0.7, maxTokens: 4096 }
  ],
  XIAOMI: [
    { label: 'MIMO-V2.5 Pro', value: 'mimo-v2.5-pro', baseUrl: 'https://api.xiaomimimo.com/v1', apiKeyEnv: 'XIAOMI_MIMO_API_KEY', temperature: 0.7, maxTokens: 4096 }
  ],
  OPENAI_COMPATIBLE: [
    { label: 'GPT-5', value: 'gpt-5', apiKeyEnv: 'OPENAI_COMPATIBLE_API_KEY', temperature: 0.7, maxTokens: 4096 },
    { label: 'GPT-5 Mini', value: 'gpt-5-mini', apiKeyEnv: 'OPENAI_COMPATIBLE_API_KEY', temperature: 0.7, maxTokens: 4096 },
    { label: 'GPT-4.1', value: 'gpt-4.1', apiKeyEnv: 'OPENAI_COMPATIBLE_API_KEY', temperature: 0.7, maxTokens: 4096 }
  ]
};

const form = reactive({
  code: '',
  name: '',
  provider: 'DEEPSEEK',
  modelName: 'deepseek-chat',
  baseUrl: 'https://api.deepseek.com',
  apiKey: '',
  apiKeyEnv: 'DEEPSEEK_API_KEY',
  temperature: 0.7 as number | undefined,
  maxTokens: 2048 as number | undefined,
  systemPrompt: '',
  sortOrder: 0,
  enabled: 1
});

const providerForm = reactive({
  code: '',
  name: '',
  baseUrl: '',
  apiKeyEnv: '',
  sortOrder: 0,
  enabled: 1
});

const enabledProviders = computed(() => providers.value.filter((item) => item.enabled === 1));
const modelNameOptions = computed(() => modelCatalog[form.provider] || []);

const keyPlaceholder = computed(() => {
  const row = records.value.find((item) => item.id === editingId.value);
  return row?.apiKeyConfigured ? '已配置密钥，留空则不修改' : '请输入该模型的 API Key';
});

onMounted(() => {
  loadData();
  loadProviders();
});

async function loadData() {
  loading.value = true;
  try {
    const result = await getModels();
    records.value = result.data;
    selectedIds.value = [];
  } finally {
    loading.value = false;
  }
}

async function loadProviders() {
  const result = await getProviders();
  providers.value = result.data;
}

function openCreate() {
  editingId.value = null;
  testResult.value = null;
  Object.assign(form, {
    code: '',
    name: '',
    provider: 'DEEPSEEK',
    modelName: 'deepseek-chat',
    baseUrl: 'https://api.deepseek.com',
    apiKey: '',
    apiKeyEnv: 'DEEPSEEK_API_KEY',
    temperature: 0.7,
    maxTokens: 2048,
    systemPrompt: '',
    sortOrder: 0,
    enabled: 1
  });
  syncModelNameSelect();
  dialogVisible.value = true;
}

function openEdit(row: AdminModel) {
  editingId.value = row.id;
  testResult.value = null;
  Object.assign(form, {
    code: row.code,
    name: row.name,
    provider: row.provider,
    modelName: row.modelName,
    baseUrl: row.baseUrl || '',
    apiKey: '',
    apiKeyEnv: row.apiKeyEnv || '',
    temperature: row.temperature,
    maxTokens: row.maxTokens,
    systemPrompt: row.systemPrompt || '',
    sortOrder: row.sortOrder,
    enabled: row.enabled
  });
  syncModelNameSelect();
  dialogVisible.value = true;
}

async function saveModel() {
  saving.value = true;
  try {
    fillHiddenModelDefaults();
    if (editingId.value) {
      await updateModel(editingId.value, form);
    } else {
      await createModel(form);
    }
    ElMessage.success('模型已保存');
    dialogVisible.value = false;
    loadData();
  } finally {
    saving.value = false;
  }
}

async function handleTestModel() {
  testing.value = true;
  testResult.value = null;
  try {
    fillHiddenModelDefaults();
    const result = await testModel({ ...form, id: editingId.value || undefined });
    testResult.value = result.data;
    if (result.data.available) {
      ElMessage.success(result.data.message);
    } else {
      ElMessage.error(result.data.message);
    }
  } finally {
    testing.value = false;
  }
}

function fillHiddenModelDefaults() {
  if (!form.code) {
    form.code = buildModelCode(form.provider, form.modelName);
  }
  const provider = providers.value.find((item) => item.code === form.provider);
  if (provider && !form.baseUrl) {
    form.baseUrl = provider.baseUrl || '';
  }
  if (provider && !form.apiKeyEnv) {
    form.apiKeyEnv = provider.apiKeyEnv || '';
  }
  if (form.provider === 'MOCK') {
    form.apiKeyEnv = '';
    form.temperature = undefined;
    form.maxTokens = undefined;
  } else {
    form.temperature = form.temperature ?? 0.7;
    form.maxTokens = form.maxTokens ?? 2048;
  }
  form.systemPrompt = form.systemPrompt || '';
  form.sortOrder = form.sortOrder || 0;
}

function applyProviderDefaults() {
  const provider = providers.value.find((item) => item.code === form.provider);
  if (!provider) {
    return;
  }
  form.baseUrl = provider.baseUrl || '';
  form.apiKeyEnv = provider.apiKeyEnv || '';
  const firstModel = modelNameOptions.value[0];
  if (firstModel) {
    selectedModelName.value = firstModel.value;
    applyModelOption(firstModel);
  } else {
    selectedModelName.value = OTHER_MODEL_VALUE;
    form.modelName = '';
  }
}

function handleModelNameChange(value: string) {
  if (value === OTHER_MODEL_VALUE) {
    form.modelName = '';
    return;
  }
  const option = modelNameOptions.value.find((item) => item.value === value);
  if (option) {
    applyModelOption(option);
  }
}

function applyModelOption(option: ModelNameOption) {
  form.modelName = option.value;
  form.baseUrl = option.baseUrl || form.baseUrl;
  form.apiKeyEnv = option.apiKeyEnv || form.apiKeyEnv;
  form.temperature = option.temperature ?? form.temperature;
  form.maxTokens = option.maxTokens ?? form.maxTokens;
}

function syncModelNameSelect() {
  selectedModelName.value = modelNameOptions.value.some((item) => item.value === form.modelName)
    ? form.modelName
    : OTHER_MODEL_VALUE;
}

function buildModelCode(provider: string, modelName: string) {
  const normalizedModel = (modelName || 'MODEL').toUpperCase().replace(/[^A-Z0-9]+/g, '_').replace(/^_+|_+$/g, '');
  const suffix = Date.now().toString().slice(-6);
  return `${provider}_${normalizedModel}_${suffix}`.slice(0, 50);
}

async function toggleEnabled(row: AdminModel) {
  await updateModelEnabled(row.id, row.enabled === 1 ? 0 : 1);
  ElMessage.success(row.enabled === 1 ? '模型已停用' : '模型已启用');
  loadData();
}

async function removeModel(row: AdminModel) {
  await deleteModel(row.id);
  ElMessage.success('模型已删除');
  loadData();
}

function handleSelectionChange(rows: AdminModel[]) {
  selectedIds.value = rows.map((row) => row.id);
}

async function batchRemove() {
  await ElMessageBox.confirm(`确认删除选中的 ${selectedIds.value.length} 个模型？已绑定工具会清空模型绑定。`, '批量删除', { type: 'warning' });
  await batchDeleteModels(selectedIds.value);
  ElMessage.success('模型已删除');
  loadData();
}

function openProviderCreate() {
  providerEditingId.value = null;
  Object.assign(providerForm, {
    code: '',
    name: '',
    baseUrl: '',
    apiKeyEnv: '',
    sortOrder: 0,
    enabled: 1
  });
  providerFormVisible.value = true;
}

function openProviderEdit(row: AdminProvider) {
  providerEditingId.value = row.id;
  Object.assign(providerForm, {
    code: row.code,
    name: row.name,
    baseUrl: row.baseUrl || '',
    apiKeyEnv: row.apiKeyEnv || '',
    sortOrder: row.sortOrder,
    enabled: row.enabled
  });
  providerFormVisible.value = true;
}

async function saveProvider() {
  providerSaving.value = true;
  try {
    if (!providerForm.code) {
      providerForm.code = buildProviderCode(providerForm.name);
    }
    if (providerEditingId.value) {
      await updateProvider(providerEditingId.value, providerForm);
    } else {
      await createProvider(providerForm);
    }
    ElMessage.success('供应商已保存');
    providerFormVisible.value = false;
    loadProviders();
  } finally {
    providerSaving.value = false;
  }
}

async function removeProvider(row: AdminProvider) {
  await deleteProvider(row.id);
  ElMessage.success('供应商已删除');
  loadProviders();
}

function buildProviderCode(name: string) {
  const normalizedName = (name || 'PROVIDER').toUpperCase().replace(/[^A-Z0-9]+/g, '_').replace(/^_+|_+$/g, '');
  const suffix = Date.now().toString().slice(-6);
  return `${normalizedName}_${suffix}`.slice(0, 50);
}
</script>

<style scoped>
.test-result {
  margin-top: 12px;
}

.provider-toolbar {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 12px;
}
</style>
