<script setup lang="ts">
withDefaults(
  defineProps<{
    variant?: 'ghost' | 'secondary'
    size?: 'sm' | 'md' | 'lg'
    disabled?: boolean
    label: string
  }>(),
  { variant: 'ghost', size: 'md', disabled: false },
)
</script>

<template>
  <button
    class="p-iconbtn"
    :class="[`p-iconbtn--${variant}`, `p-iconbtn--${size}`]"
    :disabled="disabled"
    :aria-label="label"
    :title="label"
  >
    <slot />
  </button>
</template>

<style scoped>
.p-iconbtn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-sm);
  border: 1px solid transparent;
  cursor: pointer;
  color: var(--color-text-secondary);
  transition: background-color 0.12s ease, color 0.12s ease, border-color 0.12s ease;
}
.p-iconbtn:focus-visible { outline: 2px solid var(--color-primary-400); outline-offset: 2px; }
.p-iconbtn:disabled { cursor: not-allowed; opacity: 0.45; }

.p-iconbtn--sm { width: 26px; height: 26px; }
.p-iconbtn--md { width: 32px; height: 32px; }
.p-iconbtn--lg { width: 38px; height: 38px; }

.p-iconbtn--ghost:hover:not(:disabled) { background: var(--color-background); color: var(--color-text-primary); }
.p-iconbtn--ghost:active:not(:disabled) { background: var(--color-border); }

.p-iconbtn--secondary { background: var(--color-surface); border-color: var(--color-border-strong); }
.p-iconbtn--secondary:hover:not(:disabled) { background: var(--color-background); color: var(--color-text-primary); }
</style>
