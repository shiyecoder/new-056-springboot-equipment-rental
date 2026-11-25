<template>
  <svg class="app-icon" :style="{ width: size + 'px', height: size + 'px' }">
    <use :href="`/icons.svg#${name}`" />
  </svg>
</template>

<script setup>
// 图标统一走 design/icons.svg 雪碧图，颜色继承 currentColor
defineProps({
  name: { type: String, required: true },
  size: { type: Number, default: 16 }
})
</script>

<style scoped>
.app-icon { flex: 0 0 auto; vertical-align: -3px; }
</style>
