<script setup lang="ts">
withDefaults(
  defineProps<{
    modelValue?: string
    label?: string
    placeholder?: string
    error?: string
    hint?: string
    disabled?: boolean
    type?: string
  }>(),
  { type: 'text', disabled: false },
)
defineEmits<{ 'update:modelValue': [value: string] }>()
</script>

<template>
  <label class="p-field">
    <span v-if="label" class="p-field__label">{{ label }}</span>
    <input
      class="p-input"
      :class="{ 'p-input--error': error }"
      :type="type"
      :value="modelValue"
      :placeholder="placeholder"
      :disabled="disabled"
      @input="$emit('update:modelValue', ($event.target as HTMLInputElement).value)"
    />
    <span v-if="error" class="p-field__error">{{ error }}</span>
    <span v-else-if="hint" class="p-field__hint">{{ hint }}</span>
  </label>
</template>

<style scoped>
.p-field { display: flex; flex-direction: column; gap: 5px; width: 100%; }
.p-field__label { font-size: 12.5px; font-weight: 500; color: var(--color-text-secondary); }
.p-field__hint { font-size: 12px; color: var(--color-text-muted); }
.p-field__error { font-size: 12px; color: var(--color-error-500); }

.p-input {
  width: 100%;
  box-sizing: border-box;
  font-family: var(--font-sans);
  font-size: 13.5px;
  padding: 7px 10px;
  border-radius: var(--radius-sm);
  border: 1px solid var(--color-border-strong);
  background: var(--color-surface);
  color: var(--color-text-primary);
  transition: border-color 0.12s ease, box-shadow 0.12s ease;
}
.p-input::placeholder { color: var(--color-text-muted); }
.p-input:hover:not(:disabled) { border-color: var(--color-border-strong); }
.p-input:focus {
  outline: none;
  border-color: var(--color-primary-500);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--color-primary-500) 18%, transparent);
}
.p-input:disabled { background: var(--color-background); color: var(--color-text-muted); cursor: not-allowed; }
.p-input--error { border-color: var(--color-error-500); }
.p-input--error:focus { box-shadow: 0 0 0 3px color-mix(in srgb, var(--color-error-500) 18%, transparent); }
</style>
