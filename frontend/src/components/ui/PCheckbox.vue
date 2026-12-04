<script setup lang="ts">
withDefaults(defineProps<{ modelValue?: boolean; label?: string; disabled?: boolean }>(), { disabled: false })
defineEmits<{ 'update:modelValue': [value: boolean] }>()
</script>

<template>
  <label class="p-checkbox" :class="{ 'p-checkbox--disabled': disabled }">
    <input
      type="checkbox"
      class="p-checkbox__input"
      :checked="modelValue"
      :disabled="disabled"
      @change="$emit('update:modelValue', ($event.target as HTMLInputElement).checked)"
    />
    <span class="p-checkbox__box">
      <svg viewBox="0 0 12 12" fill="none">
        <path d="M2.5 6.2 5 8.7 9.5 3.5" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" />
      </svg>
    </span>
    <span v-if="label" class="p-checkbox__label">{{ label }}</span>
  </label>
</template>

<style scoped>
.p-checkbox { display: inline-flex; align-items: center; gap: 8px; cursor: pointer; }
.p-checkbox--disabled { cursor: not-allowed; opacity: 0.5; }
.p-checkbox__input { position: absolute; opacity: 0; width: 0; height: 0; }
.p-checkbox__box {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 16px;
  height: 16px;
  border-radius: var(--radius-xs);
  border: 1px solid var(--color-border-strong);
  background: var(--color-surface);
  color: transparent;
  transition: background-color 0.12s ease, border-color 0.12s ease;
  flex-shrink: 0;
}
.p-checkbox__input:checked + .p-checkbox__box {
  background: var(--color-primary-600);
  border-color: var(--color-primary-600);
  color: var(--color-text-on-primary);
}
.p-checkbox__input:focus-visible + .p-checkbox__box { outline: 2px solid var(--color-primary-400); outline-offset: 2px; }
.p-checkbox:hover .p-checkbox__box { border-color: var(--color-primary-400); }
.p-checkbox__box svg { width: 10px; height: 10px; }
.p-checkbox__label { font-size: 13.5px; color: var(--color-text-primary); }
</style>
