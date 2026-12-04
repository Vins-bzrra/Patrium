<script setup lang="ts">
withDefaults(
  defineProps<{
    modelValue?: string
    label?: string
    error?: string
    disabled?: boolean
    min?: string
    max?: string
  }>(),
  { disabled: false },
)
defineEmits<{ 'update:modelValue': [value: string] }>()
</script>

<template>
  <label class="p-field">
    <span v-if="label" class="p-field__label">{{ label }}</span>
    <div class="p-date-wrap">
      <svg class="p-date__icon" viewBox="0 0 16 16" fill="none">
        <rect x="2" y="3" width="12" height="11" rx="1.5" stroke="currentColor" stroke-width="1.3" />
        <path d="M2 6.5h12M5 1.5v3M11 1.5v3" stroke="currentColor" stroke-width="1.3" stroke-linecap="round" />
      </svg>
      <input
        class="p-input"
        :class="{ 'p-input--error': error }"
        type="date"
        :min="min"
        :max="max"
        :value="modelValue"
        :disabled="disabled"
        @input="$emit('update:modelValue', ($event.target as HTMLInputElement).value)"
      />
    </div>
    <span v-if="error" class="p-field__error">{{ error }}</span>
  </label>
</template>

<style scoped>
.p-field { display: flex; flex-direction: column; gap: 5px; width: 100%; }
.p-field__label { font-size: 12.5px; font-weight: 500; color: var(--color-text-secondary); }
.p-field__error { font-size: 12px; color: var(--color-error-500); }

.p-date-wrap { position: relative; display: flex; align-items: center; }
.p-date__icon { position: absolute; left: 9px; width: 14px; height: 14px; color: var(--color-text-muted); pointer-events: none; }
.p-input {
  width: 100%;
  box-sizing: border-box;
  font-family: var(--font-sans);
  font-size: 13.5px;
  padding: 7px 10px 7px 30px;
  border-radius: var(--radius-sm);
  border: 1px solid var(--color-border-strong);
  background: var(--color-surface);
  color: var(--color-text-primary);
}
.p-input:focus {
  outline: none;
  border-color: var(--color-primary-500);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--color-primary-500) 18%, transparent);
}
.p-input:disabled { background: var(--color-background); color: var(--color-text-muted); cursor: not-allowed; }
.p-input--error { border-color: var(--color-error-500); }
</style>
