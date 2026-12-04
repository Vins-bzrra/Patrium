<script setup lang="ts">
import { nextTick, onBeforeUnmount, ref, useTemplateRef } from 'vue'

defineProps<{ items: { label: string; value: string; danger?: boolean }[] }>()
const emit = defineEmits<{ select: [value: string] }>()

const open = ref(false)
const rootEl = useTemplateRef<HTMLElement>('rootEl')
const menuEl = useTemplateRef<HTMLElement>('menuEl')
const menuStyle = ref<{ top: string; left: string; minWidth: string }>({ top: '0px', left: '0px', minWidth: '160px' })

// O menu é teleportado para <body> (ver template) para não ser cortado por um ancestral
// com overflow, como o wrapper com scroll horizontal das tabelas. Por estar fora do fluxo
// normal, a posição é calculada a partir do botão disparador em vez de via CSS relativo.
function place() {
  const trigger = rootEl.value
  if (!trigger) return
  const rect = trigger.getBoundingClientRect()
  const menuWidth = Math.max(rect.width, 160)
  const spaceBelow = window.innerHeight - rect.bottom
  const menuHeight = menuEl.value?.offsetHeight ?? 0
  const openUpward = spaceBelow < menuHeight + 8 && rect.top > menuHeight + 8
  const left = Math.min(Math.max(8, rect.right - menuWidth), window.innerWidth - menuWidth - 8)
  const top = openUpward ? rect.top - menuHeight - 4 : rect.bottom + 4
  menuStyle.value = { top: `${top}px`, left: `${left}px`, minWidth: `${menuWidth}px` }
}

function onDocumentMousedown(e: MouseEvent) {
  const target = e.target as Node
  if (rootEl.value?.contains(target) || menuEl.value?.contains(target)) return
  close()
}

async function toggle() {
  if (open.value) {
    close()
    return
  }
  open.value = true
  await nextTick()
  place()
  window.addEventListener('scroll', place, true)
  window.addEventListener('resize', place)
  document.addEventListener('mousedown', onDocumentMousedown)
}

function close() {
  if (!open.value) return
  open.value = false
  window.removeEventListener('scroll', place, true)
  window.removeEventListener('resize', place)
  document.removeEventListener('mousedown', onDocumentMousedown)
}

function select(value: string) {
  emit('select', value)
  close()
}

onBeforeUnmount(close)
</script>

<template>
  <div class="p-dropdown" ref="rootEl">
    <button class="p-dropdown__trigger" @click="toggle">
      <slot name="trigger" />
    </button>
    <Teleport to="body">
      <ul
        v-if="open"
        ref="menuEl"
        class="p-dropdown__menu"
        :style="{ top: menuStyle.top, left: menuStyle.left, minWidth: menuStyle.minWidth }"
      >
        <li v-for="item in items" :key="item.value">
          <button
            class="p-dropdown__item"
            :class="{ 'p-dropdown__item--danger': item.danger }"
            @click="select(item.value)"
          >
            {{ item.label }}
          </button>
        </li>
      </ul>
    </Teleport>
  </div>
</template>

<style scoped>
.p-dropdown { position: relative; display: inline-block; }
.p-dropdown__trigger { background: none; border: none; cursor: pointer; padding: 0; }
.p-dropdown__menu {
  position: fixed;
  margin: 0;
  padding: 4px;
  list-style: none;
  z-index: 100;
  background: var(--color-surface-elevated);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-md);
}
.p-dropdown__item {
  display: block;
  width: 100%;
  text-align: left;
  background: none;
  border: none;
  cursor: pointer;
  padding: 7px 8px;
  font-size: 13px;
  border-radius: var(--radius-xs);
  color: var(--color-text-primary);
  white-space: nowrap;
}
.p-dropdown__item:hover { background: var(--color-background); }
.p-dropdown__item--danger { color: var(--color-error-500); }
</style>
