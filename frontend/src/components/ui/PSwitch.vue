<script setup lang="ts">
withDefaults(defineProps<{ modelValue?: boolean; label?: string; disabled?: boolean }>(), { disabled: false })
defineEmits<{ 'update:modelValue': [value: boolean] }>()
</script>

<template>
  <label class="p-switch" :class="{ 'p-switch--disabled': disabled }">
    <input
      type="checkbox"
      class="p-switch__input"
      :checked="modelValue"
      :disabled="disabled"
      @change="$emit('update:modelValue', ($event.target as HTMLInputElement).checked)"
    />
    <span class="p-switch__track"><span class="p-switch__thumb"></span></span>
    <span v-if="label" class="p-switch__label">{{ label }}</span>
  </label>
</template>

<style scoped>
.p-switch { display: inline-flex; align-items: center; gap: 8px; cursor: pointer; }
.p-switch--disabled { cursor: not-allowed; opacity: 0.5; }
.p-switch__input { position: absolute; opacity: 0; width: 0; height: 0; }
.p-switch__track {
  width: 32px;
  height: 18px;
  border-radius: 999px;
  background: var(--color-border-strong);
  display: inline-flex;
  align-items: center;
  padding: 2px;
  transition: background-color 0.15s ease;
  flex-shrink: 0;
}
.p-switch__thumb {
  width: 14px;
  height: 14px;
  border-radius: 50%;
  background: var(--color-surface);
  transition: transform 0.15s ease;
  box-shadow: var(--shadow-sm);
}
.p-switch__input:checked + .p-switch__track { background: var(--color-primary-600); }
.p-switch__input:checked + .p-switch__track .p-switch__thumb { transform: translateX(14px); }
.p-switch__input:focus-visible + .p-switch__track { outline: 2px solid var(--color-primary-400); outline-offset: 2px; }
.p-switch__label { font-size: 13.5px; color: var(--color-text-primary); }
</style>
