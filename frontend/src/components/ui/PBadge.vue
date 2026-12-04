<script setup lang="ts">
withDefaults(
  defineProps<{ variant?: 'neutral' | 'primary' | 'success' | 'warning' | 'error' | 'info' }>(),
  { variant: 'neutral' },
)
</script>

<template>
  <span class="p-badge" :class="`p-badge--${variant}`"><slot /></span>
</template>

<style scoped>
.p-badge {
  display: inline-flex;
  align-items: center;
  font-size: 11.5px;
  font-weight: 500;
  line-height: 1;
  padding: 3px 7px;
  border-radius: var(--radius-sm);
  border: 1px solid transparent;
  white-space: nowrap;
}
.p-badge--neutral { background: var(--color-background); color: var(--color-text-secondary); border-color: var(--color-border); }
.p-badge--primary { background: var(--color-primary-50); color: var(--color-primary-700); border-color: var(--color-primary-200); }
.p-badge--success { background: var(--color-success-bg); color: var(--color-success-600); border-color: var(--color-success-border); }
.p-badge--warning { background: var(--color-warning-bg); color: var(--color-warning-600); border-color: var(--color-warning-border); }
.p-badge--error { background: var(--color-error-bg); color: var(--color-error-600); border-color: var(--color-error-border); }
.p-badge--info { background: var(--color-info-bg); color: var(--color-info-600); border-color: var(--color-info-border); }

:global(.dark) .p-badge--primary { background: var(--color-primary-900); color: var(--color-primary-200); border-color: var(--color-primary-700); }
</style>
