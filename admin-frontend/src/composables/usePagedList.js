import { reactive, ref } from 'vue'

export function usePagedList({ loadFn, deleteFn, defaultPageSize = 20 } = {}) {
  const loading = ref(false)
  const items = ref([])
  const total = ref(0)
  const selection = ref([])
  const page = reactive({ page: 1, pageSize: defaultPageSize })
  let loadGeneration = 0

  async function load(params = {}) {
    const generation = ++loadGeneration
    loading.value = true
    try {
      const requestParams = { ...page, ...params }
      const response = await loadFn(requestParams)
      if (generation !== loadGeneration) return
      items.value = response.data.items || response.data
      total.value = response.data.total || 0
    } finally {
      if (generation === loadGeneration) loading.value = false
    }
  }

  function handlePageChange(nextPage) {
    page.page = nextPage
    load()
  }

  function handleSelectionChange(rows) {
    selection.value = rows
  }

  async function batchRemove(getIds, successMessage = '删除成功') {
    const ids = selection.value.map(getIds)
    if (!ids.length) return
    if (!deleteFn) return
    await deleteFn(ids)
    await load()
  }

  return {
    loading, items, total, selection, page,
    load, handlePageChange, handleSelectionChange, batchRemove,
  }
}