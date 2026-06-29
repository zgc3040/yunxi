<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  fetchVisibleStickerPacks,
  fetchStickersInPack,
  getPublicStickerPackCoverUrl,
  getPublicStickerImageUrl,
  fetchMyPack,
  uploadUserSticker,
  deleteUserSticker,
  setActiveStickerPack,
  getUserStickerImageUrl,
  renameUserSticker,
} from '../../api/stickers'
import { useCachedFetch } from '../../composables/useCachedFetch'
import { resolveApiError } from '../../api/http'

const emit = defineEmits(['back'])

// All packs (system + custom)
const packsCache = useCachedFetch({ key: 'yunxi_sticker_packs', fetcher: fetchVisibleStickerPacks, ttl: 60 * 60 * 1000 })
const allPacks = packsCache.data
const loading = ref(false)

// Selected pack
const activePackId = ref(null)
const expandedPackId = ref(null)
const expandedStickers = ref([])
const expandedLoading = ref(false)

// Custom pack
const myPack = ref(null)
const myStickers = ref([])
const uploading = ref(false)

// Preview dialog
const previewVisible = ref(false)
const previewFile = ref(null)
const previewUrl = ref('')
const previewName = ref('')
const presetTags = ['开心', '难过', '害羞', '拥抱', '生气', '撒娇', '委屈', '心动', '晚安', '想你']

// Rename
const renamingId = ref(null)
const renamingValue = ref('')

// ─── Load ─────────────────────────────────────────────────────

async function loadAll() {
  // System packs from cache
  if (packsCache.data.value && packsCache.data.value.length) {
    packsCache.load()
  } else {
    loading.value = true
    await packsCache.load()
    loading.value = false
  }
  // Map isCustom flag
  allPacks.value = (allPacks.value || []).map(p => ({ ...p, isCustom: false }))
  // My pack always fresh
  try {
    const myRes = await fetchMyPack().catch(() => ({ data: null }))
    if (myRes.data) {
      myPack.value = myRes.data.pack
      myStickers.value = myRes.data.stickers || []
      activePackId.value = myRes.data.activePackId
    }
  } catch (error) {
    ElMessage.error(resolveApiError(error, '加载失败'))
  }
}

// ─── Select a pack ────────────────────────────────────────────

async function selectPack(pack) {
  const newId = activePackId.value === pack.id ? null : pack.id
  try {
    await setActiveStickerPack(newId)
    activePackId.value = newId
    ElMessage.success(newId ? `已选择「${pack.name}」` : '已取消选择')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '设置失败'))
  }
}

async function expandPack(pack) {
  if (expandedPackId.value === pack.id) {
    expandedPackId.value = null
    expandedStickers.value = []
    return
  }
  expandedPackId.value = pack.id
  expandedLoading.value = true
  try {
    if (pack.isCustom) {
      expandedStickers.value = myStickers.value
    } else {
      const res = await fetchStickersInPack(pack.id)
      expandedStickers.value = res.data || []
    }
  } catch (error) {
    ElMessage.error(resolveApiError(error, '加载失败'))
  } finally {
    expandedLoading.value = false
  }
}

// ─── Upload sticker ───────────────────────────────────────────

async function doUpload(rawFile) {
  if (!myPack.value) return
  if (rawFile.size > 5 * 1024 * 1024) {
    ElMessage.warning('图片不能超过 5MB')
    return
  }
  previewFile.value = rawFile
  previewUrl.value = URL.createObjectURL(rawFile)
  previewName.value = ''
  previewVisible.value = true
}

function selectPreset(tag) {
  previewName.value = tag
}

async function confirmUpload() {
  if (!previewName.value.trim()) {
    ElMessage.warning('请输入表情名称')
    return
  }
  uploading.value = true
  try {
    await uploadUserSticker(myPack.value.id, previewFile.value, previewName.value.trim())
    ElMessage.success('上传成功')
    previewVisible.value = false
    previewFile.value = null
    previewUrl.value = ''
    previewName.value = ''
    const res = await fetchMyPack()
    myPack.value = res.data.pack
    myStickers.value = res.data.stickers || []
    if (expandedPackId.value === myPack.value.id) {
      expandedStickers.value = myStickers.value
    }
  } catch (error) {
    ElMessage.error(resolveApiError(error, '上传失败'))
  } finally {
    uploading.value = false
  }
}

