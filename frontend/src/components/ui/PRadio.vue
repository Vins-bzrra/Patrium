<script setup lang="ts">
withDefaults(
  defineProps<{ modelValue?: string; value: string; label?: string; disabled?: boolean; name: string }>(),
  { disabled: false },
)
defineEmits<{ 'update:modelValue': [value: string] }>()
</script>

<template>
  <label class="p-radio" :class="{ 'p-radio--disabled': disabled }">
    <input
      type="radio"
      class="p-radio__input"
      :name="name"
      :value="value"
      :checked="modelValue === value"
      :disabled="disabled"
      @change="$emit('update:modelValue', value)"
    />
    <span class="p-radio__dot"></span>
    <span v-if="label" class="p-radio__label">{{ label }}</span>
  </label>
</template>

<style scoped>
.p-radio { display: inline-flex; align-items: center; gap: 8px; cursor: pointer; }
.p-radio--disabled { cursor: not-allowed; opacity: 0.5; }
.p-radio__input { position: absolute; opacity: 0; width: 0; height: 0; }
.p-radio__dot {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 16px;
  height: 16px;
  border-radius: 50%;
  border: 1px solid var(--color-border-strong);
  background: var(--color-surface);
  flex-shrink: 0;
  transition: border-color 0.12s ease;
}
.p-radio__dot::after {
  content: '';
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--color-primary-600);
  transform: scale(0);
  transition: transform 0.12s ease;
}
.p-radio__input:checked + .p-radio__dot { border-color: var(--color-primary-600); }
.p-radio__input:checked + .p-radio__dot::after { transform: scale(1); }
.p-radio__input:focus-visible + .p-radio__dot { outline: 2px solid var(--color-primary-400); outline-offset: 2px; }
.p-radio:hover .p-radio__dot { border-color: var(--color-primary-400); }
.p-radio__label { font-size: 13.5px; color: var(--color-text-primary); }
</style>
