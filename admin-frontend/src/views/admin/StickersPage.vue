<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createSticker,
  deleteSticker,
  fetchStickers,
  getStickerImageUrl,
  updateSticker,
  updateStickerEnabled,
  uploadStickerImage,
} from '../../api/adminStickers'
import {
  createStickerPack,
  deleteStickerPack,
  fetchStickerPacks,
  getStickerPackCoverUrl,
  importStickerPackZip,
  updateStickerPack,
  updateStickerPackEnabled,
  updateStickerPackUserVisible,
  uploadStickerPackCover,
} from '../../api/adminStickerPacks'
import { resolveApiError } from '../../api/http'

const loading = ref(false)
const packs = ref([])
const expandedPackId = ref(null)
const packStickers = ref([])
const loadingStickers = ref(false)

// Pack dialog
const packDialogVisible = ref(false)
const editingPackId = ref(null)
const packFormRef = ref(null)
const packForm = reactive({ name: '', description: '', sortOrder: 0 })
const packRules = {
  name: [{ required: true, message: '请输入集合名称', trigger: 'blur' }],
}

// Sticker dialog
const stickerDialogVisible = ref(false)
const editingStickerId = ref(null)
const stickerFormRef = ref(null)
const stickerForm = reactive({ name: '', displayName: '', packId: null, sortOrder: 0 })
const stickerRules = {
  name: [{ required: true, message: '请输入名称标识', trigger: 'blur' }],
  displayName: [{ required: true, message: '请输入显示名称', trigger: 'blur' }],
}

const uploadingPackId = ref(null)
const uploadingStickerId = ref(null)
const importingZip = ref(false)

async function loadPacks() {
  loading.value = true
  try {
    const response = await fetchStickerPacks()
    packs.value = response.data
  } catch (error) {
    ElMessage.error(resolveApiError(error, '加载失败'))
  } finally {
    loading.value = false
  }
}

async function handleZipImport(file) {
  const rawFile = file?.raw || file
  if (!rawFile) return
  if (!rawFile.name?.toLowerCase().endsWith('.zip')) {
    ElMessage.warning('请选择 .zip 格式的压缩包')
    return
  }
  if (rawFile.size > 20 * 1024 * 1024) {
    ElMessage.warning('压缩包大小不能超过 20MB')
    return
  }
  importingZip.value = true
  try {
    const response = await importStickerPackZip(rawFile)
    const data = response.data
    ElMessage.success(`已导入集合「${data.pack.name}」，共 ${data.importedCount} 个表情包`)
    await loadPacks()
    // Auto-expand the newly created pack
    expandedPackId.value = data.pack.id
    const stickerResp = await fetchStickers(data.pack.id)
    packStickers.value = stickerResp.data
  } catch (error) {
    ElMessage.error(resolveApiError(error, '导入失败'))
  } finally {
    importingZip.value = false
  }
}

async function expandPack(pack) {
  if (expandedPackId.value === pack.id) {
    expandedPackId.value = null
    packStickers.value = []
    return
  }
  const targetId = pack.id
  expandedPackId.value = targetId
  loadingStickers.value = true
  try {
    const response = await fetchStickers(targetId)
    if (expandedPackId.value !== targetId) return
    packStickers.value = response.data
  } catch (error) {
    if (expandedPackId.value !== targetId) return
    ElMessage.error(resolveApiError(error, '加载表情包失败'))
  } finally {
    if (expandedPackId.value === targetId) loadingStickers.value = false
  }
}

// Pack CRUD
function openCreatePackDialog() {
  editingPackId.value = null
  packForm.name = ''
  packForm.description = ''
  packForm.sortOrder = 0
  packDialogVisible.value = true
}

function openEditPackDialog(pack, event) {
  event.stopPropagation()
  editingPackId.value = pack.id
  packForm.name = pack.name
  packForm.description = pack.description || ''
  packForm.sortOrder = pack.sortOrder
  packDialogVisible.value = true
}

async function submitPack() {
  try { await packFormRef.value?.validate() } catch { return }
  try {
    if (editingPackId.value) {
      await updateStickerPack(editingPackId.value, { ...packForm })
      ElMessage.success('已保存')
    } else {
      await createStickerPack({ ...packForm })
      ElMessage.success('已创建')
    }
    packDialogVisible.value = false
    await loadPacks()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  }
}

async function handlePackCoverUpload(pack, file) {
  const rawFile = file?.raw || file
  if (!rawFile) return
  if (rawFile.size > 2 * 1024 * 1024) { ElMessage.warning('图片不能超过 2MB'); return }
  uploadingPackId.value = pack.id
  try {
    await uploadStickerPackCover(pack.id, rawFile)
    ElMessage.success('封面已上传')
    await loadPacks()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '上传失败'))
  } finally {
    uploadingPackId.value = null
  }
}

