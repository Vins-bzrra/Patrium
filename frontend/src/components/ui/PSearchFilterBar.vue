<script setup lang="ts">
withDefaults(defineProps<{ modelValue: string; placeholder?: string }>(), { placeholder: 'Buscar...' })
defineEmits<{ 'update:modelValue': [value: string] }>()
</script>

<template>
  <div class="p-search-bar">
    <svg class="p-search-bar__icon" viewBox="0 0 16 16" fill="none">
      <circle cx="7" cy="7" r="5" stroke="currentColor" stroke-width="1.4" />
      <path d="M11 11 14.5 14.5" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" />
    </svg>
    <input
      class="p-search-bar__input"
      :placeholder="placeholder"
      :value="modelValue"
      @input="$emit('update:modelValue', ($event.target as HTMLInputElement).value)"
    />
    <div v-if="$slots.filters" class="p-search-bar__filters"><slot name="filters" /></div>
  </div>
</template>

<style scoped>
.p-search-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  background: var(--color-surface);
  border: 1px solid var(--color-border-strong);
  border-radius: var(--radius-sm);
  padding: 6px 10px;
}
.p-search-bar:focus-within {
  border-color: var(--color-primary-500);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--color-primary-500) 18%, transparent);
}
.p-search-bar__icon { width: 14px; height: 14px; color: var(--color-text-muted); flex-shrink: 0; }
.p-search-bar__input { flex: 1; border: none; outline: none; background: none; font-size: 13.5px; color: var(--color-text-primary); font-family: var(--font-sans); }
.p-search-bar__input::placeholder { color: var(--color-text-muted); }
.p-search-bar__filters { display: flex; gap: 6px; padding-left: 8px; border-left: 1px solid var(--color-border); }
</style>
