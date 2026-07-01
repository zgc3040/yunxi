import { computed, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createCustomRole,
  deleteCustomRole,
  fetchRoleDetail,
  fetchRoles,
  fetchUserRoleConfig,
  saveUserRoleConfig,
  updateCustomRole,
} from '../api/roles'
import { resolveApiError } from '../api/http'
import { useCachedFetch } from './useCachedFetch'

export function useRoleWorkspace({ isLoggedIn, goLogin, onBind }) {
  const rolesCache = useCachedFetch({
    key: 'yunxi_roles',
    fetcher: fetchRoles,
    ttl: 30 * 60 * 1000,
  })
  const roles = rolesCache.data  // ref, 共享同一引用
  const selectedRole = ref(null)
  const loadingRoles = ref(false)
  const detailVisible = ref(false)
  const customDialogVisible = ref(false)
  const savingCustomRole = ref(false)
  const editingCustomRoleId = ref(null)
  const roleCategory = ref('platform')
  const customRoleForm = ref(createEmptyCustomRole())
  const editMode = ref(false)
  const savingRoleEdit = ref(false)

  let detailGeneration = 0
  let editGeneration = 0

  const platformRoles = computed(() => (roles.value || []).filter((role) => !role.ownedByCurrentUser))
  const myRoles = computed(() => (roles.value || []).filter((role) => role.ownedByCurrentUser))
  const roleProfile = computed(() => resolveRoleProfile(selectedRole.value))

  async function loadRoles() {
    if (rolesCache.data.value && rolesCache.data.value.length) {
      // 有缓存，先用缓存，后台静默刷新
      rolesCache.load()
      return
    }
    // 无缓存，显示 loading
    loadingRoles.value = true
    try {
      await rolesCache.load()
    } catch (error) {
      ElMessage.error(resolveApiError(error, '角色加载失败'))
    } finally {
      loadingRoles.value = false
    }
  }

  async function openRole(role) {
    const generation = ++detailGeneration
    try {
      const response = await fetchRoleDetail(role.roleKey)
      if (generation !== detailGeneration) return
      selectedRole.value = { ...role, ...response.data }
      // 如果是平台角色，加载用户的自定义配置
      await mergeUserRoleConfig(selectedRole.value, generation, 'detail')
      editMode.value = false
      detailVisible.value = true
    } catch (error) {
      if (generation !== detailGeneration) return
      ElMessage.error(resolveApiError(error, '角色详情加载失败'))
    }
  }

  async function openEditRole(role) {
    if (!isLoggedIn.value) { goLogin(); return }
    const generation = ++editGeneration
    try {
      const response = await fetchRoleDetail(role.roleKey)
      if (generation !== editGeneration) return
      selectedRole.value = { ...role, ...response.data }
      // 如果是平台角色，加载用户的自定义配置
      await mergeUserRoleConfig(selectedRole.value, generation, 'edit')
      editMode.value = true
      detailVisible.value = true
    } catch (error) {
      if (generation !== editGeneration) return
      ElMessage.error(resolveApiError(error, '角色详情加载失败'))
    }
  }

  // 加载平台角色的用户自定义配置并合并到 selectedRole
  async function mergeUserRoleConfig(role, generation, source) {
    if (role?.ownedByCurrentUser) return
    try {
      const res = await fetchUserRoleConfig(role.roleKey)
      // 只检查对应调用来源的计数器，防止跨类型竞态
      const counter = source === 'edit' ? editGeneration : detailGeneration
      if (generation !== counter) return
      const config = res.data
      if (config?.hasCustomConfig && config.customCharacterConfig) {
        let charConfig = {}
        try { charConfig = JSON.parse(config.customCharacterConfig) } catch {}
        // 用用户的自定义值覆盖
        for (const key of Object.keys(charConfig)) {
          if (charConfig[key]) role[key] = charConfig[key]
        }
      }
    } catch { /* no user config */ }
  }

  async function saveRoleEdit(editedFields) {
    if (!isLoggedIn.value) { goLogin(); return }
    savingRoleEdit.value = true
    try {
      if (selectedRole.value?.ownedByCurrentUser) {
        await updateCustomRole(selectedRole.value.roleKey, editedFields)
      } else {
        // Platform role — save as user-level custom config
        let existing = null
        try {
          const res = await fetchUserRoleConfig(selectedRole.value.roleKey)
          existing = res.data
        } catch { /* no existing config */ }

        let charConfig = {}
        if (existing?.customCharacterConfig) {
          try { charConfig = JSON.parse(existing.customCharacterConfig) } catch {}
        }
        charConfig = { ...charConfig, ...editedFields }
        await saveUserRoleConfig(selectedRole.value.roleKey, {
          customSystemPrompt: existing?.customSystemPrompt || '',
          customCharacterConfig: JSON.stringify(charConfig),
        })
      }
      ElMessage.success('保存成功')
      // 更新 selectedRole，这样回到查看模式时显示新值
      if (selectedRole.value) {
        Object.assign(selectedRole.value, editedFields)
      }
      editMode.value = false
      rolesCache.invalidate()
      await loadRoles()
    } catch (error) {
      handleAuditError(error, '保存失败')
    } finally {
      savingRoleEdit.value = false
    }
  }

  function cancelRoleEdit() {
    editMode.value = false
  }

  function handleBindFromDetail(role) {
    detailVisible.value = false
    onBind(role)
  }

  function openCreateCustomRole() {
    if (!isLoggedIn.value) { goLogin(); return }
    editingCustomRoleId.value = null
    customRoleForm.value = createEmptyCustomRole()
    customDialogVisible.value = true
  }

  function openEditCustomRole(role) {
    if (!isLoggedIn.value) { goLogin(); return }
    editingCustomRoleId.value = role.roleKey
    customRoleForm.value = {
      name: role.name || '',
      avatarUrl: role.avatarUrl || '',
      description: role.description || '',
      tags: Array.isArray(role.tags) ? role.tags.join(', ') : (role.tags || ''),
      personality: role.personality || '',
      background: role.background || '',
      relationship: role.relationship || '',
      speakingStyle: role.speakingStyle || '',
      boundaries: role.boundaries || '',
      activeMessageEnabled: role.activeMessageEnabled || false,
    }
    customDialogVisible.value = true
  }

  async function saveCustomRole() {
    if (!isLoggedIn.value) { goLogin(); return }
    savingCustomRole.value = true
    try {
      if (editingCustomRoleId.value) {
        await updateCustomRole(editingCustomRoleId.value, customRoleForm.value)
        ElMessage.success('角色已更新')
      } else {
        await createCustomRole(customRoleForm.value)
        ElMessage.success('角色已创建')
      }
      customDialogVisible.value = false
      await loadRoles()
    } catch (error) {
      handleAuditError(error, '保存失败')
    } finally {
      savingCustomRole.value = false
    }
  }

  async function removeCustomRole(role) {
    if (!isLoggedIn.value) { goLogin(); return }
    try {
      await ElMessageBox.confirm(`确认删除「${role.name}」吗？`, '删除角色', {
        confirmButtonText: '删除', cancelButtonText: '取消',
        confirmButtonClass: 'role-delete-confirm-btn',
        customClass: 'role-delete-confirm-box',
        width: 'min(460px, 92vw)',
        showClose: false,
      })
      await deleteCustomRole(role.roleKey)
      ElMessage.success('角色已删除')
      await loadRoles()
    } catch (error) {
      if (error !== 'cancel') ElMessage.error(resolveApiError(error, '删除失败'))
    }
  }

  return {
    roles, selectedRole, loadingRoles, detailVisible, customDialogVisible, savingCustomRole,
    editingCustomRoleId, roleCategory, customRoleForm, platformRoles, myRoles, roleProfile,
    editMode, savingRoleEdit,
    loadRoles, openRole, openEditRole, saveRoleEdit, cancelRoleEdit,
    handleBindFromDetail, openCreateCustomRole, openEditCustomRole,
    saveCustomRole, removeCustomRole,
  }
}

function handleAuditError(error, fallback) {
  const data = error?.response?.data
  if (data?.code === 40030) {
    ElMessageBox.alert(data.message || '角色内容包含违规信息，请修改后重试', '内容审核未通过', {
      confirmButtonText: '我知道了', type: 'warning',
    })
  } else {
    ElMessage.error(resolveApiError(error, fallback))
  }
}

function resolveRoleProfile(role) {
  return [
    { label: '卡片简介', value: role?.description || '这个角色还没有填写卡片简介。' },
    { label: '默认名字或昵称', value: role?.name || '未命名角色' },
    { label: '人设', value: role?.personality || role?.description || '暂未填写人设。' },
    { label: '背景', value: role?.background || '暂未填写背景。' },
    { label: '说话风格', value: role?.speakingStyle || '自然、简洁、真诚。' },
    { label: '记忆', value: role?.relationship || '暂未填写长期记忆。' },
  ]
}

function createEmptyCustomRole() {
  return {
    name: '', avatarUrl: '', description: '', tags: '', personality: '', background: '',
    relationship: '', speakingStyle: '', boundaries: '', activeMessageEnabled: false,
  }
}
