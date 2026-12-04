<script setup lang="ts">
import { ref } from 'vue'

export interface PTreeNode {
  label: string
  value: string
  children?: PTreeNode[]
  /** Exibe o nó esmaecido com o selo "Inativa". */
  inactive?: boolean
  /** Texto curto à direita (ex.: quantidade de itens). */
  meta?: string | number
}

const props = withDefaults(defineProps<{ nodes: PTreeNode[]; selected?: string; level?: number }>(), { level: 0 })
const emit = defineEmits<{ select: [value: string] }>()

const collapsed = ref(new Set<string>())
function toggle(value: string) {
  const next = new Set(collapsed.value)
  if (next.has(value)) next.delete(value)
  else next.add(value)
  collapsed.value = next
}
</script>

<template>
  <ul class="p-tree" :class="{ 'p-tree--nested': props.level > 0 }" :role="props.level === 0 ? 'tree' : 'group'">
    <li v-for="node in nodes" :key="node.value" class="p-tree__item" role="treeitem" :aria-expanded="node.children?.length ? !collapsed.has(node.value) : undefined" :aria-selected="selected === node.value">
      <div
        class="p-tree__row"
        :class="{ 'p-tree__row--selected': selected === node.value, 'p-tree__row--inactive': node.inactive }"
        tabindex="0"
        @click="emit('select', node.value)"
        @keydown.enter.prevent="emit('select', node.value)"
        @keydown.space.prevent="emit('select', node.value)"
      >
        <button
          v-if="node.children?.length"
          class="p-tree__toggle"
          :class="{ 'p-tree__toggle--collapsed': collapsed.has(node.value) }"
          :aria-label="collapsed.has(node.value) ? 'Expandir' : 'Recolher'"
          tabindex="-1"
          @click.stop="toggle(node.value)"
        >
          <svg viewBox="0 0 16 16" fill="none"><path d="M4 6.5 8 10l4-3.5" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" /></svg>
        </button>
        <span v-else class="p-tree__toggle p-tree__toggle--leaf"><span class="p-tree__dot"></span></span>

        <span class="p-tree__label">{{ node.label }}</span>
        <span v-if="node.inactive" class="p-tree__tag">Inativa</span>
        <span v-else-if="node.meta !== undefined && node.meta !== ''" class="p-tree__meta">{{ node.meta }}</span>
      </div>

      <PTree
        v-if="node.children?.length && !collapsed.has(node.value)"
        :nodes="node.children"
        :selected="selected"
        :level="props.level + 1"
        @select="(v: string) => emit('select', v)"
      />
    </li>
  </ul>
</template>

<style scoped>
.p-tree { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 1px; }
/* Subníveis recuados com uma linha-guia vertical, para a hierarquia ficar legível */
.p-tree--nested { margin-left: 11px; padding-left: 8px; border-left: 1px solid var(--color-border); }

.p-tree__row {
  position: relative;
  display: flex; align-items: center; gap: 6px;
  min-height: 32px;
  padding: 0 8px 0 4px;
  border-radius: var(--radius-sm);
  cursor: pointer;
  font-size: 13px;
  color: var(--color-text-secondary);
  transition: background-color 0.12s ease, color 0.12s ease;
  outline: none;
}
.p-tree__row:hover { background: var(--color-background); color: var(--color-text-primary); }
.p-tree__row:focus-visible { box-shadow: 0 0 0 2px var(--color-primary-400); }

.p-tree__row--selected,
.p-tree__row--selected:hover {
  background: color-mix(in srgb, var(--color-primary-500) 14%, transparent);
  color: var(--color-text-primary);
  font-weight: 600;
}
.p-tree__row--selected::before {
  content: '';
  position: absolute; left: -1px; top: 7px; bottom: 7px;
  width: 3px; border-radius: 2px;
  background: var(--color-primary-500);
}
.p-tree__row--inactive .p-tree__label { color: var(--color-text-muted); text-decoration: line-through; text-decoration-color: color-mix(in srgb, currentColor 40%, transparent); }

.p-tree__toggle {
  width: 20px; height: 20px; flex-shrink: 0;
  display: inline-flex; align-items: center; justify-content: center;
  padding: 0; border: none; border-radius: var(--radius-xs);
  background: none; color: var(--color-text-muted); cursor: pointer;
}
.p-tree__toggle:hover { background: var(--color-border); color: var(--color-text-primary); }
.p-tree__toggle svg { width: 14px; height: 14px; transition: transform 0.15s ease; }
.p-tree__toggle--collapsed svg { transform: rotate(-90deg); }
.p-tree__toggle--leaf { cursor: inherit; }
.p-tree__toggle--leaf:hover { background: none; }
.p-tree__dot { width: 5px; height: 5px; border-radius: 50%; background: var(--color-border-strong); }
.p-tree__row--selected .p-tree__dot { background: var(--color-primary-500); }

.p-tree__label { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.p-tree__meta {
  flex-shrink: 0;
  min-width: 20px; padding: 1px 7px;
  border-radius: 999px;
  background: var(--color-background);
  border: 1px solid var(--color-border);
  font-size: 11px; font-weight: 500; text-align: center;
  color: var(--color-text-muted);
  font-variant-numeric: tabular-nums;
}
.p-tree__tag {
  flex-shrink: 0;
  padding: 1px 6px; border-radius: 999px;
  font-size: 10.5px; font-weight: 500;
  color: var(--color-text-muted);
  border: 1px dashed var(--color-border-strong);
}
</style>
