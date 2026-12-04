<script setup lang="ts">
type Variant = 'primary' | 'secondary' | 'ghost' | 'danger'
type Size = 'sm' | 'md' | 'lg'

withDefaults(
  defineProps<{
    variant?: Variant
    size?: Size
    loading?: boolean
    disabled?: boolean
    block?: boolean
  }>(),
  { variant: 'primary', size: 'md', loading: false, disabled: false, block: false },
)
</script>

<template>
  <button
    class="p-btn"
    :class="[`p-btn--${variant}`, `p-btn--${size}`, { 'p-btn--block': block, 'p-btn--loading': loading }]"
    :disabled="disabled || loading"
  >
    <svg v-if="loading" class="p-btn__spinner" viewBox="0 0 16 16" fill="none">
      <circle cx="8" cy="8" r="6.5" stroke="currentColor" stroke-opacity="0.25" stroke-width="2" />
      <path d="M14.5 8a6.5 6.5 0 0 0-6.5-6.5" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
    </svg>
    <slot v-if="!loading" name="icon-left" />
    <span v-if="$slots.default"><slot /></span>
    <slot v-if="!loading" name="icon-right" />
  </button>
</template>

<style scoped>
.p-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  font-family: var(--font-sans);
  font-weight: 500;
  border-radius: var(--radius-sm);
  border: 1px solid transparent;
  cursor: pointer;
  transition: background-color 0.12s ease, border-color 0.12s ease, color 0.12s ease;
  white-space: nowrap;
}
.p-btn:focus-visible {
  outline: 2px solid var(--color-primary-400);
  outline-offset: 2px;
}
.p-btn:disabled {
  cursor: not-allowed;
  opacity: 0.5;
}
.p-btn--block { width: 100%; }

.p-btn--sm { font-size: 12.5px; padding: 5px 10px; }
.p-btn--md { font-size: 13.5px; padding: 7px 14px; }
.p-btn--lg { font-size: 14.5px; padding: 9px 18px; }

.p-btn--primary {
  background: var(--color-primary-600);
  color: var(--color-text-on-primary);
  border-color: var(--color-primary-600);
}
.p-btn--primary:hover:not(:disabled) { background: var(--color-primary-700); border-color: var(--color-primary-700); }
.p-btn--primary:active:not(:disabled) { background: var(--color-primary-800); }

.p-btn--secondary {
  background: var(--color-surface);
  color: var(--color-text-primary);
  border-color: var(--color-border-strong);
}
.p-btn--secondary:hover:not(:disabled) { background: var(--color-background); }
.p-btn--secondary:active:not(:disabled) { background: var(--color-border); }

.p-btn--ghost {
  background: transparent;
  color: var(--color-text-secondary);
  border-color: transparent;
}
.p-btn--ghost:hover:not(:disabled) { background: var(--color-background); color: var(--color-text-primary); }

.p-btn--danger {
  background: var(--color-error-500);
  color: #fff;
  border-color: var(--color-error-500);
}
.p-btn--danger:hover:not(:disabled) { background: var(--color-error-600); border-color: var(--color-error-600); }

.p-btn__spinner { width: 14px; height: 14px; animation: p-spin 0.7s linear infinite; }
@keyframes p-spin { to { transform: rotate(360deg); } }
</style>
