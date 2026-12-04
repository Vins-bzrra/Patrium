<script setup lang="ts">
defineProps<{ modelValue: string; tabs: { label: string; value: string }[] }>()
defineEmits<{ 'update:modelValue': [value: string] }>()
</script>

<template>
  <div class="p-tabs">
    <button
      v-for="tab in tabs"
      :key="tab.value"
      class="p-tabs__item"
      :class="{ 'p-tabs__item--active': modelValue === tab.value }"
      @click="$emit('update:modelValue', tab.value)"
    >
      {{ tab.label }}
    </button>
  </div>
</template>

<style scoped>
.p-tabs { display: flex; gap: 4px; border-bottom: 1px solid var(--color-border); }
.p-tabs__item {
  background: none;
  border: none;
  cursor: pointer;
  padding: 9px 4px;
  margin-right: 16px;
  font-size: 13.5px;
  font-weight: 500;
  color: var(--color-text-muted);
  border-bottom: 2px solid transparent;
  margin-bottom: -1px;
  border-radius: var(--radius-xs) var(--radius-xs) 0 0;
  transition: color 0.12s ease, border-color 0.12s ease;
}
.p-tabs__item:hover { color: var(--color-text-primary); }
.p-tabs__item:focus { outline: none; }
.p-tabs__item:focus-visible { outline: 2px solid var(--color-primary-400); outline-offset: 2px; }
.p-tabs__item--active { color: var(--color-primary-600); border-bottom-color: var(--color-primary-600); }
</style>
