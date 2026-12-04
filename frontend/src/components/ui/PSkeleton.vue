<script setup lang="ts">
withDefaults(
  defineProps<{ width?: string; height?: string; rounded?: boolean }>(),
  { width: '100%', height: '14px', rounded: false },
)
</script>

<template>
  <div class="p-skeleton" :class="{ 'p-skeleton--round': rounded }" :style="{ width, height }"></div>
</template>

<style scoped>
.p-skeleton {
  background: var(--color-border);
  border-radius: var(--radius-xs);
  animation: p-pulse 1.4s ease-in-out infinite;
}
.p-skeleton--round { border-radius: 50%; }
@keyframes p-pulse { 0%, 100% { opacity: 0.5; } 50% { opacity: 1; } }
</style>