function closePreview() {
  previewVisible.value = false
  if (previewUrl.value) URL.revokeObjectURL(previewUrl.value)
  previewFile.value = null
  previewUrl.value = ''
  previewName.value = ''
}

// ─── Rename sticker ─────────────────────────────────────────

function startRename(item) {
  renamingId.value = item.id
  renamingValue.value = item.displayName || ''
}

async function confirmRename(item) {
  const name = renamingValue.value.trim()
  if (!name) { renamingId.value = null; return }
  if (name === item.displayName) { renamingId.value = null; return }
  try {
    await renameUserSticker(item.id, name)
    // 用 splice 替换触发响应式更新
    const idx = myStickers.value.findIndex(s => s.id === item.id)
    if (idx !== -1) myStickers.value.splice(idx, 1, { ...item, displayName: name })
    ElMessage.success('已重命名')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '重命名失败'))
  } finally {
    renamingId.value = null
  }
}

// ─── Delete sticker ───────────────────────────────────────────

async function removeSticker(item) {
  try {
    await ElMessageBox.confirm(`确认删除「${item.displayName}」吗？`, '删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
      appendTo: 'body',
    })
    await deleteUserSticker(item.id)
    ElMessage.success('已删除')
    const res = await fetchMyPack()
    myStickers.value = res.data.stickers || []
    if (expandedPackId.value === myPack.value.id) {
      expandedStickers.value = myStickers.value
    }
  } catch (error) {
    if (error !== 'cancel') ElMessage.error(resolveApiError(error, '删除失败'))
  }
}

function packCoverUrl(id) {
  return `/api/public/stickers/packs/${id}/cover`
}

function stickerImageUrl(pack, sticker) {
  return pack.isCustom ? getUserStickerImageUrl(sticker.id) : getPublicStickerImageUrl(sticker.id)
}

onMounted(() => {
  loadAll()
})
</script>

