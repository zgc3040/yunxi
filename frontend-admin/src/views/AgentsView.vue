<template>
  <el-card shadow="never">
    <template #header>
      <div class="table-header">
        <span>代理列表</span>
        <div class="toolbar">
          <el-button type="primary" @click="openReward()">发放奖励</el-button>
          <el-button @click="openAutoRewardConfig">自动奖励设置</el-button>
          <el-input v-model="keyword" clearable placeholder="搜索用户名/昵称/手机号/代理套餐" style="width: 260px" @keyup.enter="loadData" />
          <el-button type="primary" :loading="loading" @click="loadData">查询</el-button>
        </div>
      </div>
    </template>

    <el-table :data="records" v-loading="loading" border row-key="id">
      <el-table-column label="ID" width="64" align="center">
        <template #default="{ $index }">{{ (page - 1) * pageSize + $index + 1 }}</template>
      </el-table-column>
      <el-table-column label="代理信息" min-width="150" show-overflow-tooltip>
        <template #default="{ row }">
          <div class="agent-cell">
            <strong>{{ row.username }}</strong>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="代理套餐" width="150" show-overflow-tooltip>
        <template #default="{ row }">{{ row.agentLevel || '代理' }}</template>
      </el-table-column>
      <el-table-column label="代理到期" width="150" show-overflow-tooltip>
        <template #default="{ row }">{{ row.agentExpireTime || '永久' }}</template>
      </el-table-column>
      <el-table-column label="客户" width="90" align="center" prop="totalCustomers" />
      <el-table-column label="累计收入" width="112" align="right">
        <template #default="{ row }">¥{{ formatAmount(row.totalIncome) }}</template>
      </el-table-column>
      <el-table-column label="带来收益" width="118" align="right">
        <template #default="{ row }">¥{{ formatAmount(row.developerIncome) }}</template>
      </el-table-column>
      <el-table-column label="注册时间" width="160" show-overflow-tooltip>
        <template #default="{ row }">{{ row.createdAt || '-' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="90" fixed="right" align="center">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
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

    <el-dialog v-model="rewardDialogVisible" title="发放代理奖励" width="440px">
      <el-form label-width="86px">
        <el-form-item label="发放范围">
          <el-checkbox v-model="rewardForm.allAgents">全部代理</el-checkbox>
        </el-form-item>
        <el-form-item label="代理">
          <el-select v-model="rewardForm.agentId" filterable placeholder="请选择代理" style="width: 100%" :disabled="rewardForm.allAgents">
            <el-option
              v-for="item in records"
              :key="item.id"
              :label="`${item.username}（${item.agentLevel || '代理'}）`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="奖励金额">
          <el-input-number v-model="rewardForm.amount" :min="0" :precision="2" :step="10" style="width: 100%" />
        </el-form-item>
        <el-form-item label="奖励名称">
          <el-input v-model="rewardForm.displayName" maxlength="20" show-word-limit placeholder="例如：平台发放奖励" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="rewardForm.remark" type="textarea" :rows="3" maxlength="60" show-word-limit placeholder="例如：活动奖励、线下补贴" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rewardDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="rewardSaving" :disabled="!rewardAmountValid" @click="submitReward">确认发放</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="autoConfigVisible" title="自动奖励设置" width="680px">
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="每条规则会独立判断，代理达到客户数或带来收益任一门槛时，该规则自动发放一次奖励。"
      />
      <div class="auto-config-toolbar">
        <span>自动奖励规则</span>
        <el-button type="primary" size="small" @click="addAutoRewardRule">新增规则</el-button>
      </div>
      <div class="auto-rule-list">
        <div v-for="(rule, index) in autoConfig.rules" :key="rule.id || index" class="auto-rule-card">
          <div class="auto-rule-head">
            <strong>规则 {{ index + 1 }}</strong>
            <div class="auto-rule-actions">
              <el-switch v-model="rule.enabled" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
              <el-button text type="danger" :disabled="(autoConfig.rules?.length || 0) <= 1" @click="removeAutoRewardRule(index)">删除</el-button>
            </div>
          </div>
          <el-form class="auto-config-form" label-width="112px">
            <el-form-item label="客户数门槛">
              <el-input-number v-model="rule.customerThreshold" :min="0" :step="1" style="width: 100%" />
            </el-form-item>
            <el-form-item label="带来收益门槛">
              <el-input-number v-model="rule.developerIncomeThreshold" :min="0" :precision="2" :step="100" style="width: 100%" />
            </el-form-item>
            <el-form-item label="奖励金额">
              <el-input-number v-model="rule.rewardAmount" :min="0" :precision="2" :step="10" style="width: 100%" />
            </el-form-item>
            <el-form-item label="奖励名称">
              <el-input v-model="rule.displayName" maxlength="20" show-word-limit placeholder="例如：平台发放奖励" />
            </el-form-item>
            <el-form-item label="奖励备注">
              <el-input v-model="rule.remark" maxlength="60" show-word-limit placeholder="可留空" />
            </el-form-item>
          </el-form>
        </div>
      </div>
      <template #footer>
        <el-button @click="autoConfigVisible = false">取消</el-button>
        <el-button type="primary" :loading="autoConfigSaving" @click="saveAutoRewardConfig">保存设置</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="editDialogVisible" title="编辑代理" width="460px">
      <el-form label-width="90px">
        <el-form-item label="用户名">
          <el-input :model-value="editingAgent?.username || ''" disabled />
        </el-form-item>
        <el-form-item label="是否代理">
          <el-switch v-model="editForm.isAgent" :active-value="1" :inactive-value="0" active-text="代理" inactive-text="取消代理" />
        </el-form-item>
        <el-form-item v-if="editForm.isAgent === 1" label="代理套餐">
          <el-select v-model="editForm.agentPackageId" placeholder="请选择代理套餐" style="width: 100%">
            <el-option
              v-for="item in agentPackages"
              :key="item.id"
              :label="`${item.name}（${packageValidText(item.validDays)}）`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="editSaving" @click="saveAgent">保存同步</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  createAgentReward,
  getAgentRewardConfig,
  getAgents,
  getMemberPackages,
  updateAgentRewardConfig,
  updateAgent,
  type AdminAgent,
  type AdminMemberPackage,
  type AdminAgentRewardConfig,
  type AdminAgentRewardRule
} from '@/api/admin';

