<template>
  <el-card class="setting-card" shadow="never">
    <template #header>
      <div class="table-header">
        <span>免费试用</span>
        <div class="toolbar">
          <el-input-number v-model="freeTrialCount" :min="0" />
          <el-button type="primary" :loading="savingFreeTrial" @click="saveFreeTrial">保存</el-button>
        </div>
      </div>
    </template>
    <el-alert type="info" show-icon :closable="false" title="非会员可免费试用的生成次数；保存后会同步非会员剩余次数，会员按有效天数使用，不扣次数。" />
  </el-card>

  <el-card shadow="never">
    <template #header>
      <div class="table-header">
        <span>套餐管理</span>
        <div class="toolbar">
          <el-radio-group v-model="activePackageType" @change="switchPackageType">
            <el-radio-button label="MEMBER">会员套餐</el-radio-button>
            <el-radio-button label="AGENT">代理套餐</el-radio-button>
          </el-radio-group>
          <el-input v-model="keyword" clearable placeholder="搜索套餐" style="width: 240px" @keyup.enter="loadData" />
          <el-button :disabled="!selectedIds.length" type="danger" plain @click="batchRemove">批量删除</el-button>
          <el-button type="primary" @click="openCreate">新增套餐</el-button>
        </div>
      </div>
    </template>

    <el-table :data="records" v-loading="loading" border @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="48" />
      <el-table-column prop="name" label="套餐名称" width="150" />
      <el-table-column prop="description" label="描述" min-width="220" show-overflow-tooltip />
      <el-table-column prop="price" label="价格" width="100" />
      <el-table-column prop="originalPrice" label="原价" width="100" />
      <el-table-column label="有效期" width="110">
        <template #default="{ row }">{{ validDaysText(row.validDays) }}</template>
      </el-table-column>
      <el-table-column v-if="activePackageType === 'AGENT'" label="赠送会员" width="110">
        <template #default="{ row }">{{ giftMemberDaysText(row.giftMemberDays) }}</template>
      </el-table-column>
      <el-table-column v-if="activePackageType === 'AGENT'" label="分成比例" width="110">
        <template #default="{ row }">{{ commissionRateText(row.commissionRate) }}</template>
      </el-table-column>
      <el-table-column prop="badgeText" label="左标签" width="100" />
      <el-table-column prop="rightBadgeText" label="右标签" width="100" />
      <el-table-column prop="sortOrder" label="排序" width="80" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.enabled === 1 ? 'success' : 'info'">{{ row.enabled === 1 ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" :type="row.enabled === 1 ? 'warning' : 'success'" @click="toggleEnabled(row)">
            {{ row.enabled === 1 ? '停用' : '启用' }}
          </el-button>
          <el-popconfirm title="确认删除该套餐？" @confirm="removeOne(row)">
            <template #reference>
              <el-button size="small" type="danger">删除</el-button>
            </template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination class="pager" layout="total, prev, pager, next" :current-page="page" :page-size="pageSize" :total="total" @current-change="handlePageChange" />

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑套餐' : '新增套餐'" width="620px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="套餐名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="form.description" /></el-form-item>
        <el-form-item label="价格"><el-input-number v-model="form.price" :precision="2" :min="0" /></el-form-item>
        <el-form-item label="原价"><el-input-number v-model="form.originalPrice" :precision="2" :min="0" /></el-form-item>
        <el-form-item label="有效期">
          <div class="valid-days-field">
            <div v-if="permanentValid" class="infinite-days-box" aria-label="永久有效">
              <button type="button" disabled>−</button>
              <span>∞</span>
              <button type="button" disabled>＋</button>
            </div>
            <el-input-number v-else v-model="form.validDays" :min="1" />
            <el-checkbox v-model="permanentValid" class="permanent-checkbox">永久有效</el-checkbox>
          </div>
        </el-form-item>
        <el-form-item v-if="activePackageType === 'AGENT'" label="赠送会员">
          <div class="valid-days-field">
            <div v-if="permanentGiftMember" class="infinite-days-box" aria-label="永久会员">
              <button type="button" disabled>−</button>
              <span>∞</span>
              <button type="button" disabled>＋</button>
            </div>
            <el-input-number v-else v-model="form.giftMemberDays" :min="1" />
            <el-checkbox v-model="permanentGiftMember" class="permanent-checkbox">永久会员</el-checkbox>
          </div>
        </el-form-item>
        <el-form-item v-if="activePackageType === 'AGENT'" label="分成比例">
          <el-input-number v-model="form.commissionRate" :precision="2" :min="0" :max="100" />
          <span class="form-unit">%</span>
        </el-form-item>
        <el-form-item label="左标签"><el-input v-model="form.badgeText" placeholder="例如：初级代理" /></el-form-item>
        <el-form-item label="右标签"><el-input v-model="form.rightBadgeText" placeholder="例如：返30%，留空则代理套餐自动按分成显示" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sortOrder" /></el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="savePackage">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  batchDeleteMemberPackages,
  createMemberPackage,
  getFreeTrialGenerateCount,
  getMemberPackages,
  updateFreeTrialGenerateCount,
  updateMemberPackage,
  updateMemberPackageEnabled,
  type AdminMemberPackage
} from '@/api/admin';

