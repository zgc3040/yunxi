import { computed, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createCustomRole,
  deleteCustomRole,
  fetchCustomRoleForEdit,
  fetchRoleDetail,
  fetchRoles,
  updateCustomRole,
} from '../api/roles'
import { resolveApiError } from '../api/http'

export function useRoleWorkspace({ isLoggedIn, goLogin, onBind }) {
  const roles = ref([])
  const selectedRole = ref(null)
  const loadingRoles = ref(false)
  const detailVisible = ref(false)
  const customDialogVisible = ref(false)
  const savingCustomRole = ref(false)
  const editingCustomRoleId = ref(null)
  const roleCategory = ref('platform')
  const customRoleForm = ref(createEmptyCustomRole())

  let detailGeneration = 0
  let editGeneration = 0

  const platformRoles = computed(() => roles.value.filter((role) => !role.ownedByCurrentUser))
  const myRoles = computed(() => roles.value.filter((role) => role.ownedByCurrentUser))
  const roleProfile = computed(() => resolveRoleProfile(selectedRole.value))

  async function loadRoles() {
    loadingRoles.value = true
    try {
      const response = await fetchRoles()
      roles.value = response.data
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
      detailVisible.value = true
    } catch (error) {
      if (generation !== detailGeneration) return
      ElMessage.error(resolveApiError(error, '角色详情加载失败'))
    }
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

  async function openEditCustomRole(role) {
    if (!isLoggedIn.value) { goLogin(); return }
    const generation = ++editGeneration
    try {
      const { data: detail } = await fetchCustomRoleForEdit(role.roleKey)
      if (generation !== editGeneration) return
      editingCustomRoleId.value = role.roleKey
      customRoleForm.value = {
        name: detail.name || '', avatarUrl: detail.avatarUrl || '', description: detail.description || '',
        tags: (detail.tags || []).join(','), personality: detail.personality || '',
        background: detail.background || '', relationship: detail.relationship || '',
        speakingStyle: detail.speakingStyle || '', boundaries: detail.boundaries || '',
        activeMessageEnabled: Boolean(detail.activeMessageEnabled),
      }
      customDialogVisible.value = true
    } catch (error) {
      if (generation !== editGeneration) return
      ElMessage.error(resolveApiError(error, '角色详情加载失败'))
    }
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
    loadRoles, openRole, handleBindFromDetail, openCreateCustomRole, openEditCustomRole,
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
