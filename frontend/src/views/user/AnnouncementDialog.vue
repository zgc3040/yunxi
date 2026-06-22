<script setup>
import '../../css/announcement.css'

defineProps({
  announcement: { type: Object, required: true },
})

defineEmits(['close'])

function formatAnnouncementDate(announcement) {
  const value = announcement?.updatedAt || announcement?.createdAt || ''
  if (!value) {
    return ''
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return ''
  }
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}/${month}/${day}`
}
</script>

<template>
  <div class="announcement-mask" @click.self="$emit('close')">
    <section
      class="announcement-dialog"
      role="dialog"
      aria-modal="true"
      aria-labelledby="announcement-title"
    >
      <h2 id="announcement-title">{{ announcement.title }}</h2>
      <p class="announcement-time">发布时间：{{ formatAnnouncementDate(announcement) }}</p>
      <article>{{ announcement.content }}</article>
      <button type="button" @click="$emit('close')">我知道了</button>
    </section>
  </div>
</template>
