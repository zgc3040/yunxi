<template>
  <div class="mail-center">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>发件邮箱配置</span>
          <el-button type="primary" :loading="savingMail" @click="saveMailConfigForm">保存邮箱配置</el-button>
        </div>
      </template>
      <el-alert
        class="mail-tip"
        type="info"
        :closable="false"
        show-icon
        title="授权码不会明文回显，留空表示继续使用当前授权码。保存后验证码邮件和后台群发邮件都会使用这里的配置。"
      />
      <el-form label-width="112px">
        <el-form-item label="SMTP服务器">
          <el-input v-model="mailForm.host" placeholder="例如 smtp.163.com" />
        </el-form-item>
        <el-form-item label="端口">
          <el-input-number v-model="mailForm.port" :min="1" :max="65535" controls-position="right" />
        </el-form-item>
        <el-form-item label="邮箱账号">
          <el-input v-model="mailForm.username" placeholder="发件邮箱账号" />
        </el-form-item>
        <el-form-item label="授权码">
          <el-input
            v-model="mailForm.password"
            type="password"
            show-password
            :placeholder="mailPasswordPlaceholder"
            autocomplete="new-password"
          />
        </el-form-item>
        <el-form-item label="发件邮箱">
          <el-input v-model="mailForm.fromAddress" placeholder="例如 yunxiweiyao@163.com" />
        </el-form-item>
        <el-form-item label="发件名称">
          <el-input v-model="mailForm.senderName" />
        </el-form-item>
        <el-form-item label="验证码有效期">
          <el-input-number v-model="mailForm.codeExpireMinutes" :min="1" :max="60" controls-position="right" />
          <span class="form-unit">分钟</span>
        </el-form-item>
        <el-form-item label="连接选项">
          <el-checkbox v-model="mailOptions.smtpAuth">SMTP认证</el-checkbox>
          <el-checkbox v-model="mailOptions.sslEnable">SSL</el-checkbox>
          <el-checkbox v-model="mailOptions.starttlsEnable">STARTTLS</el-checkbox>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>邮件模板</span>
          <div class="header-actions">
            <el-button :loading="savingTemplate" @click="saveTemplate">保存当前模板</el-button>
            <el-button type="primary" :loading="savingTemplate" @click="createTemplate">保存为新模板</el-button>
          </div>
        </div>
      </template>
      <el-tabs v-model="templateType" @tab-change="handleTemplateTypeChange">
        <el-tab-pane label="群发模板" name="CUSTOM" />
        <el-tab-pane label="验证码模板" name="VERIFY" />
      </el-tabs>
      <el-form label-width="86px" class="template-form">
        <el-form-item label="模板名称">
          <el-input v-model="templateForm.name" placeholder="请输入模板名称" />
        </el-form-item>
        <el-form-item label="邮件标题">
          <el-input v-model="templateForm.subject" placeholder="请输入邮件标题" />
        </el-form-item>
        <el-form-item label="邮件内容">
          <el-input
            v-model="templateForm.content"
            type="textarea"
            :rows="10"
            placeholder="支持 HTML，也支持变量：{{用户名}}、{{邮箱}}、{{发件名称}}"
          />
        </el-form-item>
        <div class="tip">可使用变量：<code v-for="item in activeVariables" :key="item">{{ item }}</code> 启用模板后，群发或验证码会使用对应类型下正在使用的模板。</div>
      </el-form>
      <el-table :data="templates" border class="template-table">
        <el-table-column label="ID" width="70">
          <template #default="{ $index }">{{ $index + 1 }}</template>
        </el-table-column>
        <el-table-column prop="name" label="模板名称" min-width="160" />
        <el-table-column prop="subject" label="邮件标题" min-width="220" show-overflow-tooltip />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.enabled === 1 ? 'success' : 'info'">{{ row.enabled === 1 ? '使用中' : '未使用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="editTemplate(row)">编辑</el-button>
            <el-button size="small" type="primary" plain :disabled="row.enabled === 1" @click="useTemplate(row)">使用</el-button>
            <el-popconfirm title="确认删除该模板？" @confirm="removeTemplate(row)">
              <template #reference>
                <el-button size="small" type="danger" :disabled="row.enabled === 1">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>发送邮件</span>
          <el-button type="success" :loading="sending" @click="sendMail">发送邮件</el-button>
        </div>
      </template>
      <el-form label-width="96px">
        <el-form-item label="发送人群">
          <el-radio-group v-model="sendForm.targetType">
            <el-radio-button label="ALL">全部邮箱</el-radio-button>
            <el-radio-button label="MEMBER">会员</el-radio-button>
            <el-radio-button label="NON_MEMBER">非会员</el-radio-button>
            <el-radio-button label="SINGLE">单独邮箱</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="sendForm.targetType === 'SINGLE'" label="邮箱列表">
          <el-input
            v-model="sendForm.singleEmails"
            type="textarea"
            :rows="3"
            placeholder="可输入多个邮箱，用换行、空格、逗号分隔"
          />
        </el-form-item>
        <el-form-item label="邮件标题">
          <el-input v-model="sendForm.subject" />
        </el-form-item>
        <el-form-item label="邮件内容">
          <el-input v-model="sendForm.content" type="textarea" :rows="10" />
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  activateMailTemplate,
  createMailTemplate,
  deleteMailTemplate,
  getMailConfig,
  getMailTemplate,
  getMailTemplates,
  sendCustomMail,
  updateMailConfig,
  updateMailTemplateById,
  type AdminMailTemplate
} from '@/api/admin';

