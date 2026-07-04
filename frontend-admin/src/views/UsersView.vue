<template>
  <el-card shadow="never">
    <template #header>
      <div class="table-header">
        <span>用户列表</span>
        <div class="toolbar">
          <el-select v-model="identityType" style="width: 132px" @change="handleIdentityChange">
            <el-option label="全部用户" value="ALL" />
            <el-option label="会员" value="MEMBER" />
            <el-option label="代理" value="AGENT" />
            <el-option label="非会员" value="NON_MEMBER" />
          </el-select>
          <el-input v-model="keyword" clearable placeholder="搜索用户名/邮箱/手机号" style="width: 240px" @keyup.enter="loadData" />
          <el-button :disabled="!selectedIds.length" type="danger" plain @click="batchRemove">批量删除</el-button>
          <el-button type="primary" @click="openCreate">新增用户</el-button>
        </div>
      </div>
    </template>

    <el-table
      class="users-table"
      :data="records"
      v-loading="loading"
      border
      row-key="id"
      @selection-change="handleSelectionChange"
    >
      <el-table-column type="selection" width="44" align="center" />
      <el-table-column label="ID" width="56" align="center">
        <template #default="{ $index }">{{ (page - 1) * pageSize + $index + 1 }}</template>
      </el-table-column>
      <el-table-column prop="username" label="用户名" min-width="100" show-overflow-tooltip />
      <el-table-column label="邮箱" min-width="180" show-overflow-tooltip>
        <template #default="{ row }">{{ row.email || '未绑定' }}</template>
      </el-table-column>
      <el-table-column label="电话号码" width="128" show-overflow-tooltip>
        <template #default="{ row }">{{ row.mobile || '未绑定' }}</template>
      </el-table-column>
      <el-table-column label="会员/代理" width="150" align="center">
        <template #default="{ row }">
          <div class="identity-tags">
            <el-tag v-if="row.isAgent === 1" type="success">{{ row.agentLevel || '代理' }}</el-tag>
            <el-tag v-else :type="row.isMember === 1 ? 'warning' : 'info'">{{ row.isMember === 1 ? row.memberLevel : '非会员' }}</el-tag>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="会员到期" width="132" show-overflow-tooltip>
        <template #default="{ row }">{{ memberExpireText(row) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="78" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '正常' : '禁用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="注册时间" width="142" show-overflow-tooltip>
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="178" fixed="right" align="center">
        <template #default="{ row }">
          <div class="action-buttons">
            <el-button size="small" @click="openEdit(row)">编辑</el-button>
            <el-button size="small" :type="row.status === 1 ? 'warning' : 'success'" @click="toggleStatus(row)">
              {{ row.status === 1 ? '封禁' : '解封' }}
            </el-button>
            <el-popconfirm title="确认删除该用户及其生成记录？" @confirm="removeUser(row)">
              <template #reference>
                <el-button size="small" type="danger">删除</el-button>
              </template>
            </el-popconfirm>
          </div>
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

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑用户' : '新增用户'" width="520px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="用户名">
          <el-input v-model="form.username" placeholder="4-20 位字母、数字或下划线" />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="form.nickname" />
        </el-form-item>
        <el-form-item :label="editingId ? '新密码' : '密码'">
          <el-input v-model="form.password" type="password" show-password :placeholder="editingId ? '留空则不修改' : '请输入密码'" />
        </el-form-item>
        <el-form-item label="是否会员">
          <el-switch v-model="form.isMember" :active-value="1" :inactive-value="0" active-text="会员" inactive-text="非会员" />
        </el-form-item>
        <el-form-item label="是否代理">
          <el-switch v-model="form.isAgent" :active-value="1" :inactive-value="0" active-text="代理" inactive-text="非代理" />
        </el-form-item>
        <el-form-item v-if="form.isMember === 1 && form.isAgent !== 1" label="会员套餐">
          <el-select v-model="form.memberPackageId" placeholder="请选择会员套餐" style="width: 100%">
            <el-option
              v-for="item in memberPackages"
              :key="item.id"
              :label="`${item.name}（${packageValidText(item.validDays)}）`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.isMember === 1 && form.isAgent !== 1" label="到期时间">
          <el-input :model-value="selectedPackageExpireText" disabled />
        </el-form-item>
        <el-form-item v-if="form.isAgent === 1" label="代理套餐">
          <el-select v-model="form.agentPackageId" placeholder="请选择代理套餐" style="width: 100%">
            <el-option
              v-for="item in agentPackages"
              :key="item.id"
              :label="`${item.name}（${packageValidText(item.validDays)}）`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.isAgent === 1" label="代理到期">
          <el-input :model-value="selectedAgentPackageExpireText" disabled />
        </el-form-item>
        <el-form-item v-if="form.isAgent === 1" label="赠送会员">
          <el-input :model-value="selectedAgentGiftMemberText" disabled />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="正常" inactive-text="禁用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveUser">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  batchDeleteUsers,
  createUser,
  deleteUser,
  getMemberPackages,
  getUsers,
  updateUser,
  updateUserStatus,
  type AdminMemberPackage,
  type AdminUser
} from '@/api/admin';
import { formatDateTime } from '@/utils/date';
import { computed } from 'vue';