<template>
  <section class="sb">
    <!-- Header -->
    <header class="sb-hd">
      <button class="sb-back" type="button" @click="emit('back')">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M15 18l-6-6 6-6"/></svg>
      </button>
      <div>
        <p class="sb-eyebrow">Stickers</p>
        <h2>表情包设置</h2>
      </div>
    </header>

    <!-- ═══ System Packs ═══ -->
    <section class="sb-sec">
      <div class="sb-sec-hd">
        <h3>系统表情包</h3>
      </div>

      <div class="sb-pack-list">
        <div v-if="!(allPacks && allPacks.length) && !loading" class="sb-empty">
          <p>暂无系统表情包</p>
        </div>

        <div
          v-for="pack in allPacks"
          :key="pack.id"
          class="sb-pack-card"
          :class="{ selected: activePackId === pack.id }"
          @click="selectPack(pack)"
        >
          <div class="sb-pack-row">
            <!-- Radio -->
            <div class="sb-radio" :class="{ on: activePackId === pack.id }">
              <svg v-if="activePackId === pack.id" viewBox="0 0 24 24" fill="currentColor"><circle cx="12" cy="12" r="8"/></svg>
            </div>
            <!-- Cover -->
            <div class="sb-cover sb-cover-sm">
              <img v-if="pack.hasCover" :src="packCoverUrl(pack.id)" :alt="pack.name" />
              <div v-else class="sb-cover-ph-sm">{{ pack.name?.charAt(0) || '?' }}</div>
            </div>
            <!-- Meta -->
            <div class="sb-meta">
              <strong>{{ pack.name }}</strong>
              <span>{{ pack.stickerCount }} 个表情</span>
            </div>
            <!-- Chevron -->
            <svg
              class="sb-ch"
              :class="{ open: expandedPackId === pack.id }"
              viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
              @click.stop="expandPack(pack)"
            ><path d="M6 9l6 6 6-6"/></svg>
          </div>

          <!-- Expanded stickers -->
          <Transition name="sb-slide">
            <div v-if="expandedPackId === pack.id" class="sb-pack-expand">
              <div class="sb-grid">
                <div v-for="s in expandedStickers" :key="s.id" class="sb-sticker sb-sticker-ro">
                  <img :src="stickerImageUrl(pack, s)" :alt="s.displayName" loading="lazy" />
                  <span>{{ s.displayName }}</span>
                </div>
                <div v-if="!expandedStickers.length && !expandedLoading" class="sb-grid-empty">
                  <p>暂无表情包</p>
                </div>
              </div>
            </div>
          </Transition>
        </div>
      </div>
    </section>

    <!-- ═══ Custom Pack ═══ -->
    <section class="sb-sec">
      <div class="sb-sec-hd">
        <h3>自定义表情包</h3>
      </div>

      <div v-if="myPack" class="sb-pack-card" :class="{ selected: activePackId === myPack.id }">
        <div class="sb-pack-row" @click="selectPack({ ...myPack, isCustom: true })">
          <!-- Radio -->
          <div class="sb-radio" :class="{ on: activePackId === myPack.id }">
            <svg v-if="activePackId === myPack.id" viewBox="0 0 24 24" fill="currentColor"><circle cx="12" cy="12" r="8"/></svg>
          </div>
          <!-- Meta -->
          <div class="sb-meta">
            <strong>{{ myPack.name }}</strong>
            <span>{{ myStickers.length }} 个表情</span>
          </div>
          <!-- Chevron -->
          <svg
            class="sb-ch"
            :class="{ open: expandedPackId === myPack.id }"
            viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
            @click.stop="expandPack({ ...myPack, isCustom: true })"
          ><path d="M6 9l6 6 6-6"/></svg>
        </div>

        <!-- Expanded stickers with upload & delete -->
        <Transition name="sb-slide">
          <div v-if="expandedPackId === myPack.id" class="sb-pack-expand">
            <div class="sb-upload-bar">
              <el-upload
                :show-file-list="false"
                accept="image/*"
                :before-upload="(f) => { doUpload(f); return false }"
              >
                <button class="sb-add" type="button" :disabled="uploading">
                  {{ uploading ? '上传中...' : '+ 添加表情' }}
                </button>
              </el-upload>
            </div>
            <div class="sb-grid">
              <div v-if="!myStickers.length" class="sb-grid-empty">
                <p>还没有表情包，点击「+ 添加表情」上传吧</p>
              </div>
              <div v-for="s in myStickers" :key="s.id" class="sb-sticker">
                <img :src="getUserStickerImageUrl(s.id)" :alt="s.displayName" loading="lazy" />
                <span v-if="renamingId !== s.id" class="sb-sticker-name" @dblclick="startRename(s)">
                  {{ s.displayName }}
                  <svg class="sb-edit-icon" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.5" @click.stop="startRename(s)"><path d="M11.5 2.5l2 2-8 8H3.5v-2l8-8z"/></svg>
                </span>
                <input
                  v-else
                  v-model="renamingValue"
                  class="sb-rename-input"
                  maxlength="10"
                  autofocus
                  @blur="confirmRename(s)"
                  @keyup.enter="confirmRename(s)"
                  @keyup.escape="renamingId = null"
                />
                <button class="sb-x" type="button" @click.stop="removeSticker(s)">×</button>
              </div>
            </div>
          </div>
        </Transition>
      </div>
    </section>

    <!-- ═══ Upload Preview Dialog ═══ -->
    <Teleport to="body">
      <Transition name="sb-fade">
        <div v-if="previewVisible" class="sb-overlay" @click.self="closePreview">
          <div class="sb-preview-dialog">
            <h3>添加表情</h3>
            <div class="sb-preview-img">
              <img v-if="previewUrl" :src="previewUrl" alt="预览" />
            </div>
            <div class="sb-preview-field">
              <label>表情名称</label>
              <input
                v-model="previewName"
                class="sb-preview-input"
                maxlength="10"
                placeholder="如：开心、拥抱、害羞"
                @keyup.enter="confirmUpload"
              />
            </div>
            <div class="sb-preview-presets">
              <span
                v-for="tag in presetTags"
                :key="tag"
                class="sb-preset-tag"
                :class="{ active: previewName === tag }"
                @click="selectPreset(tag)"
              >{{ tag }}</span>
            </div>
            <div class="sb-preview-actions">
              <button class="sb-btn-cancel" type="button" @click="closePreview">取消</button>
              <button class="sb-btn-confirm" type="button" :disabled="uploading || !previewName.trim()" @click="confirmUpload">
                {{ uploading ? '上传中...' : '确认上传' }}
              </button>
            </div>
          </div>
        </div>
      </Transition>
    </Teleport>
  </section>
</template>

<style scoped>
/* ─── Root ────────────────────────────────────── */
.sb { padding: 0 0 300px; }

