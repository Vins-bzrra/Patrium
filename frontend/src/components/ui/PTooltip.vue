<script setup lang="ts">
withDefaults(defineProps<{ text: string; placement?: 'top' | 'bottom' }>(), { placement: 'top' })
</script>

<template>
  <span class="p-tooltip">
    <slot />
    <span class="p-tooltip__bubble" :class="`p-tooltip__bubble--${placement}`">{{ text }}</span>
  </span>
</template>

<style scoped>
.p-tooltip { position: relative; display: inline-flex; }
.p-tooltip__bubble {
  position: absolute;
  left: 50%;
  transform: translateX(-50%) translateY(4px);
  background: var(--color-secondary-900);
  color: #f2f0ed;
  font-size: 12px;
  line-height: 1.3;
  padding: 5px 8px;
  border-radius: var(--radius-xs);
  white-space: nowrap;
  opacity: 0;
  pointer-events: none;
  transition: opacity 0.12s ease, transform 0.12s ease;
  z-index: 30;
  box-shadow: var(--shadow-md);
}
.p-tooltip__bubble--top { bottom: calc(100% + 6px); }
.p-tooltip__bubble--bottom { top: calc(100% + 6px); }
.p-tooltip:hover .p-tooltip__bubble,
.p-tooltip:focus-within .p-tooltip__bubble {
  opacity: 1;
  transform: translateX(-50%) translateY(0);
}
</style>