const records = ref<AdminUser[]>([]);
const memberPackages = ref<AdminMemberPackage[]>([]);
const agentPackages = ref<AdminMemberPackage[]>([]);
const selectedIds = ref<number[]>([]);
const loading = ref(false);
const saving = ref(false);
const keyword = ref('');
const identityType = ref<'ALL' | 'MEMBER' | 'AGENT' | 'NON_MEMBER'>('ALL');
const page = ref(1);
const pageSize = 10;
const total = ref(0);
const dialogVisible = ref(false);
const editingId = ref<number | null>(null);
let searchTimer: number | undefined;

const form = reactive({
  username: '',
  nickname: '',
  password: '',
  memberLevel: 'FREE',
  memberPackageId: null as number | null,
  isMember: 0,
  memberExpireTime: '',
  agentLevel: '',
  agentPackageId: null as number | null,
  isAgent: 0,
  agentExpireTime: '',
  remainGenerateCount: 10,
  status: 1
});

const selectedMemberPackage = computed(() => memberPackages.value.find((item) => item.id === form.memberPackageId) || null);
const selectedAgentPackage = computed(() => agentPackages.value.find((item) => item.id === form.agentPackageId) || null);
const selectedPackageExpireText = computed(() => {
  const item = selectedMemberPackage.value;
  if (!item) {
    return '请选择会员套餐';
  }
  if (item.validDays <= 0) {
    return '永久有效';
  }
  return `${item.validDays}天后到期`;
});
const selectedAgentPackageExpireText = computed(() => {
  const item = selectedAgentPackage.value;
  if (!item) {
    return '请选择代理套餐';
  }
  if (item.validDays <= 0) {
    return '永久有效';
  }
  return `${item.validDays}天后到期`;
});
const selectedAgentGiftMemberText = computed(() => {
  const item = selectedAgentPackage.value;
  if (!item) {
    return '请选择代理套餐';
  }
  if (item.giftMemberDays == null) {
    return '未配置';
  }
  if (item.giftMemberDays <= 0) {
    return '永久会员';
  }
  return `${item.giftMemberDays}天会员`;
});

onMounted(() => {
  loadMemberPackages();
  loadAgentPackages();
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
    const result = await getUsers({ page: page.value, pageSize, keyword: keyword.value, identityType: identityType.value });
    records.value = result.data.records;
    total.value = result.data.total;
    selectedIds.value = [];
  } finally {
    loading.value = false;
  }
}

async function loadMemberPackages() {
  const result = await getMemberPackages({ page: 1, pageSize: 100, packageType: 'MEMBER' });
  memberPackages.value = result.data.records.filter((item) => item.enabled === 1);
}

async function loadAgentPackages() {
  const result = await getMemberPackages({ page: 1, pageSize: 100, packageType: 'AGENT' });
  agentPackages.value = result.data.records.filter((item) => item.enabled === 1);
}

