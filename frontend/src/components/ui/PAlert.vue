<script setup lang="ts">
withDefaults(
  defineProps<{ variant?: 'neutral' | 'success' | 'warning' | 'error' | 'info'; title?: string; closable?: boolean }>(),
  { variant: 'neutral', closable: false },
)
defineEmits<{ close: [] }>()
</script>

<template>
  <div class="p-alert" :class="`p-alert--${variant}`">
    <div class="p-alert__content">
      <strong v-if="title" class="p-alert__title">{{ title }}</strong>
      <div class="p-alert__body"><slot /></div>
    </div>
    <button v-if="closable" class="p-alert__close" aria-label="Fechar" @click="$emit('close')">
      <svg viewBox="0 0 12 12" fill="none"><path d="M2.5 2.5 9.5 9.5M9.5 2.5 2.5 9.5" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" /></svg>
    </button>
  </div>
</template>

<style scoped>
.p-alert {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 10px 12px;
  border-radius: var(--radius-md);
  border: 1px solid;
  font-size: 13px;
  line-height: 1.45;
}
.p-alert__content { flex: 1; display: flex; flex-direction: column; gap: 2px; }
.p-alert__title { font-size: 13.5px; font-weight: 600; }
.p-alert__close { background: none; border: none; cursor: pointer; color: inherit; opacity: 0.6; padding: 2px; }
.p-alert__close:hover { opacity: 1; }
.p-alert__close svg { width: 11px; height: 11px; }

.p-alert--neutral { background: var(--color-background); border-color: var(--color-border); color: var(--color-text-primary); }
.p-alert--success { background: var(--color-success-bg); border-color: var(--color-success-border); color: var(--color-success-600); }
.p-alert--warning { background: var(--color-warning-bg); border-color: var(--color-warning-border); color: var(--color-warning-600); }
.p-alert--error { background: var(--color-error-bg); border-color: var(--color-error-border); color: var(--color-error-600); }
.p-alert--info { background: var(--color-info-bg); border-color: var(--color-info-border); color: var(--color-info-600); }
</style>
