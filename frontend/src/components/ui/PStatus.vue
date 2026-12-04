<script setup lang="ts">
withDefaults(
  defineProps<{ variant?: 'neutral' | 'success' | 'warning' | 'error' | 'info'; label: string }>(),
  { variant: 'neutral' },
)
</script>

<template>
  <span class="p-status">
    <span class="p-status__dot" :class="`p-status__dot--${variant}`"></span>
    <span class="p-status__label">{{ label }}</span>
  </span>
</template>

<style scoped>
.p-status { display: inline-flex; align-items: center; gap: 6px; font-size: 13px; color: var(--color-text-secondary); }
.p-status__dot { width: 7px; height: 7px; border-radius: 50%; flex-shrink: 0; }
.p-status__dot--neutral { background: var(--color-text-muted); }
.p-status__dot--success { background: var(--color-success-500); }
.p-status__dot--warning { background: var(--color-warning-500); }
.p-status__dot--error { background: var(--color-error-500); }
.p-status__dot--info { background: var(--color-info-500); }
</style>