const records = ref<AdminAgent[]>([]);
const agentPackages = ref<AdminMemberPackage[]>([]);
const loading = ref(false);
const keyword = ref('');
const page = ref(1);
const pageSize = 10;
const total = ref(0);
const rewardDialogVisible = ref(false);
const rewardSaving = ref(false);
const autoConfigVisible = ref(false);
const autoConfigSaving = ref(false);
const editDialogVisible = ref(false);
const editSaving = ref(false);
const editingAgent = ref<AdminAgent | null>(null);
let searchTimer: number | undefined;

const rewardForm = reactive({
  agentId: null as number | null,
  allAgents: false,
  amount: 0,
  displayName: '平台发放奖励',
  remark: ''
});

const rewardAmountValid = computed(() => Number.isFinite(Number(rewardForm.amount)) && Number(rewardForm.amount) > 0);

const autoConfig = reactive<AdminAgentRewardConfig>({
  enabled: 0,
  customerThreshold: 0,
  developerIncomeThreshold: 0,
  rewardAmount: 0,
  displayName: '平台发放奖励',
  remark: '',
  rules: [createDefaultRewardRule()]
});

const editForm = reactive({
  isAgent: 1,
  agentPackageId: null as number | null
});

onMounted(() => {
  loadData();
  loadAgentPackages();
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
    const result = await getAgents({ page: page.value, pageSize, keyword: keyword.value || undefined });
    records.value = result.data.records;
    total.value = result.data.total;
  } finally {
    loading.value = false;
  }
}

function handlePageChange(value: number) {
  page.value = value;
  loadData();
}

async function openReward(row?: AdminAgent) {
  rewardForm.agentId = row?.id || null;
  rewardForm.allAgents = false;
  rewardForm.amount = 0;
  try {
    const result = await getAgentRewardConfig();
    assignAutoConfig(result.data);
  } catch {
    // Keep the local default if the config request fails.
  }
  rewardForm.displayName = firstAutoRewardDisplayName();
  rewardForm.remark = '';
  rewardDialogVisible.value = true;
}

async function loadAgentPackages() {
  const result = await getMemberPackages({ page: 1, pageSize: 100, packageType: 'AGENT' });
  agentPackages.value = result.data.records;
}

async function submitReward() {
  if (!rewardForm.allAgents && !rewardForm.agentId) {
    ElMessage.error('请选择代理');
    return;
  }
  if (!Number.isFinite(Number(rewardForm.amount)) || Number(rewardForm.amount) <= 0) {
    ElMessage.error('请输入正确的奖励金额');
    return;
  }
  await ElMessageBox.confirm(
    rewardForm.allAgents ? '确认给全部有效代理发放该奖励？发放后会计入代理可提现收入。' : '确认发放该奖励？发放后会计入代理可提现收入。',
    '发放确认',
    { type: 'warning' }
  );
  rewardSaving.value = true;
  try {
    if (rewardForm.allAgents) {
      await createAgentReward(null, {
        amount: Number(rewardForm.amount),
        displayName: rewardForm.displayName || undefined,
        remark: rewardForm.remark || undefined,
        allAgents: 1
      });
    } else {
      await createAgentReward(rewardForm.agentId!, {
        amount: Number(rewardForm.amount),
        displayName: rewardForm.displayName || undefined,
        remark: rewardForm.remark || undefined
      });
    }
    ElMessage.success('奖励已发放');
    rewardDialogVisible.value = false;
    loadData();
  } finally {
    rewardSaving.value = false;
  }
}