async function togglePack(pack) {
  try {
    await updateStickerPackEnabled(pack.id, !pack.enabled)
    await loadPacks()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '操作失败'))
  }
}

async function togglePackUserVisible(pack) {
  try {
    await updateStickerPackUserVisible(pack.id, !pack.userVisible)
    await loadPacks()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '操作失败'))
  }
}

async function removePack(pack, event) {
  event.stopPropagation()
  try {
    await ElMessageBox.confirm(`确认删除集合「${pack.name}」吗？其中的表情包不会被删除。`, '删除集合', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
      appendTo: 'body',
    })
    await deleteStickerPack(pack.id)
    ElMessage.success('已删除')
    if (expandedPackId.value === pack.id) { expandedPackId.value = null; packStickers.value = [] }
    await loadPacks()
  } catch (error) {
    if (error !== 'cancel') ElMessage.error(resolveApiError(error, '删除失败'))
  }
}

// Sticker CRUD
function openCreateStickerDialog() {
  editingStickerId.value = null
  stickerForm.name = ''
  stickerForm.displayName = ''
  stickerForm.packId = expandedPackId.value
  stickerForm.sortOrder = 0
  stickerDialogVisible.value = true
}

function openEditStickerDialog(sticker) {
  editingStickerId.value = sticker.id
  stickerForm.name = sticker.name
  stickerForm.displayName = sticker.displayName
  stickerForm.packId = sticker.packId
  stickerForm.sortOrder = sticker.sortOrder
  stickerDialogVisible.value = true
}

async function submitSticker() {
  try { await stickerFormRef.value?.validate() } catch { return }
  try {
    if (editingStickerId.value) {
      await updateSticker(editingStickerId.value, { ...stickerForm })
      ElMessage.success('已保存')
    } else {
      await createSticker({ ...stickerForm })
      ElMessage.success('已创建')
    }
    stickerDialogVisible.value = false
    if (expandedPackId.value) {
      const resp = await fetchStickers(expandedPackId.value)
      packStickers.value = resp.data
    }
    await loadPacks()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  }
}

async function handleStickerUpload(sticker, file) {
  const rawFile = file?.raw || file
  if (!rawFile) return
  if (rawFile.size > 2 * 1024 * 1024) { ElMessage.warning('图片不能超过 2MB'); return }
  uploadingStickerId.value = sticker.id
  try {
    await uploadStickerImage(sticker.id, rawFile)
    ElMessage.success('图片已上传')
    if (expandedPackId.value) {
      const resp = await fetchStickers(expandedPackId.value)
      packStickers.value = resp.data
    }
  } catch (error) {
    ElMessage.error(resolveApiError(error, '上传失败'))
  } finally {
    uploadingStickerId.value = null
  }
}

async function toggleSticker(sticker) {
  try {
    await updateStickerEnabled(sticker.id, !sticker.enabled)
    if (expandedPackId.value) {
      const resp = await fetchStickers(expandedPackId.value)
      packStickers.value = resp.data
    }
  } catch (error) {
    ElMessage.error(resolveApiError(error, '操作失败'))
  }
}

async function removeSticker(sticker) {
  try {
    await ElMessageBox.confirm(`确认删除表情包「${sticker.displayName}」吗？`, '删除表情包', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
      appendTo: 'body',
    })
    await deleteSticker(sticker.id)
    ElMessage.success('已删除')
    if (expandedPackId.value) {
      const resp = await fetchStickers(expandedPackId.value)
      packStickers.value = resp.data
    }
    await loadPacks()
  } catch (error) {
    if (error !== 'cancel') ElMessage.error(resolveApiError(error, '删除失败'))
  }
}

function formatSize(bytes) {
  if (!bytes || bytes === 0) return '未上传'
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / (1024 * 1024)).toFixed(1) + ' MB'
}

onMounted(loadPacks)
</script>

