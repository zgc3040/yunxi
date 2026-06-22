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
} from '../../api/stickers'

const emit = defineEmits(['back'])

// All packs (system + custom)
const allPacks = ref([])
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

// ─── Load ─────────────────────────────────────────────────────

async function loadAll() {
  loading.value = true
  try {
    const [sysRes, myRes] = await Promise.all([
      fetchVisibleStickerPacks(),
      fetchMyPack().catch(() => ({ data: null })),
    ])
    // System packs
    const sysPacks = (sysRes.data || []).map(p => ({ ...p, isCustom: false }))
    // Custom pack
    if (myRes.data) {
      myPack.value = myRes.data.pack
      myStickers.value = myRes.data.stickers || []
      activePackId.value = myRes.data.activePackId
    }
    allPacks.value = sysPacks
  } catch {
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

// ─── Select a pack ────────────────────────────────────────────

async function selectPack(pack) {
  const newId = activePackId.value === pack.id ? null : pack.id
  try {
    await setActiveStickerPack(newId)
    activePackId.value = newId
    ElMessage.success(newId ? `已选择「${pack.name}」` : '已取消选择')
  } catch {
    ElMessage.error('设置失败')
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
  } catch {
    ElMessage.error('加载失败')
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
  uploading.value = true
  try {
    await uploadUserSticker(myPack.value.id, rawFile)
    ElMessage.success('上传成功')
    const res = await fetchMyPack()
    myPack.value = res.data.pack
    myStickers.value = res.data.stickers || []
    if (expandedPackId.value === myPack.value.id) {
      expandedStickers.value = myStickers.value
    }
  } catch {
    ElMessage.error('上传失败')
  } finally {
    uploading.value = false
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
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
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
        <div v-if="!allPacks.length && !loading" class="sb-empty">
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
                <span>{{ s.displayName }}</span>
                <button class="sb-x" type="button" @click.stop="removeSticker(s)">×</button>
              </div>
            </div>
          </div>
        </Transition>
      </div>
    </section>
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
</style>