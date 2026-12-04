<script setup lang="ts">
import { toasts, dismissToast } from '@/composables/useToast'
</script>

<template>
  <Teleport to="body">
    <div class="p-toast-host">
      <TransitionGroup name="p-toast">
        <div v-for="t in toasts" :key="t.id" class="p-toast" :class="`p-toast--${t.variant}`">
          <div class="p-toast__content">
            <strong v-if="t.title" class="p-toast__title">{{ t.title }}</strong>
            <span class="p-toast__message">{{ t.message }}</span>
          </div>
          <button class="p-toast__close" aria-label="Fechar" @click="dismissToast(t.id)">
            <svg viewBox="0 0 12 12" fill="none"><path d="M2.5 2.5 9.5 9.5M9.5 2.5 2.5 9.5" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" /></svg>
          </button>
        </div>
      </TransitionGroup>
    </div>
  </Teleport>
</template>

<style scoped>
.p-toast-host {
  position: fixed;
  bottom: 20px;
  right: 20px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  z-index: 100;
  width: 320px;
}
.p-toast {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 10px 12px;
  border-radius: var(--radius-md);
  border: 1px solid var(--color-border);
  background: var(--color-surface-elevated);
  box-shadow: var(--shadow-lg);
  font-size: 13px;
}
.p-toast__content { flex: 1; display: flex; flex-direction: column; gap: 1px; }
.p-toast__title { font-size: 13px; font-weight: 600; color: var(--color-text-primary); }
.p-toast__message { color: var(--color-text-secondary); }
.p-toast__close { background: none; border: none; cursor: pointer; color: var(--color-text-muted); padding: 2px; }
.p-toast__close svg { width: 11px; height: 11px; }

.p-toast--success { border-left: 3px solid var(--color-success-500); }
.p-toast--warning { border-left: 3px solid var(--color-warning-500); }
.p-toast--error { border-left: 3px solid var(--color-error-500); }
.p-toast--info { border-left: 3px solid var(--color-info-500); }

.p-toast-enter-active, .p-toast-leave-active { transition: all 0.18s ease; }
.p-toast-enter-from, .p-toast-leave-to { opacity: 0; transform: translateX(12px); }
</style>
