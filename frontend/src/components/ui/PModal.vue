<script setup lang="ts">
import { computed, toRef, useTemplateRef } from 'vue'
import { useFocusTrap } from '@/composables/useFocusTrap'

const props = withDefaults(defineProps<{ open: boolean; title?: string; size?: 'sm' | 'md' | 'lg' }>(), { size: 'md' })
const emit = defineEmits<{ close: [] }>()

const panelEl = useTemplateRef<HTMLElement>('panelEl')
const titleId = computed(() => `p-modal-title-${Math.random().toString(36).slice(2, 9)}`)
useFocusTrap(panelEl, toRef(props, 'open'), () => emit('close'))
</script>

<template>
  <Teleport to="body">
    <Transition name="p-modal-fade">
      <div v-if="open" class="p-modal-overlay" @click.self="$emit('close')">
        <div ref="panelEl" class="p-modal" :class="`p-modal--${size}`" role="dialog" aria-modal="true" :aria-labelledby="title ? titleId : undefined">
          <header v-if="title || $slots.header" class="p-modal__header">
            <h3 v-if="title" :id="titleId">{{ title }}</h3>
            <slot name="header" />
            <button class="p-modal__close" aria-label="Fechar" @click="$emit('close')">
              <svg viewBox="0 0 12 12" fill="none"><path d="M2.5 2.5 9.5 9.5M9.5 2.5 2.5 9.5" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" /></svg>
            </button>
          </header>
          <div class="p-modal__body"><slot /></div>
          <footer v-if="$slots.footer" class="p-modal__footer"><slot name="footer" /></footer>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.p-modal-overlay {
  position: fixed;
  inset: 0;
  background: rgb(0 0 0 / 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 90;
  padding: 20px;
}
.p-modal {
  background: var(--color-surface-elevated);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-lg);
  display: flex;
  flex-direction: column;
  max-height: 85vh;
  width: 100%;
}
.p-modal--sm { max-width: 360px; }
.p-modal--md { max-width: 520px; }
.p-modal--lg { max-width: 760px; }

.p-modal__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 16px;
  border-bottom: 1px solid var(--color-border);
}
.p-modal__header h3 { margin: 0; font-size: 16px; }
.p-modal__close { background: none; border: none; cursor: pointer; color: var(--color-text-muted); padding: 4px; }
.p-modal__close:hover { color: var(--color-text-primary); }
.p-modal__close svg { width: 12px; height: 12px; }
.p-modal__body { padding: 16px; overflow-y: auto; font-size: 13.5px; color: var(--color-text-primary); }
.p-modal__footer { padding: 12px 16px; border-top: 1px solid var(--color-border); display: flex; justify-content: flex-end; gap: 8px; }

.p-modal-fade-enter-active, .p-modal-fade-leave-active { transition: opacity 0.15s ease; }
.p-modal-fade-enter-from, .p-modal-fade-leave-to { opacity: 0; }
</style>
