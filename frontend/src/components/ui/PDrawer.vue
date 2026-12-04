<script setup lang="ts">
import { computed, toRef, useTemplateRef } from 'vue'
import { useFocusTrap } from '@/composables/useFocusTrap'

const props = withDefaults(defineProps<{ open: boolean; title?: string; width?: string }>(), { width: '380px' })
const emit = defineEmits<{ close: [] }>()

const panelEl = useTemplateRef<HTMLElement>('panelEl')
const titleId = computed(() => `p-drawer-title-${Math.random().toString(36).slice(2, 9)}`)
useFocusTrap(panelEl, toRef(props, 'open'), () => emit('close'))
</script>

<template>
  <Teleport to="body">
    <Transition name="p-drawer-fade">
      <div v-if="open" class="p-drawer-overlay" @click.self="$emit('close')">
        <Transition name="p-drawer-slide" appear>
          <aside ref="panelEl" class="p-drawer" :style="{ width }" role="dialog" aria-modal="true" :aria-labelledby="titleId">
            <header class="p-drawer__header">
              <h3 :id="titleId">{{ title }}</h3>
              <button class="p-drawer__close" aria-label="Fechar" @click="$emit('close')">
                <svg viewBox="0 0 12 12" fill="none"><path d="M2.5 2.5 9.5 9.5M9.5 2.5 2.5 9.5" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" /></svg>
              </button>
            </header>
            <div class="p-drawer__body"><slot /></div>
            <footer v-if="$slots.footer" class="p-drawer__footer"><slot name="footer" /></footer>
          </aside>
        </Transition>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.p-drawer-overlay {
  position: fixed;
  inset: 0;
  background: rgb(0 0 0 / 0.4);
  z-index: 90;
  display: flex;
  justify-content: flex-end;
}
.p-drawer {
  height: 100%;
  background: var(--color-surface-elevated);
  border-left: 1px solid var(--color-border);
  box-shadow: var(--shadow-lg);
  display: flex;
  flex-direction: column;
}
.p-drawer__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  border-bottom: 1px solid var(--color-border);
}
.p-drawer__header h3 { margin: 0; font-size: 15px; }
.p-drawer__close { background: none; border: none; cursor: pointer; color: var(--color-text-muted); padding: 4px; }
.p-drawer__close:hover { color: var(--color-text-primary); }
.p-drawer__close svg { width: 12px; height: 12px; }
.p-drawer__body { padding: 16px; overflow-y: auto; flex: 1; font-size: 13.5px; }
.p-drawer__footer { padding: 12px 16px; border-top: 1px solid var(--color-border); display: flex; justify-content: flex-end; gap: 8px; flex-shrink: 0; }

.p-drawer-fade-enter-active, .p-drawer-fade-leave-active { transition: opacity 0.18s ease; }
.p-drawer-fade-enter-from, .p-drawer-fade-leave-to { opacity: 0; }
.p-drawer-slide-enter-active, .p-drawer-slide-leave-active { transition: transform 0.2s ease; }
.p-drawer-slide-enter-from, .p-drawer-slide-leave-to { transform: translateX(100%); }
</style>