const records = ref<AdminMemberPackage[]>([]);
const selectedIds = ref<number[]>([]);
const activePackageType = ref<'MEMBER' | 'AGENT'>('MEMBER');
const loading = ref(false);
const saving = ref(false);
const freeTrialCount = ref(10);
const savingFreeTrial = ref(false);
const keyword = ref('');
const page = ref(1);
const pageSize = 10;
const total = ref(0);
const dialogVisible = ref(false);
const editingId = ref<number | null>(null);
const permanentValid = ref(false);
const permanentGiftMember = ref(false);
let searchTimer: number | undefined;

const form = reactive({
  packageType: 'MEMBER' as 'MEMBER' | 'AGENT',
  name: '',
  description: '',
  price: 0,
  originalPrice: 0,
  generateCount: 0,
  validDays: 30,
  giftMemberDays: null as number | null,
  commissionRate: 0,
  badgeText: '',
  rightBadgeText: '',
  sortOrder: 0,
  enabled: 1
});

onMounted(() => {
  loadFreeTrial();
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
    const result = await getMemberPackages({ page: page.value, pageSize, keyword: keyword.value, packageType: activePackageType.value });
    records.value = result.data.records;
    total.value = result.data.total;
    selectedIds.value = [];
  } finally {
    loading.value = false;
  }
}

async function loadFreeTrial() {
  const result = await getFreeTrialGenerateCount();
  freeTrialCount.value = result.data.count;
}

async function saveFreeTrial() {
  savingFreeTrial.value = true;
  try {
    const result = await updateFreeTrialGenerateCount(freeTrialCount.value);
    freeTrialCount.value = result.data.count;
    ElMessage.success('免费试用次数已保存');
  } finally {
    savingFreeTrial.value = false;
  }
}

function openCreate() {
  editingId.value = null;
  permanentValid.value = false;
  permanentGiftMember.value = activePackageType.value === 'AGENT';
  Object.assign(form, { packageType: activePackageType.value, name: '', description: '', price: 0, originalPrice: 0, generateCount: 0, validDays: activePackageType.value === 'AGENT' ? 0 : 30, giftMemberDays: activePackageType.value === 'AGENT' ? 0 : null, commissionRate: activePackageType.value === 'AGENT' ? 30 : null, badgeText: '', rightBadgeText: '', sortOrder: 0, enabled: 1 });
  dialogVisible.value = true;
}

function openEdit(row: AdminMemberPackage) {
  editingId.value = row.id;
  Object.assign(form, row);
  permanentValid.value = row.validDays <= 0;
  permanentGiftMember.value = activePackageType.value === 'AGENT' && (row.giftMemberDays == null || row.giftMemberDays <= 0);
  if (!permanentValid.value && form.validDays <= 0) {
    form.validDays = 30;
  }
  if (activePackageType.value === 'AGENT' && !permanentGiftMember.value && (!form.giftMemberDays || form.giftMemberDays <= 0)) {
    form.giftMemberDays = 30;
  }
  if (activePackageType.value === 'AGENT' && form.commissionRate == null) {
    form.commissionRate = 0;
  }
  dialogVisible.value = true;
}

