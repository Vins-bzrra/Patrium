<script setup lang="ts">
withDefaults(
  defineProps<{
    modelValue?: string
    label?: string
    options: { label: string; value: string }[]
    placeholder?: string
    error?: string
    disabled?: boolean
  }>(),
  { disabled: false },
)
defineEmits<{ 'update:modelValue': [value: string] }>()
</script>

<template>
  <label class="p-field">
    <span v-if="label" class="p-field__label">{{ label }}</span>
    <div class="p-select-wrap">
      <select
        class="p-select"
        :class="{ 'p-select--error': error }"
        :value="modelValue"
        :disabled="disabled"
        @change="$emit('update:modelValue', ($event.target as HTMLSelectElement).value)"
      >
        <option v-if="placeholder" value="" disabled>{{ placeholder }}</option>
        <option v-for="opt in options" :key="opt.value" :value="opt.value">{{ opt.label }}</option>
      </select>
      <svg class="p-select__chevron" viewBox="0 0 12 12" fill="none">
        <path d="M3 4.5 6 7.5 9 4.5" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round" />
      </svg>
    </div>
    <span v-if="error" class="p-field__error">{{ error }}</span>
  </label>
</template>

<style scoped>
.p-field { display: flex; flex-direction: column; gap: 5px; width: 100%; }
.p-field__label { font-size: 12.5px; font-weight: 500; color: var(--color-text-secondary); }
.p-field__error { font-size: 12px; color: var(--color-error-500); }

.p-select-wrap { position: relative; }
.p-select {
  width: 100%;
  box-sizing: border-box;
  appearance: none;
  font-family: var(--font-sans);
  font-size: 13.5px;
  padding: 7px 32px 7px 10px;
  border-radius: var(--radius-sm);
  border: 1px solid var(--color-border-strong);
  background: var(--color-surface);
  color: var(--color-text-primary);
  cursor: pointer;
  transition: border-color 0.12s ease, box-shadow 0.12s ease;
}
.p-select:focus {
  outline: none;
  border-color: var(--color-primary-500);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--color-primary-500) 18%, transparent);
}
.p-select:disabled { background: var(--color-background); color: var(--color-text-muted); cursor: not-allowed; }
.p-select--error { border-color: var(--color-error-500); }
.p-select__chevron {
  position: absolute;
  right: 10px;
  top: 50%;
  transform: translateY(-50%);
  width: 12px;
  height: 12px;
  color: var(--color-text-muted);
  pointer-events: none;
}
</style>