<template>
  <section class="table-section">
    <div class="table-header">
      <div>
        <p class="eyebrow">Stickers</p>
        <h2>表情包管理</h2>
        <p style="color: #888; margin-top: 4px; font-size: 13px">
          管理表情包集合和表情包。点击集合卡片展开查看、上传和管理其中的表情包。
        </p>
      </div>
      <div style="display: flex; gap: 8px">
        <el-upload :show-file-list="false" accept=".zip" :before-upload="(f) => { handleZipImport(f); return false }">
          <el-button :loading="importingZip">导入压缩包</el-button>
        </el-upload>
        <el-button type="primary" @click="openCreatePackDialog">新增集合</el-button>
      </div>
    </div>

    <div v-loading="loading || importingZip" :loading-text="importingZip ? '正在导入压缩包，请稍候...' : ''" class="pack-list">
      <div v-for="pack in packs" :key="pack.id" class="pack-block">
        <!-- Pack card header -->
        <div class="pack-card" :class="{ expanded: expandedPackId === pack.id }" @click="expandPack(pack)">
          <div class="pack-cover">
            <img v-if="pack.hasCover" :src="getStickerPackCoverUrl(pack.id)" :alt="pack.name" />
            <div v-else class="pack-cover-placeholder">
              <span>{{ pack.name?.charAt(0) || '?' }}</span>
            </div>
          </div>
          <div class="pack-meta">
            <div class="pack-title-row">
              <strong>{{ pack.name }}</strong>
              <el-tag size="small" :type="pack.enabled ? 'success' : 'info'">
                {{ pack.enabled ? '启用' : '禁用' }}
              </el-tag>
              <el-tag v-if="pack.userVisible" size="small" type="primary">用户可见</el-tag>
            </div>
            <p class="pack-desc">{{ pack.description || '暂无描述' }}</p>
            <p class="pack-count">{{ pack.stickerCount }} 个表情包</p>
          </div>
          <div class="pack-actions" @click.stop>
            <el-upload :show-file-list="false" accept="image/*" :before-upload="(f) => { handlePackCoverUpload(pack, f); return false }">
              <el-button size="small" :loading="uploadingPackId === pack.id">
                {{ pack.hasCover ? '更换封面' : '上传封面' }}
              </el-button>
            </el-upload>
            <el-button size="small" @click="openEditPackDialog(pack, $event)">编辑</el-button>
            <el-button size="small" :type="pack.enabled ? 'warning' : 'success'" @click.stop="togglePack(pack)">
              {{ pack.enabled ? '禁用' : '启用' }}
            </el-button>
            <el-button size="small" :type="pack.userVisible ? 'primary' : 'info'" @click.stop="togglePackUserVisible(pack)">
              {{ pack.userVisible ? '用户可见' : '用户不可见' }}
            </el-button>
            <el-button size="small" type="danger" @click="removePack(pack, $event)">删除</el-button>
          </div>
          <div class="pack-expand-icon">
            <span :class="{ rotated: expandedPackId === pack.id }">&#9660;</span>
          </div>
        </div>

        <!-- Expanded sticker list -->
        <Transition name="pack-expand">
          <div v-if="expandedPackId === pack.id" class="pack-sticker-panel">
            <div class="sticker-panel-header">
              <h3>{{ pack.name }} - 表情包列表</h3>
              <el-button type="primary" size="small" @click="openCreateStickerDialog">新增表情包</el-button>
            </div>
            <div v-loading="loadingStickers" class="sticker-grid">
              <div v-for="item in packStickers" :key="item.id" class="sticker-card">
                <div class="sticker-preview">
                  <img v-if="item.hasImage" :src="getStickerImageUrl(item.id)" :alt="item.displayName" />
                  <div v-else class="sticker-placeholder">
                    <span>{{ item.displayName?.charAt(0) || '?' }}</span>
                    <p>未上传</p>
                  </div>
                </div>
                <div class="sticker-info">
                  <div class="sticker-name-row">
                    <strong>{{ item.displayName }}</strong>
                    <el-tag size="small" :type="item.enabled ? 'success' : 'info'">
                      {{ item.enabled ? '启用' : '禁用' }}
                    </el-tag>
                  </div>
                  <p class="sticker-code">[sticker:{{ item.name }}]</p>
                  <p class="sticker-size">{{ formatSize(item.fileSize) }}</p>
                </div>
                <div class="sticker-actions">
                  <el-upload :show-file-list="false" accept="image/*" :before-upload="(f) => { handleStickerUpload(item, f); return false }">
                    <el-button size="small" :loading="uploadingStickerId === item.id">
                      {{ item.hasImage ? '更换' : '上传' }}
                    </el-button>
                  </el-upload>
                  <el-button size="small" @click="openEditStickerDialog(item)">编辑</el-button>
                  <el-button size="small" :type="item.enabled ? 'warning' : 'success'" @click="toggleSticker(item)">
                    {{ item.enabled ? '禁用' : '启用' }}
                  </el-button>
                  <el-button size="small" type="danger" @click="removeSticker(item)">删除</el-button>
                </div>
              </div>
              <div v-if="!loadingStickers && packStickers.length === 0" class="sticker-empty">
                <p>该集合暂无表情包，点击「新增表情包」添加</p>
              </div>
            </div>
          </div>
        </Transition>
      </div>

      <div v-if="!loading && packs.length === 0" class="pack-empty">
        <p>暂无表情包集合，点击右上角「新增集合」创建</p>
      </div>
    </div>

    <!-- Pack dialog -->
    <el-dialog v-model="packDialogVisible" :title="editingPackId ? '编辑集合' : '新增集合'" width="420px" :close-on-click-modal="false">
      <el-form ref="packFormRef" :model="packForm" :rules="packRules" label-width="100px">
        <el-form-item label="集合名称" prop="name">
          <el-input v-model="packForm.name" placeholder="如 日常表情、可爱动物" maxlength="100" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="packForm.description" type="textarea" :rows="2" placeholder="可选描述" maxlength="500" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="packForm.sortOrder" :min="0" :max="9999" controls-position="right" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="packDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitPack">保存</el-button>
      </template>
    </el-dialog>

    <!-- Sticker dialog -->
    <el-dialog v-model="stickerDialogVisible" :title="editingStickerId ? '编辑表情包' : '新增表情包'" width="420px" :close-on-click-modal="false">
      <el-form ref="stickerFormRef" :model="stickerForm" :rules="stickerRules" label-width="100px">
        <el-form-item label="名称标识" prop="name">
          <el-input v-model="stickerForm.name" placeholder="如 happy, love（英文小写）" maxlength="50" />
        </el-form-item>
        <el-form-item label="显示名称" prop="displayName">
          <el-input v-model="stickerForm.displayName" placeholder="如 开心, 爱心" maxlength="100" />
        </el-form-item>
        <el-form-item label="所属集合">
          <el-select v-model="stickerForm.packId" placeholder="选择集合" clearable style="width: 100%">
            <el-option v-for="p in packs" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="stickerForm.sortOrder" :min="0" :max="9999" controls-position="right" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="stickerDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitSticker">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<style scoped>