/* ─── Header ─────────────────────────────────── */
.sb-hd {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 0 4px;
}
.sb-back {
  width: 36px; height: 36px;
  border: none; background: none; cursor: pointer;
  display: flex; align-items: center; justify-content: center;
  color: #666; border-radius: 8px; flex-shrink: 0;
}
.sb-back:hover { background: #f0f0f0; }
.sb-back svg { width: 20px; height: 20px; }
.sb-eyebrow {
  font-size: 11px; text-transform: uppercase; letter-spacing: 1px;
  color: #aaa; margin: 0 0 2px;
}
.sb-hd h2 { font-size: 18px; font-weight: 700; margin: 0; }

/* ─── Section ────────────────────────────────── */
.sb-sec { margin-top: 18px; }
.sb-sec-hd {
  display: flex; align-items: center; justify-content: space-between;
  margin-bottom: 8px; gap: 8px;
}
.sb-sec-hd h3 { font-size: 14px; font-weight: 600; margin: 0; }

/* ─── Pack Cards ─────────────────────────────── */
.sb-pack-list { display: flex; flex-direction: column; gap: 6px; }
.sb-pack-card {
  background: #fff; border: 1px solid #eaeaea;
  border-radius: 10px; overflow: visible;
  transition: border-color 0.2s;
  position: relative;
}
.sb-pack-card:hover { border-color: #ddd; }
.sb-pack-card.selected { border-color: #409eff; background: #f0f7ff; }
.sb-pack-row {
  display: flex; align-items: center; gap: 10px; padding: 10px 12px;
  cursor: pointer;
}
.sb-radio {
  width: 20px; height: 20px; border-radius: 50%;
  border: 2px solid #d0d0d0; flex-shrink: 0;
  display: flex; align-items: center; justify-content: center;
  transition: border-color 0.2s;
}
.sb-radio.on { border-color: #409eff; }
.sb-radio svg { width: 12px; height: 12px; color: #409eff; }
.sb-cover { width: 52px; height: 52px; border-radius: 10px; overflow: hidden; flex-shrink: 0; background: #f5f5f5; display: flex; align-items: center; justify-content: center; }
.sb-cover img { width: 100%; height: 100%; object-fit: cover; }
.sb-cover-sm { width: 40px; height: 40px; border-radius: 8px; }
.sb-cover-ph-sm {
  width: 100%; height: 100%;
  display: flex; align-items: center; justify-content: center;
  font-size: 16px; font-weight: 600; color: #ccc;
}
.sb-meta { flex: 1; min-width: 0; }
.sb-meta strong {
  display: block; font-size: 14px; font-weight: 600;
  margin-bottom: 1px; overflow: hidden;
  text-overflow: ellipsis; white-space: nowrap;
}
.sb-meta span { font-size: 11px; color: #999; }
.sb-ch {
  width: 16px; height: 16px; color: #ccc; flex-shrink: 0;
  transition: transform 0.2s;
}
.sb-ch.open { transform: rotate(180deg); }
.sb-pack-expand {
  position: absolute; top: 100%; left: 0; right: 0; z-index: 10;
  padding: 0 12px 12px;
  background: #fff; border: 1px solid #eaeaea;
  border-radius: 0 0 10px 10px;
  box-shadow: 0 4px 12px rgba(0,0,0,0.08);
}

/* ─── Upload bar ─────────────────────────────── */
.sb-upload-bar {
  display: flex; justify-content: flex-end; padding: 8px 0 4px;
}
.sb-add {
  font-size: 12px; padding: 5px 14px;
  border: 1px solid #e0e0e0; border-radius: 6px;
  background: #fff; cursor: pointer; color: #333; white-space: nowrap;
}
.sb-add:hover { background: #f5f5f5; border-color: #409eff; color: #409eff; }
.sb-add:disabled { opacity: 0.5; cursor: not-allowed; }

/* ─── Grid ───────────────────────────────────── */
.sb-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(76px, 1fr));
  gap: 8px;
}
.sb-sticker {
  display: flex; flex-direction: column; align-items: center;
  gap: 4px; padding: 8px 4px;
  background: #fafafa; border-radius: 8px;
  border: 1px solid #f0f0f0; position: relative;
}
.sb-sticker img {
  width: 52px; height: 52px; object-fit: contain; border-radius: 4px;
}
.sb-sticker span {
  font-size: 10px; color: #888; text-align: center;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 68px;
}
.sb-sticker-name {
  display: inline-flex; align-items: center; gap: 2px;
}
.sb-edit-icon {
  width: 10px; height: 10px; color: #bbb; flex-shrink: 0; cursor: pointer;
  opacity: 0; transition: opacity 0.15s;
}
.sb-sticker:hover .sb-edit-icon { opacity: 1; }
.sb-edit-icon:hover { color: #409eff; }
.sb-sticker-ro { cursor: default; }
.sb-x {
  position: absolute; top: 3px; right: 3px;
  width: 18px; height: 18px; border: none;
  background: rgba(0,0,0,0.45); color: #fff; border-radius: 50%;
  font-size: 13px; line-height: 1; cursor: pointer;
  display: none; align-items: center; justify-content: center;
}
.sb-sticker:hover .sb-x { display: flex; }
.sb-grid-empty {
  grid-column: 1 / -1; text-align: center;
  padding: 20px 0; color: #ccc; font-size: 12px;
}
.sb-grid-empty p { margin: 0; }
.sb-empty {
  text-align: center; padding: 20px 0; color: #ccc; font-size: 12px;
}

/* ─── Transition ─────────────────────────────── */
.sb-slide-enter-active, .sb-slide-leave-active {
  transition: all 0.2s ease;
}
.sb-slide-enter-from, .sb-slide-leave-to {
  opacity: 0; transform: translateY(-8px);
}
.sb-slide-enter-to, .sb-slide-leave-from {
  opacity: 1; transform: translateY(0);
}

/* ─── Rename input ───────────────────────────── */
.sb-rename-input {
  width: 62px; font-size: 10px; text-align: center;
  border: 1px solid #409eff; border-radius: 4px;
  padding: 1px 2px; outline: none; background: #fff;
}

/* ─── Preview Dialog ─────────────────────────── */
.sb-overlay {
  position: fixed; inset: 0; z-index: 9999;
  background: rgba(0,0,0,0.45); display: flex;
  align-items: center; justify-content: center;
}
.sb-preview-dialog {
  background: #fff; border-radius: 16px; padding: 24px;
  width: min(360px, 90vw); max-height: 90vh; overflow-y: auto;
  box-shadow: 0 12px 40px rgba(0,0,0,0.15);
}
.sb-preview-dialog h3 {
  margin: 0 0 16px; font-size: 17px; font-weight: 700; text-align: center;
}
.sb-preview-img {
  width: 100%; aspect-ratio: 1; max-height: 200px;
  border-radius: 12px; overflow: hidden; background: #f5f5f5;
  display: flex; align-items: center; justify-content: center;
  margin-bottom: 16px;
}
.sb-preview-img img {
  max-width: 100%; max-height: 100%; object-fit: contain;
}
.sb-preview-field { margin-bottom: 12px; }
.sb-preview-field label {
  display: block; font-size: 13px; font-weight: 600; color: #333; margin-bottom: 6px;
}
.sb-preview-input {
  width: 100%; padding: 10px 12px; border: 1px solid #ddd; border-radius: 10px;
  font-size: 14px; outline: none; box-sizing: border-box; transition: border-color 0.15s;
}
.sb-preview-input:focus { border-color: #409eff; }
.sb-preview-presets {
  display: flex; flex-wrap: wrap; gap: 6px; margin-bottom: 20px;
}
.sb-preset-tag {
  padding: 4px 12px; border-radius: 14px; font-size: 12px;
  background: #f5f5f5; color: #666; cursor: pointer; transition: all 0.15s;
  border: 1px solid transparent;
}
.sb-preset-tag:hover { background: #e8f4ff; color: #409eff; }
.sb-preset-tag.active { background: #409eff; color: #fff; border-color: #409eff; }
.sb-preview-actions {
  display: flex; gap: 10px;
}
.sb-btn-cancel {
  flex: 1; padding: 10px; border: 1px solid #ddd; border-radius: 10px;
  background: #fff; font-size: 14px; cursor: pointer; color: #666;
}
.sb-btn-cancel:hover { background: #f5f5f5; }
.sb-btn-confirm {
  flex: 1; padding: 10px; border: none; border-radius: 10px;
  background: #409eff; color: #fff; font-size: 14px; font-weight: 600; cursor: pointer;
}
.sb-btn-confirm:disabled { opacity: 0.5; cursor: not-allowed; }
.sb-btn-confirm:hover:not(:disabled) { background: #337ecc; }

/* ─── Fade transition ────────────────────────── */
.sb-fade-enter-active, .sb-fade-leave-active { transition: opacity 0.2s; }
.sb-fade-enter-from, .sb-fade-leave-to { opacity: 0; }
</style>