function openCreate() {
  editingId.value = null;
  Object.assign(form, {
    username: '',
    nickname: '',
    password: '',
    memberLevel: 'FREE',
    memberPackageId: null,
    isMember: 0,
    memberExpireTime: '',
    agentLevel: '',
    agentPackageId: null,
    isAgent: 0,
    agentExpireTime: '',
    remainGenerateCount: 10,
    status: 1
  });
  dialogVisible.value = true;
}

function openEdit(row: AdminUser) {
  editingId.value = row.id;
  Object.assign(form, {
    username: row.username,
    nickname: row.nickname,
    password: '',
    memberLevel: row.memberLevel,
    memberPackageId: row.memberPackageId || null,
    isMember: row.isMember,
    memberExpireTime: row.memberExpireTime || '',
    agentLevel: row.agentLevel || '',
    agentPackageId: row.agentPackageId || null,
    isAgent: row.isAgent || 0,
    agentExpireTime: row.agentExpireTime || '',
    remainGenerateCount: row.remainGenerateCount,
    status: row.status
  });
  dialogVisible.value = true;
}

async function saveUser() {
  saving.value = true;
  try {
    if (form.isAgent === 1) {
      form.isMember = 1;
      form.memberPackageId = form.agentPackageId;
      form.memberExpireTime = '';
    } else if (form.isMember !== 1) {
      form.memberLevel = 'FREE';
      form.memberPackageId = null;
      form.memberExpireTime = '';
    } else if (!form.memberPackageId) {
      ElMessage.warning('请选择会员套餐');
      return;
    }
    if (form.isAgent !== 1) {
      form.agentLevel = '';
      form.agentPackageId = null;
      form.agentExpireTime = '';
    } else if (!form.agentPackageId) {
      ElMessage.warning('请选择代理套餐');
      return;
    }
    if (editingId.value) {
      await updateUser(editingId.value, form);
    } else {
      await createUser(form);
    }
    ElMessage.success('用户已保存');
    dialogVisible.value = false;
    loadData();
  } finally {
    saving.value = false;
  }
}

async function toggleStatus(row: AdminUser) {
  await updateUserStatus(row.id, row.status === 1 ? 0 : 1);
  ElMessage.success(row.status === 1 ? '用户已封禁' : '用户已解封');
  loadData();
}

async function removeUser(row: AdminUser) {
  await deleteUser(row.id);
  ElMessage.success('用户已删除');
  loadData();
}

function handleSelectionChange(rows: AdminUser[]) {
  selectedIds.value = rows.map((row) => row.id);
}

async function batchRemove() {
  await ElMessageBox.confirm(`确认删除选中的 ${selectedIds.value.length} 个用户及其生成记录？`, '批量删除', { type: 'warning' });
  await batchDeleteUsers(selectedIds.value);
  ElMessage.success('用户已删除');
  loadData();
}

function handlePageChange(value: number) {
  page.value = value;
  loadData();
}

function handleIdentityChange() {
  page.value = 1;
  loadData();
}

function memberExpireText(row: AdminUser) {
  if (row.isMember !== 1) {
    return '-';
  }
  return row.memberExpireTime || '永久有效';
}

function packageValidText(validDays: number) {
  return validDays <= 0 ? '永久有效' : `${validDays}天`;
}
</script>

<style scoped>
.users-table {
  width: 100%;
}

.users-table :deep(.el-table__cell) {
  padding: 9px 0;
}

.users-table :deep(.cell) {
  padding: 0 8px;
  line-height: 1.45;
}

.users-table :deep(.el-tag) {
  max-width: 92px;
  overflow: hidden;
  text-overflow: ellipsis;
  vertical-align: middle;
}

.identity-tags {
  display: grid;
  justify-items: center;
  gap: 6px;
}

.users-table :deep(th.el-table__cell) {
  background: #f8fafc;
  color: #5f6b7a;
  font-weight: 600;
}

.action-buttons {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  white-space: nowrap;
}

.action-buttons :deep(.el-button) {
  padding-left: 8px;
  padding-right: 8px;
}

.action-buttons :deep(.el-button + .el-button) {
  margin-left: 0;
}
</style>