.pack-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 16px 0;
}
.pack-block {
  border-radius: 12px;
  overflow: hidden;
  border: 1px solid #e8e8e8;
  background: #fff;
}
.pack-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px 20px;
  cursor: pointer;
  transition: background 0.15s;
}
.pack-card:hover {
  background: #fafafa;
}
.pack-card.expanded {
  background: #f5f7ff;
  border-bottom: 1px solid #e8e8e8;
}
.pack-cover {
  width: 64px;
  height: 64px;
  border-radius: 10px;
  overflow: hidden;
  flex-shrink: 0;
  background: #f0f0f0;
  display: flex;
  align-items: center;
  justify-content: center;
}
.pack-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.pack-cover-placeholder {
  text-align: center;
  color: #bbb;
}
.pack-cover-placeholder span {
  font-size: 28px;
  font-weight: 600;
}
.pack-meta {
  flex: 1;
  min-width: 0;
}
.pack-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}
.pack-title-row strong {
  font-size: 15px;
}
.pack-desc {
  font-size: 13px;
  color: #888;
  margin-bottom: 2px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.pack-count {
  font-size: 12px;
  color: #aaa;
}
.pack-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  flex-shrink: 0;
}
.pack-expand-icon {
  flex-shrink: 0;
  width: 24px;
  text-align: center;
  color: #bbb;
  font-size: 12px;
}
.pack-expand-icon span {
  display: inline-block;
  transition: transform 0.2s;
}
.pack-expand-icon span.rotated {
  transform: rotate(180deg);
}
.pack-sticker-panel {
  padding: 16px 20px 20px;
  background: #fafbfc;
  border-top: 1px solid #f0f0f0;
}
.sticker-panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}
.sticker-panel-header h3 {
  font-size: 14px;
  font-weight: 600;
}
.sticker-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 12px;
}
.sticker-card {
  background: #fff;
  border: 1px solid #e8e8e8;
  border-radius: 10px;
  overflow: hidden;
  transition: box-shadow 0.15s;
}
.sticker-card:hover {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}
.sticker-preview {
  width: 100%;
  height: 120px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f9f9f9;
  overflow: hidden;
}
.sticker-preview img {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
}
.sticker-placeholder {
  text-align: center;
  color: #ccc;
}
.sticker-placeholder span {
  font-size: 36px;
  display: block;
}
.sticker-placeholder p {
  font-size: 11px;
  margin-top: 2px;
}
.sticker-info {
  padding: 8px 12px 4px;
}
.sticker-name-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 2px;
}
.sticker-code {
  font-size: 11px;
  color: #aaa;
  font-family: monospace;
}
.sticker-size {
  font-size: 11px;
  color: #bbb;
}
.sticker-actions {
  padding: 6px 12px 10px;
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}
.sticker-empty {
  grid-column: 1 / -1;
  text-align: center;
  padding: 32px 0;
  color: #999;
  font-size: 13px;
}
.pack-empty {
  text-align: center;
  padding: 48px 0;
  color: #999;
}
.pack-expand-enter-active,
.pack-expand-leave-active {
  transition: all 0.2s ease;
  overflow: hidden;
}
.pack-expand-enter-from,
.pack-expand-leave-to {
  opacity: 0;
  max-height: 0;
  padding-top: 0;
  padding-bottom: 0;
}
.pack-expand-enter-to,
.pack-expand-leave-from {
  opacity: 1;
  max-height: 2000px;
}
</style>