const savingMail = ref(false);
const savingTemplate = ref(false);
const sending = ref(false);
const customVariables = ['{{用户名}}', '{{邮箱}}', '{{发件名称}}'];
const verifyVariables = ['{{验证码}}', '{{验证码类型}}', '{{验证码场景}}', '{{有效分钟}}', '{{发件名称}}'];
const mailPasswordConfigured = ref(false);
const templateType = ref<'CUSTOM' | 'VERIFY'>('CUSTOM');
const templates = ref<AdminMailTemplate[]>([]);
const editingTemplateId = ref<number | null>(null);

const mailForm = reactive({
  host: '',
  port: 465,
  username: '',
  password: '',
  fromAddress: '',
  senderName: '云羲AI',
  codeExpireMinutes: 10
});

const mailOptions = reactive({
  smtpAuth: true,
  starttlsEnable: false,
  sslEnable: true
});

const mailPasswordPlaceholder = computed(() => mailPasswordConfigured.value ? '已配置，留空不修改' : '请输入邮箱授权码');

const templateForm = reactive({
  name: '',
  subject: '',
  content: ''
});

const sendForm = reactive({
  targetType: 'ALL',
  singleEmails: '',
  subject: '',
  content: ''
});

const activeVariables = computed(() => templateType.value === 'VERIFY' ? verifyVariables : customVariables);

onMounted(async () => {
  await Promise.all([loadMailConfig(), loadTemplate()]);
});

async function loadMailConfig() {
  const result = await getMailConfig();
  mailForm.host = result.data.host || '';
  mailForm.port = result.data.port || 465;
  mailForm.username = result.data.username || '';
  mailForm.password = '';
  mailForm.fromAddress = result.data.fromAddress || '';
  mailForm.senderName = result.data.senderName || '云羲AI';
  mailForm.codeExpireMinutes = result.data.codeExpireMinutes || 10;
  mailOptions.smtpAuth = result.data.smtpAuth === 1;
  mailOptions.starttlsEnable = result.data.starttlsEnable === 1;
  mailOptions.sslEnable = result.data.sslEnable === 1;
  mailPasswordConfigured.value = !!result.data.passwordConfigured;
}

async function saveMailConfigForm() {
  savingMail.value = true;
  try {
    const result = await updateMailConfig({
      ...mailForm,
      smtpAuth: mailOptions.smtpAuth ? 1 : 0,
      starttlsEnable: mailOptions.starttlsEnable ? 1 : 0,
      sslEnable: mailOptions.sslEnable ? 1 : 0
    });
    mailForm.password = '';
    mailPasswordConfigured.value = !!result.data.passwordConfigured;
    ElMessage.success('邮箱配置已保存');
  } finally {
    savingMail.value = false;
  }
}

