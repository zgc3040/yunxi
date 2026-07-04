<template>
  <div class="tutorial-admin">
    <el-card shadow="never">
      <template #header>
        <div class="table-header">
          <span>教程分类</span>
          <el-button type="primary" @click="openCategoryCreate">新增分类</el-button>
        </div>
      </template>
      <el-table :data="categories" border>
        <el-table-column label="ID" width="80">
          <template #default="{ $index }">{{ $index + 1 }}</template>
        </el-table-column>
        <el-table-column prop="name" label="分类名称" min-width="180" />
        <el-table-column prop="sortOrder" label="排序" width="90" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="row.enabled === 1 ? 'success' : 'info'">{{ row.enabled === 1 ? '启用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="openCategoryEdit(row)">编辑</el-button>
            <el-popconfirm title="确认删除该分类？文章会保留但取消分类。" @confirm="removeCategory(row)">
              <template #reference>
                <el-button size="small" type="danger">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="table-header">
          <span>教程文章</span>
          <div class="toolbar">
            <el-select v-model="categoryFilter" clearable placeholder="分类" style="width: 150px" @change="reloadArticles">
              <el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
            <el-select v-model="enabledFilter" clearable placeholder="状态" style="width: 130px" @change="reloadArticles">
              <el-option label="已发布" :value="1" />
              <el-option label="草稿" :value="0" />
            </el-select>
            <el-input v-model="keyword" clearable placeholder="搜索标题/摘要/内容" style="width: 240px" @keyup.enter="loadArticles" />
            <el-button type="primary" @click="openArticleCreate">新增文章</el-button>
          </div>
        </div>
      </template>

      <el-table :data="articles" v-loading="loading" border>
        <el-table-column label="ID" width="80">
          <template #default="{ $index }">{{ (page - 1) * pageSize + $index + 1 }}</template>
        </el-table-column>
        <el-table-column label="封面" width="120">
          <template #default="{ row }">
            <img v-if="row.coverUrl" class="cover-thumb" :src="row.coverUrl" alt="" />
            <span v-else class="empty-text">未配置</span>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="170" />
        <el-table-column prop="categoryName" label="分类" width="120" />
        <el-table-column prop="summary" label="摘要" min-width="220" show-overflow-tooltip />
        <el-table-column prop="viewCount" label="浏览" width="90" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.enabled === 1 ? 'success' : 'info'">{{ row.enabled === 1 ? '已发布' : '草稿' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="openArticleEdit(row)">编辑</el-button>
            <el-button size="small" :type="row.enabled === 1 ? 'warning' : 'success'" @click="toggleArticle(row)">
              {{ row.enabled === 1 ? '下线' : '发布' }}
            </el-button>
            <el-popconfirm title="确认删除该教程文章？" @confirm="removeArticle(row)">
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
    </el-card>

    <el-dialog v-model="categoryDialogVisible" :title="categoryEditingId ? '编辑分类' : '新增分类'" width="460px">
      <el-form :model="categoryForm" label-width="86px">
        <el-form-item label="分类名称">
          <el-input v-model="categoryForm.name" maxlength="50" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="categoryForm.sortOrder" :min="0" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="categoryForm.enabled" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="categoryDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveCategory">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="articleDialogVisible" :title="articleEditingId ? '编辑文章' : '新增文章'" width="820px">
      <el-form :model="articleForm" label-width="86px">
        <el-form-item label="标题">
          <el-input v-model="articleForm.title" maxlength="120" show-word-limit />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="articleForm.categoryId" clearable placeholder="请选择分类" style="width: 240px">
            <el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="封面图">
          <div class="upload-row">
            <el-upload action="#" accept="image/*" :show-file-list="false" :http-request="uploadCover">
              <el-button type="primary" plain>添加图片</el-button>
            </el-upload>
            <img v-if="articleForm.coverUrl" class="cover-preview" :src="articleForm.coverUrl" alt="" />
            <el-button v-if="articleForm.coverUrl" link type="danger" @click="articleForm.coverUrl = ''">清空</el-button>
          </div>
        </el-form-item>
        <el-form-item label="摘要">
          <el-input v-model="articleForm.summary" type="textarea" :rows="2" maxlength="255" show-word-limit />
        </el-form-item>
        <el-form-item label="正文">
          <div
            ref="contentEditor"
            class="rich-editor"
            contenteditable="true"
            data-placeholder="可粘贴带颜色、字号、加粗等格式的内容，也可以直接粘贴图片"
            @input="syncEditorContent"
            @paste="handleContentPaste"
          ></div>
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="排序">
              <el-input-number v-model="articleForm.sortOrder" :min="0" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-switch v-model="articleForm.enabled" :active-value="1" :inactive-value="0" active-text="发布" inactive-text="草稿" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="articleDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveArticle">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, reactive, ref, watch } from 'vue';
import { ElMessage } from 'element-plus';
import {
  createTutorialArticle,
  createTutorialCategory,
  deleteTutorialArticle,
  deleteTutorialCategory,
  getTutorialArticles,
  getTutorialCategories,
  updateTutorialArticle,
  updateTutorialArticleEnabled,
  updateTutorialCategory,
  uploadImage,
  type AdminTutorialArticle,
  type AdminTutorialCategory
} from '@/api/admin';
import { formatDateTime } from '@/utils/date';

type UploadOptions = { file: File };

const categories = ref<AdminTutorialCategory[]>([]);
const articles = ref<AdminTutorialArticle[]>([]);
const loading = ref(false);
const saving = ref(false);
const keyword = ref('');
const categoryFilter = ref<number | ''>('');
const enabledFilter = ref<number | ''>('');
const page = ref(1);
const pageSize = 10;
const total = ref(0);
const categoryDialogVisible = ref(false);
const articleDialogVisible = ref(false);
const contentEditor = ref<HTMLDivElement | null>(null);
const categoryEditingId = ref<number | null>(null);
const articleEditingId = ref<number | null>(null);
let searchTimer: number | undefined;

const categoryForm = reactive({ name: '', sortOrder: 0, enabled: 1 });
const articleForm = reactive({
  categoryId: undefined as number | undefined,
  title: '',
  summary: '',
  coverUrl: '',
  content: '',
  enabled: 1,
  sortOrder: 0
});

onMounted(async () => {
  await loadCategories();
  await loadArticles();
});

watch(keyword, () => {
  window.clearTimeout(searchTimer);
  searchTimer = window.setTimeout(reloadArticles, 300);
});

async function loadCategories() {
  const result = await getTutorialCategories();
  categories.value = result.data;
}

function reloadArticles() {
  page.value = 1;
  loadArticles();
}

async function loadArticles() {
  loading.value = true;
  try {
    const result = await getTutorialArticles({
      page: page.value,
      pageSize,
      keyword: keyword.value,
      categoryId: categoryFilter.value,
      enabled: enabledFilter.value
    });
    articles.value = result.data.records;
    total.value = result.data.total;
  } finally {
    loading.value = false;
  }
}

function openCategoryCreate() {
  categoryEditingId.value = null;
  Object.assign(categoryForm, { name: '', sortOrder: 0, enabled: 1 });
  categoryDialogVisible.value = true;
}

function openCategoryEdit(row: AdminTutorialCategory) {
  categoryEditingId.value = row.id;
  Object.assign(categoryForm, { name: row.name, sortOrder: row.sortOrder, enabled: row.enabled });
  categoryDialogVisible.value = true;
}

async function saveCategory() {
  if (categoryEditingId.value) {
    await updateTutorialCategory(categoryEditingId.value, categoryForm);
  } else {
    await createTutorialCategory(categoryForm);
  }
  ElMessage.success('分类已保存');
  categoryDialogVisible.value = false;
  await loadCategories();
  loadArticles();
}

async function removeCategory(row: AdminTutorialCategory) {
  await deleteTutorialCategory(row.id);
  ElMessage.success('分类已删除');
  await loadCategories();
  loadArticles();
}

function openArticleCreate() {
  articleEditingId.value = null;
  Object.assign(articleForm, {
    categoryId: categories.value[0]?.id,
    title: '',
    summary: '',
    coverUrl: '',
    content: '',
    enabled: 1,
    sortOrder: 0
  });
  articleDialogVisible.value = true;
  setEditorHtml('');
}

function openArticleEdit(row: AdminTutorialArticle) {
  articleEditingId.value = row.id;
  Object.assign(articleForm, {
    categoryId: row.categoryId,
    title: row.title,
    summary: row.summary || '',
    coverUrl: row.coverUrl || '',
    content: row.content || '',
    enabled: row.enabled,
    sortOrder: row.sortOrder
  });
  articleDialogVisible.value = true;
  setEditorHtml(row.content || '');
}

async function saveArticle() {
  saving.value = true;
  try {
    syncEditorContent();
    const payload = { ...articleForm };
    if (articleEditingId.value) {
      await updateTutorialArticle(articleEditingId.value, payload);
    } else {
      await createTutorialArticle(payload);
    }
    ElMessage.success('文章已保存');
    articleDialogVisible.value = false;
    loadArticles();
  } finally {
    saving.value = false;
  }
}

async function toggleArticle(row: AdminTutorialArticle) {
  await updateTutorialArticleEnabled(row.id, row.enabled === 1 ? 0 : 1);
  ElMessage.success(row.enabled === 1 ? '文章已下线' : '文章已发布');
  loadArticles();
}

async function removeArticle(row: AdminTutorialArticle) {
  await deleteTutorialArticle(row.id);
  ElMessage.success('文章已删除');
  loadArticles();
}

async function uploadCover(options: UploadOptions) {
  const result = await uploadImage(options.file);
  articleForm.coverUrl = result.data.url;
  ElMessage.success('封面已上传');
}

async function handleContentPaste(event: ClipboardEvent) {
  const items = Array.from(event.clipboardData?.items || []);
  const imageItem = items.find((item) => item.kind === 'file' && item.type.startsWith('image/'));
  const imageFile = imageItem?.getAsFile();
  if (!imageFile) {
    return;
  }
  event.preventDefault();
  const result = await uploadImage(imageFile);
  insertHtmlAtCursor(`<img src="${escapeAttribute(result.data.url)}" alt="图片" />`);
  syncEditorContent();
  ElMessage.success('图片已插入');
}

function syncEditorContent() {
  articleForm.content = contentEditor.value?.innerHTML || '';
}

function setEditorHtml(value: string) {
  nextTick(() => {
    if (contentEditor.value) {
      contentEditor.value.innerHTML = value || '';
    }
  });
}

function insertHtmlAtCursor(html: string) {
  const editor = contentEditor.value;
  if (!editor) {
    articleForm.content += html;
    return;
  }
  editor.focus();
  const selection = window.getSelection();
  if (!selection || selection.rangeCount === 0) {
    editor.insertAdjacentHTML('beforeend', html);
    return;
  }
  const range = selection.getRangeAt(0);
  range.deleteContents();
  const fragment = range.createContextualFragment(html);
  const lastNode = fragment.lastChild;
  range.insertNode(fragment);
  if (lastNode) {
    range.setStartAfter(lastNode);
    range.collapse(true);
    selection.removeAllRanges();
    selection.addRange(range);
  }
}

function escapeAttribute(value: string) {
  return value
    .replace(/&/g, '&amp;')
    .replace(/"/g, '&quot;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');
}

function handlePageChange(value: number) {
  page.value = value;
  loadArticles();
}
</script>

<style scoped>
.tutorial-admin {
  display: grid;
  gap: 18px;
}

.table-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.toolbar,
.upload-row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.cover-thumb {
  width: 82px;
  height: 48px;
  object-fit: cover;
  border-radius: 6px;
  background: #f3f4f6;
}

.cover-preview {
  width: 86px;
  height: 54px;
  object-fit: cover;
  border: 1px solid #e5e7eb;
  border-radius: 6px;
}

.empty-text {
  color: #9ca3af;
}

.rich-editor {
  min-height: 260px;
  width: 100%;
  box-sizing: border-box;
  overflow: auto;
  padding: 12px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background: #ffffff;
  color: #303133;
  line-height: 1.75;
  outline: none;
}

.rich-editor:focus {
  border-color: #409eff;
}

.rich-editor:empty::before {
  content: attr(data-placeholder);
  color: #a8abb2;
}

.rich-editor :deep(img) {
  max-width: 100%;
  height: auto;
}

.pager {
  justify-content: flex-end;
  margin-top: 18px;
}
</style>
