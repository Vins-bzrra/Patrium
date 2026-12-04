<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ page: number; totalPages: number }>()
const emit = defineEmits<{ 'update:page': [value: number] }>()

/** Primeira, última e vizinhas da atual; lacunas viram reticências (null). */
const pages = computed<(number | null)[]>(() => {
  const total = props.totalPages
  if (total <= 7) return Array.from({ length: total }, (_, i) => i + 1)
  const set = new Set([1, total, props.page - 1, props.page, props.page + 1].filter((p) => p >= 1 && p <= total))
  const sorted = [...set].sort((a, b) => a - b)
  const out: (number | null)[] = []
  sorted.forEach((p, i) => {
    if (i > 0 && p - sorted[i - 1] > 1) out.push(null)
    out.push(p)
  })
  return out
})

function go(p: number) {
  if (p >= 1 && p <= props.totalPages) emit('update:page', p)
}
</script>

<template>
  <nav class="p-pagination" aria-label="pagination">
    <button class="p-pagination__btn" :disabled="page === 1" aria-label="Página anterior" @click="go(page - 1)">
      <svg viewBox="0 0 10 10" fill="none"><path d="M6.5 2 3 5l3.5 3" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round" /></svg>
    </button>
    <template v-for="(p, i) in pages" :key="p ?? `gap-${i}`">
      <span v-if="p === null" class="p-pagination__gap">…</span>
      <button
        v-else
        class="p-pagination__btn"
        :class="{ 'p-pagination__btn--active': p === page }"
        :aria-current="p === page ? 'page' : undefined"
        @click="go(p)"
      >
        {{ p }}
      </button>
    </template>
    <button class="p-pagination__btn" :disabled="page === totalPages" aria-label="Próxima página" @click="go(page + 1)">
      <svg viewBox="0 0 10 10" fill="none"><path d="M3.5 2 7 5l-3.5 3" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round" /></svg>
    </button>
  </nav>
</template>

<style scoped>
.p-pagination { display: flex; gap: 4px; align-items: center; }
.p-pagination__btn {
  min-width: 28px;
  height: 28px;
  padding: 0 6px;
  border-radius: var(--radius-sm);
  border: 1px solid var(--color-border);
  background: var(--color-surface);
  color: var(--color-text-secondary);
  font-size: 12.5px;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.p-pagination__btn:hover:not(:disabled) { background: var(--color-background); color: var(--color-text-primary); }
.p-pagination__btn:disabled { opacity: 0.4; cursor: not-allowed; }
.p-pagination__btn--active { background: var(--color-primary-600); color: var(--color-text-on-primary); border-color: var(--color-primary-600); }
.p-pagination__btn svg { width: 10px; height: 10px; }
.p-pagination__gap { min-width: 20px; text-align: center; color: var(--color-text-muted); font-size: 12.5px; }
</style>
