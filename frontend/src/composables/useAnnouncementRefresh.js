import { onUnmounted, ref } from 'vue'
import { getActiveAnnouncement } from '../api/announcements'

export function useAnnouncementRefresh({ isLoggedIn, userId } = {}) {
  const visibleAnnouncement = ref(null)
  let timer = null
  let refreshGeneration = 0
  let inFlightGeneration = null

  function getReadKey(announcement) {
    const userKey = userId.value || 'guest'
    const version = announcement.updatedAt || announcement.createdAt || 'initial'
    return `yunxi_announcement_read_${userKey}_${announcement.id}_${version}`
  }

  async function loadAnnouncement() {
    const generation = refreshGeneration
    if (!isLoggedIn.value) { visibleAnnouncement.value = null; return }
    if (inFlightGeneration === generation) return
    inFlightGeneration = generation
    try {
      const response = await getActiveAnnouncement()
      if (generation !== refreshGeneration || !isLoggedIn.value) return
      const announcement = response.data
      if (!announcement) { visibleAnnouncement.value = null; return }
      const readKey = getReadKey(announcement)
      visibleAnnouncement.value = localStorage.getItem(readKey) === '1' ? null : announcement
    } catch (error) {
      if (generation === refreshGeneration && isLoggedIn.value) visibleAnnouncement.value = null
    } finally {
      if (inFlightGeneration === generation) inFlightGeneration = null
    }
  }

  function startRefresh() {
    stopRefresh()
    if (!isLoggedIn.value) {
      visibleAnnouncement.value = null
      return
    }
    loadAnnouncement()
    timer = window.setInterval(loadAnnouncement, 30000)
  }

  function stopRefresh() {
    if (timer) { window.clearInterval(timer); timer = null }
    refreshGeneration += 1
  }

  function closeAnnouncement() {
    if (visibleAnnouncement.value) {
      localStorage.setItem(getReadKey(visibleAnnouncement.value), '1')
    }
    visibleAnnouncement.value = null
  }

  onUnmounted(stopRefresh)

  return { visibleAnnouncement, loadAnnouncement, startRefresh, stopRefresh, closeAnnouncement }
}
