<script setup lang="ts">
import { computed, ref, useTemplateRef } from 'vue'

const props = withDefaults(
  defineProps<{
    modelValue?: string
    label?: string
    options: { label: string; value: string; search?: string }[]
    placeholder?: string
    disabled?: boolean
    error?: string
  }>(),
  { disabled: false },
)
const emit = defineEmits<{ 'update:modelValue': [value: string] }>()

const uid = Math.random().toString(36).slice(2, 9)
const inputId = `p-combo-input-${uid}`
const listId = `p-combo-list-${uid}`

const open = ref(false)
const query = ref('')
const rootEl = useTemplateRef<HTMLElement>('rootEl')
const activeIndex = ref(-1)

const selectedLabel = computed(() => props.options.find((o) => o.value === props.modelValue)?.label ?? '')

// Compara ignorando acentos/maiúsculas, para que buscar "educacao" encontre "Educação".
function normalize(s: string): string {
  return s.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase()
}

// Renderizar milhares de <li> de uma vez travava a interface ao abrir o campo; limitamos a
// lista visível e orientamos o usuário a refinar a busca para ver mais resultados.
const MAX_RESULTS = 50
const matched = computed(() => {
  const q = normalize(query.value)
  return props.options.filter((o) => normalize(`${o.label} ${o.search ?? ''}`).includes(q))
})
const filtered = computed(() => matched.value.slice(0, MAX_RESULTS))
const hiddenCount = computed(() => matched.value.length - filtered.value.length)

const activeOptionId = computed(() =>
  activeIndex.value >= 0 && activeIndex.value < filtered.value.length
    ? `p-combo-option-${uid}-${activeIndex.value}`
    : undefined,
)

function select(value: string) {
  emit('update:modelValue', value)
  open.value = false
  query.value = ''
  activeIndex.value = -1
}

function onFocus() {
  open.value = true
  activeIndex.value = -1
}

function onBlur(e: FocusEvent) {
  if (!rootEl.value?.contains(e.relatedTarget as Node)) {
    open.value = false
    activeIndex.value = -1
  }
}

function onArrow(dir: 1 | -1) {
  if (!open.value) {
    open.value = true
    return
  }
  if (!filtered.value.length) return
  const next = activeIndex.value + dir
  activeIndex.value = Math.max(0, Math.min(filtered.value.length - 1, next))
}

function onEnter() {
  if (activeIndex.value >= 0 && filtered.value[activeIndex.value]) {
    select(filtered.value[activeIndex.value].value)
  }
}

function onEscape() {
  open.value = false
  activeIndex.value = -1
}
</script>

<template>
  <div class="p-field" ref="rootEl" @focusout="onBlur">
    <label v-if="label" :for="inputId" class="p-field__label">{{ label }}</label>
    <div class="p-combo">
      <input
        :id="inputId"
        class="p-input"
        :class="{ 'p-input--error': error }"
        role="combobox"
        autocomplete="off"
        :aria-expanded="open"
        aria-haspopup="listbox"
        :aria-controls="listId"
        :aria-activedescendant="activeOptionId"
        :disabled="disabled"
        :placeholder="placeholder"
        :value="open ? query : selectedLabel"
        @focus="onFocus"
        @input="query = ($event.target as HTMLInputElement).value"
        @keydown.down.prevent="onArrow(1)"
        @keydown.up.prevent="onArrow(-1)"
        @keydown.enter.prevent="onEnter"
        @keydown.esc="onEscape"
      />
      <ul v-if="open" :id="listId" role="listbox" class="p-combo__list">
        <li v-if="!filtered.length" class="p-combo__empty">Nenhum resultado</li>
        <li
          v-for="(opt, i) in filtered"
          :id="`p-combo-option-${uid}-${i}`"
          :key="opt.value"
          role="option"
          :aria-selected="opt.value === modelValue"
          class="p-combo__item"
          :class="{ 'p-combo__item--active': opt.value === modelValue, 'p-combo__item--highlighted': i === activeIndex }"
          @mousedown.prevent="select(opt.value)"
          @mouseenter="activeIndex = i"
        >
          {{ opt.label }}
        </li>
        <li v-if="hiddenCount > 0" class="p-combo__hint">+{{ hiddenCount }} resultado(s) — continue digitando para refinar</li>
      </ul>
    </div>
    <span v-if="error" class="p-field__error">{{ error }}</span>
  </div>
</template>

<style scoped>
.p-field { display: flex; flex-direction: column; gap: 5px; width: 100%; position: relative; }
.p-field__label { font-size: 12.5px; font-weight: 500; color: var(--color-text-secondary); }
.p-combo { position: relative; }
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
}
.p-input:focus {
  outline: none;
  border-color: var(--color-primary-500);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--color-primary-500) 18%, transparent);
}
.p-input:disabled { background: var(--color-background); color: var(--color-text-muted); cursor: not-allowed; }
.p-input--error { border-color: var(--color-error-500); }
.p-field__error { font-size: 12px; color: var(--color-error-500); }

.p-combo__list {
  position: absolute;
  top: calc(100% + 4px);
  left: 0;
  right: 0;
  z-index: 20;
  margin: 0;
  padding: 4px;
  list-style: none;
  max-height: 200px;
  overflow-y: auto;
  background: var(--color-surface-elevated);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-md);
}
.p-combo__item { padding: 6px 8px; font-size: 13.5px; border-radius: var(--radius-xs); cursor: pointer; color: var(--color-text-primary); }
.p-combo__item:hover, .p-combo__item:focus { background: var(--color-background); outline: none; }
.p-combo__item--active { color: var(--color-primary-600); font-weight: 500; }
.p-combo__item--highlighted { background: var(--color-background); }
.p-combo__empty { padding: 6px 8px; font-size: 13px; color: var(--color-text-muted); }
.p-combo__hint { padding: 6px 8px; font-size: 11.5px; color: var(--color-text-muted); font-style: italic; pointer-events: none; }
</style>
