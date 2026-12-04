<script setup lang="ts">
import { ref, watch } from 'vue'
import { ITEM_STATUS_LABELS } from '@/data/enums'
import type { ApiItem } from '@/api/types'
import { listTicketItems } from '@/api/tickets'
import PInput from '@/components/ui/PInput.vue'
import PButton from '@/components/ui/PButton.vue'
import AppIcon from '@/components/icons/AppIcon.vue'

/**
 * Busca e seleção de um item do inventário para vincular a um chamado. Isolado do
 * formulário que o usa (TicketCreateDrawer) porque tem seu próprio ciclo de busca
 * (debounce, corrida de requisições, dependência da unidade escolhida no formulário).
 */
const props = defineProps<{
  modelValue: ApiItem | null
  /** Unidade escolhida no formulário (equipe interna) — refiltra a busca ao mudar. */
  unitId: string
  external: boolean
  /** Reabrir o drawer reseta a busca interna (query, resultados, picker aberto/fechado). */
  open: boolean
}>()
const emit = defineEmits<{ 'update:modelValue': [item: ApiItem | null] }>()

const query = ref('')
const results = ref<ApiItem[]>([])
const loading = ref(false)
const pickerOpen = ref(false)
let seq = 0
let debounce: ReturnType<typeof setTimeout> | undefined

async function search() {
  const mine = ++seq
  loading.value = true
  try {
    const unitFilter = !props.external && props.unitId ? Number(props.unitId) : null
    const data = await listTicketItems(query.value, unitFilter)
    if (mine === seq) results.value = data
  } catch {
    if (mine === seq) results.value = []
  } finally {
    if (mine === seq) loading.value = false
  }
}

watch(query, () => {
  clearTimeout(debounce)
  debounce = setTimeout(search, 250)
})

// Trocar a unidade invalida a lista filtrada pela unidade anterior.
watch(
  () => props.unitId,
  () => {
    results.value = []
    if (pickerOpen.value) search()
  },
)

watch(
  () => props.open,
  (isOpen) => {
    if (!isOpen) return
    query.value = ''
    results.value = []
    pickerOpen.value = false
  },
)

function openPicker() {
  pickerOpen.value = true
  if (!results.value.length) search()
}

function pick(item: ApiItem) {
  emit('update:modelValue', item)
  pickerOpen.value = false
  query.value = ''
}

function itemTitle(i: ApiItem) {
  return `${i.marca} ${i.modelo}`
}
</script>

<template>
  <div v-if="modelValue" class="tip__item tip__item--selected">
    <AppIcon name="inventory" :size="16" />
    <div class="tip__item-text">
      <strong>{{ itemTitle(modelValue) }}</strong>
      <span>
        Patrimônio {{ modelValue.patrimonio }}<template v-if="modelValue.numeroSerie"> · Série {{ modelValue.numeroSerie }}</template><template v-if="modelValue.localizacaoNome"> · {{ modelValue.localizacaoNome }}</template>
      </span>
    </div>
    <PButton variant="ghost" size="sm" @click="emit('update:modelValue', null)">Trocar</PButton>
  </div>

  <template v-else>
    <button v-if="!pickerOpen" type="button" class="tip__trigger" @click="openPicker">
      <AppIcon name="search" :size="14" />
      <span>{{ external ? 'Buscar entre os itens da sua unidade' : 'Buscar item por patrimônio, marca, modelo ou série' }}</span>
    </button>
    <div v-else class="tip__picker">
      <PInput v-model="query" placeholder="Patrimônio, marca, modelo ou nº de série" />
      <p v-if="loading && !results.length" class="tip__hint">Buscando…</p>
      <p v-else-if="!results.length" class="tip__hint">
        {{ query.trim() ? `Nenhum item encontrado para "${query.trim()}".` : 'Nenhum item disponível.' }}
      </p>
      <ul v-else class="tip__results">
        <li v-for="i in results" :key="i.id">
          <button type="button" class="tip__item" @click="pick(i)">
            <AppIcon name="inventory" :size="16" />
            <div class="tip__item-text">
              <strong>{{ itemTitle(i) }}</strong>
              <span>
                Patrimônio {{ i.patrimonio }}<template v-if="i.numeroSerie"> · Série {{ i.numeroSerie }}</template><template v-if="!external && i.unidadeResponsavelNome"> · {{ i.unidadeResponsavelNome }}</template><template v-if="i.localizacaoNome"> · {{ i.localizacaoNome }}</template>
              </span>
            </div>
            <span class="tip__item-status">{{ ITEM_STATUS_LABELS[i.status] }}</span>
          </button>
        </li>
      </ul>
      <button type="button" class="tip__link" @click="pickerOpen = false">Não se refere a um item específico</button>
    </div>
  </template>
</template>

<style scoped>
.tip__trigger, .tip__item {
  font-family: var(--font-sans); text-align: left; cursor: pointer;
  background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-md);
}
.tip__trigger:hover, button.tip__item:hover { border-color: var(--color-primary-400); }
.tip__trigger {
  display: flex; align-items: center; gap: 8px; padding: 10px 12px; font-size: 13px;
  background: var(--color-background); border-style: dashed; color: var(--color-text-secondary);
}
.tip__picker { display: flex; flex-direction: column; gap: 8px; }
.tip__hint { margin: 2px 0 0; font-size: 12px; color: var(--color-text-muted); }
.tip__results { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 6px; max-height: 240px; overflow-y: auto; }
.tip__item { width: 100%; display: flex; align-items: center; gap: 10px; padding: 9px 12px; color: var(--color-text-muted); }
.tip__item--selected { cursor: default; border-color: var(--color-primary-600); }
.tip__item-text { display: flex; flex-direction: column; gap: 2px; min-width: 0; flex: 1; }
.tip__item-text strong, .tip__item-text span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.tip__item-text strong { font-size: 13px; color: var(--color-text-primary); font-weight: 500; }
.tip__item-text span { font-size: 11.5px; color: var(--color-text-secondary); }
.tip__item-status { font-size: 11px; color: var(--color-text-muted); white-space: nowrap; }
.tip__link { align-self: flex-start; background: none; border: none; padding: 0; cursor: pointer; font-size: 12px; color: var(--color-text-muted); text-decoration: underline; font-family: var(--font-sans); }
</style>
