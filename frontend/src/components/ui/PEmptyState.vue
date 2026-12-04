<script setup lang="ts">
defineProps<{ title: string; description?: string }>()
</script>

<template>
  <div class="p-empty">
    <div class="p-empty__icon"><slot name="icon">
      <svg viewBox="0 0 32 32" fill="none"><rect x="5" y="9" width="22" height="16" rx="2" stroke="currentColor" stroke-width="1.4" /><path d="M5 14h22" stroke="currentColor" stroke-width="1.4" /></svg>
    </slot></div>
    <h4 class="p-empty__title">{{ title }}</h4>
    <p v-if="description" class="p-empty__desc">{{ description }}</p>
    <div v-if="$slots.action" class="p-empty__action"><slot name="action" /></div>
  </div>
</template>

<style scoped>
.p-empty { display: flex; flex-direction: column; align-items: center; text-align: center; padding: 48px 20px; gap: 6px; }
.p-empty__icon { color: var(--color-text-muted); width: 32px; height: 32px; margin-bottom: 6px; }
.p-empty__icon svg { width: 100%; height: 100%; }
.p-empty__title { margin: 0; font-size: 14.5px; color: var(--color-text-primary); }
.p-empty__desc { margin: 0; font-size: 13px; color: var(--color-text-muted); max-width: 320px; }
.p-empty__action { margin-top: 10px; }
</style>