async function savePackage() {
  saving.value = true;
  try {
    const payload = {
      ...form,
      packageType: activePackageType.value,
      validDays: permanentValid.value ? 0 : form.validDays,
      giftMemberDays: activePackageType.value === 'AGENT' ? (permanentGiftMember.value ? 0 : form.giftMemberDays) : null,
      commissionRate: activePackageType.value === 'AGENT' ? form.commissionRate : null
    };
    if (editingId.value) {
      await updateMemberPackage(editingId.value, payload);
    } else {
      await createMemberPackage(payload);
    }
    ElMessage.success('套餐已保存');
    dialogVisible.value = false;
    loadData();
  } finally {
    saving.value = false;
  }
}

async function toggleEnabled(row: AdminMemberPackage) {
  await updateMemberPackageEnabled(row.id, row.enabled === 1 ? 0 : 1);
  ElMessage.success(row.enabled === 1 ? '套餐已停用' : '套餐已启用');
  loadData();
}

function handleSelectionChange(rows: AdminMemberPackage[]) {
  selectedIds.value = rows.map((row) => row.id);
}

async function removeOne(row: AdminMemberPackage) {
  await batchDeleteMemberPackages([row.id]);
  ElMessage.success('套餐已删除');
  loadData();
}

async function batchRemove() {
  await ElMessageBox.confirm(`确认删除选中的 ${selectedIds.value.length} 个套餐？`, '批量删除', { type: 'warning' });
  await batchDeleteMemberPackages(selectedIds.value);
  ElMessage.success('套餐已删除');
  loadData();
}

function handlePageChange(value: number) {
  page.value = value;
  loadData();
}

function validDaysText(validDays: number) {
  return validDays <= 0 ? '永久有效' : `${validDays}天`;
}

function giftMemberDaysText(giftMemberDays?: number | null) {
  if (giftMemberDays == null) {
    return '未配置';
  }
  return giftMemberDays <= 0 ? '永久会员' : `${giftMemberDays}天`;
}

function commissionRateText(commissionRate?: number | null) {
  const rate = Number(commissionRate || 0);
  return `${Number.isFinite(rate) ? rate : 0}%`;
}

function switchPackageType() {
  page.value = 1;
  selectedIds.value = [];
  loadData();
}
</script>

<style scoped>
.setting-card {
  margin-bottom: 16px;
}

.valid-days-field {
  display: flex;
  align-items: center;
  gap: 16px;
}

.permanent-checkbox {
  flex-direction: row-reverse;
  gap: 8px;
}

.permanent-checkbox :deep(.el-checkbox__label) {
  padding-left: 0;
  padding-right: 0;
}

.infinite-days-box {
  display: inline-flex;
  width: 150px;
  height: 32px;
  overflow: hidden;
  box-sizing: border-box;
  border: 1px solid var(--el-border-color);
  border-radius: var(--el-border-radius-base);
  background: var(--el-fill-color-blank);
  color: var(--el-text-color-regular);
  vertical-align: middle;
}

.infinite-days-box button,
.infinite-days-box span {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 30px;
  box-sizing: border-box;
}

.infinite-days-box button {
  width: 32px;
  flex: 0 0 32px;
  border: 0;
  background: var(--el-fill-color-light);
  color: var(--el-text-color-placeholder);
  cursor: not-allowed;
}

.infinite-days-box span {
  flex: 1 1 auto;
  min-width: 0;
  border-right: 1px solid var(--el-border-color);
  border-left: 1px solid var(--el-border-color);
  font-size: 20px;
  line-height: 1;
}

.form-unit {
  margin-left: 8px;
  color: var(--el-text-color-regular);
}
</style>