async function loadTemplate() {
  if (templateType.value === 'CUSTOM') {
    const result = await getMailTemplate();
    applyTemplate(result.data);
  }
  await loadTemplateList();
  if (templateType.value === 'CUSTOM') {
    syncSendForm();
  }
}

async function loadTemplateList() {
  const result = await getMailTemplates(templateType.value);
  templates.value = result.data;
  const active = result.data.find((item) => item.enabled === 1) || result.data[0];
  if (active) {
    applyTemplate(active);
  } else {
    resetTemplateForm();
  }
}

function applyTemplate(template: AdminMailTemplate) {
  editingTemplateId.value = template.id || null;
  templateForm.name = template.name || '';
  templateForm.subject = template.subject || '';
  templateForm.content = template.content || '';
}

function resetTemplateForm() {
  editingTemplateId.value = null;
  templateForm.name = templateType.value === 'VERIFY' ? '验证码模板' : '通知模板';
  templateForm.subject = templateType.value === 'VERIFY' ? '{{发件名称}}{{验证码类型}}' : '';
  templateForm.content = '';
}

async function handleTemplateTypeChange() {
  await loadTemplateList();
  if (templateType.value === 'CUSTOM') {
    if (templateType.value === 'CUSTOM') {
      syncSendForm();
    }
  }
}

function syncSendForm() {
  sendForm.subject = templateForm.subject;
  sendForm.content = templateForm.content;
}

async function saveTemplate() {
  if (!editingTemplateId.value) {
    await createTemplate();
    return;
  }
  savingTemplate.value = true;
  try {
    const result = await updateMailTemplateById(editingTemplateId.value, {
      ...templateForm,
      templateType: templateType.value
    });
    applyTemplate(result.data);
    await loadTemplateList();
    syncSendForm();
    ElMessage.success('邮件模板已保存');
  } finally {
    savingTemplate.value = false;
  }
}

async function createTemplate() {
  savingTemplate.value = true;
  try {
    const result = await createMailTemplate({
      ...templateForm,
      templateType: templateType.value
    });
    applyTemplate(result.data);
    await loadTemplateList();
    ElMessage.success('模板已保存');
  } finally {
    savingTemplate.value = false;
  }
}

function editTemplate(row: AdminMailTemplate) {
  applyTemplate(row);
}

async function useTemplate(row: AdminMailTemplate) {
  if (!row.id) {
    return;
  }
  await activateMailTemplate(row.id);
  await loadTemplateList();
  if (templateType.value === 'CUSTOM') {
    syncSendForm();
  }
  ElMessage.success('模板已启用');
}

async function removeTemplate(row: AdminMailTemplate) {
  if (!row.id) {
    return;
  }
  await deleteMailTemplate(row.id);
  await loadTemplateList();
  ElMessage.success('模板已删除');
}

async function sendMail() {
  await ElMessageBox.confirm('确认按当前筛选条件发送邮件？发送后无法撤回。', '发送邮件', { type: 'warning' });
  sending.value = true;
  try {
    const result = await sendCustomMail(sendForm);
    ElMessage.success(`发送完成：成功 ${result.data.success}，失败 ${result.data.failed}，共 ${result.data.total}`);
  } finally {
    sending.value = false;
  }
}
</script>

<style scoped>
.mail-center {
  display: grid;
  gap: 18px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.template-form {
  margin-top: 12px;
}

.template-table {
  margin-top: 18px;
}

.mail-tip {
  margin-bottom: 16px;
}

.form-unit {
  margin-left: 10px;
  color: #6b7280;
}

.tip {
  margin-left: 86px;
  color: #909399;
  font-size: 13px;
  line-height: 1.6;
}

.tip code {
  margin-right: 8px;
  border-radius: 4px;
  padding: 2px 6px;
  background: #f2f6fc;
  color: #409eff;
  font-family: inherit;
}
</style>