async function openAutoRewardConfig() {
  const result = await getAgentRewardConfig();
  assignAutoConfig(result.data);
  autoConfigVisible.value = true;
}

async function saveAutoRewardConfig() {
  autoConfigSaving.value = true;
  try {
    const result = await updateAgentRewardConfig(autoConfig);
    assignAutoConfig(result.data);
    ElMessage.success('自动奖励设置已保存');
    autoConfigVisible.value = false;
  } finally {
    autoConfigSaving.value = false;
  }
}

function createDefaultRewardRule(): AdminAgentRewardRule {
  return {
    id: `RULE_${Date.now()}_${Math.random().toString(16).slice(2, 8)}`,
    enabled: 0,
    customerThreshold: 0,
    developerIncomeThreshold: 0,
    rewardAmount: 0,
    displayName: '平台发放奖励',
    remark: ''
  };
}

function normalizeRewardRule(rule?: Partial<AdminAgentRewardRule>): AdminAgentRewardRule {
  return {
    id: rule?.id || `RULE_${Date.now()}_${Math.random().toString(16).slice(2, 8)}`,
    enabled: rule?.enabled === 1 ? 1 : 0,
    customerThreshold: Number(rule?.customerThreshold || 0),
    developerIncomeThreshold: Number(rule?.developerIncomeThreshold || 0),
    rewardAmount: Number(rule?.rewardAmount || 0),
    displayName: rule?.displayName || '平台发放奖励',
    remark: rule?.remark || ''
  };
}

function assignAutoConfig(config: AdminAgentRewardConfig) {
  const rules = config.rules?.length
    ? config.rules.map((item) => normalizeRewardRule(item))
    : [normalizeRewardRule(config)];
  autoConfig.rules = rules;
  Object.assign(autoConfig, {
    ...rules[0],
    rules
  });
}

function addAutoRewardRule() {
  autoConfig.rules = [...(autoConfig.rules || []), createDefaultRewardRule()];
}

function removeAutoRewardRule(index: number) {
  const rules = [...(autoConfig.rules || [])];
  if (rules.length <= 1) {
    return;
  }
  rules.splice(index, 1);
  autoConfig.rules = rules;
}

function firstAutoRewardDisplayName() {
  const firstRule = autoConfig.rules?.[0];
  return firstRule?.displayName || autoConfig.displayName || '平台发放奖励';
}

function openEdit(row: AdminAgent) {
  editingAgent.value = row;
  editForm.isAgent = 1;
  editForm.agentPackageId = row.agentPackageId || null;
  editDialogVisible.value = true;
}

async function saveAgent() {
  if (!editingAgent.value) {
    return;
  }
  if (editForm.isAgent === 1 && !editForm.agentPackageId) {
    ElMessage.error('请选择代理套餐');
    return;
  }
  if (editForm.isAgent !== 1) {
    await ElMessageBox.confirm('确认取消该用户的代理资格？用户管理中的代理状态也会同步更新。', '同步确认', { type: 'warning' });
  }
  editSaving.value = true;
  try {
    await updateAgent(editingAgent.value.id, {
      isAgent: editForm.isAgent,
      agentPackageId: editForm.isAgent === 1 ? editForm.agentPackageId : null
    });
    ElMessage.success('代理信息已同步');
    editDialogVisible.value = false;
    loadData();
  } finally {
    editSaving.value = false;
  }
}

function packageValidText(days?: number) {
  if (!days || days <= 0) {
    return '永久';
  }
  return `${days}天`;
}

function formatAmount(value?: number | string) {
  const amount = Number(value || 0);
  if (!Number.isFinite(amount)) {
    return '0';
  }
  return amount % 1 === 0 ? String(amount) : amount.toFixed(2).replace(/0+$/, '').replace(/\.$/, '');
}
</script>

<style scoped>
.table-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
}

.agent-cell {
  display: block;
}

.agent-cell strong {
  color: #303133;
  font-weight: 600;
}

.pager {
  justify-content: flex-end;
  margin-top: 16px;
}

.auto-config-form {
  margin-top: 14px;
}

.auto-config-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16px;
  font-weight: 600;
}

.auto-rule-list {
  display: grid;
  gap: 12px;
  margin-top: 12px;
  max-height: 58vh;
  overflow-y: auto;
  padding-right: 4px;
}

.auto-rule-card {
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  padding: 14px 14px 2px;
}

.auto-rule-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.auto-rule-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}
</style>
