<template>
  <main class="page" :class="{ 'without-tabbar': !showTabbar }">
    <slot />
  </main>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{
    showTabbar?: boolean;
  }>(),
  {
    showTabbar: true
  }
);
</script>
