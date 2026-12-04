<script setup lang="ts">
import { reactive, computed, ref } from 'vue'
import { ITEM_STATUS_OPTIONS, ITEM_CONDITION_OPTIONS, type ItemStatus, type ItemCondition } from '@/data/enums'
import { createItems, isSerialRequired, isDuplicatePatrimonio, isDuplicateSerial } from '@/store/inventoryActions'
import { units, locations, categories } from '@/store/orgCache'
import { pushToast } from '@/composables/useToast'
import PModal from '@/components/ui/PModal.vue'
import PInput from '@/components/ui/PInput.vue'
import PSelect from '@/components/ui/PSelect.vue'
import PDatePicker from '@/components/ui/PDatePicker.vue'
import PButton from '@/components/ui/PButton.vue'
import PIconButton from '@/components/ui/PIconButton.vue'
import PAlert from '@/components/ui/PAlert.vue'
import AppIcon from '@/components/icons/AppIcon.vue'

const props = defineProps<{ open: boolean }>()
const emit = defineEmits<{ close: []; created: [count: number] }>()

const categoryOptions = computed(() => categories.filter((c) => c.active).map((c) => c.name).sort())
const unitOptions = computed(() => units.filter((u) => u.active).map((u) => u.name))
const locationOptions = computed(() => locations.filter((l) => l.active).map((l) => l.name))

interface Row {
  id: string
  serialNumber: string
  errors: { id?: string; serialNumber?: string }
}

const shared = reactive({
  category: '',
  brand: '',
  model: '',
  status: 'ATIVO' as ItemStatus,
  condition: 'NOVO' as ItemCondition,
  unit: '',
  location: '',
  acquisitionDate: '',
  supplier: '',
  value: '',
})
const sharedErrors = reactive<Record<string, string>>({})

let rowSeq = 0
function newRow(): Row {
  rowSeq += 1
  return { id: '', serialNumber: '', errors: {} }
}
const rows = reactive<Row[]>([newRow(), newRow(), newRow()])

const serialRequired = computed(() => isSerialRequired(shared.category))

function addRow() {
  rows.push(newRow())
}
function removeRow(idx: number) {
  rows.splice(idx, 1)
}

function toIsoDisplay(iso: string): string {
  if (!iso) return ''
  const [y, m, d] = iso.split('-')
  return `${d}/${m}/${y}`
}

function validateShared(): boolean {
  const next: Record<string, string> = {}
  if (!shared.category) next.category = 'Selecione uma categoria.'
  if (!shared.brand.trim()) next.brand = 'Informe a marca.'
  if (!shared.model.trim()) next.model = 'Informe o modelo.'
  if (!shared.unit) next.unit = 'Selecione a unidade responsável.'
  if (!shared.acquisitionDate) next.acquisitionDate = 'Informe a data de aquisição.'
  if (!shared.value.trim()) next.value = 'Informe o valor de aquisição.'
  Object.keys(sharedErrors).forEach((k) => delete sharedErrors[k])
  Object.assign(sharedErrors, next)
  return Object.keys(next).length === 0
}

function validateRows(): boolean {
  let ok = true
  const seenIds = new Set<string>()
  const seenSerials = new Set<string>()
  for (const row of rows) {
    row.errors = {}
    const id = row.id.trim()
    if (!id) row.errors.id = 'Obrigatório.'
    else if (!/^\d{4,}$/.test(id)) row.errors.id = 'Apenas números (mín. 4 dígitos).'
    else if (seenIds.has(id)) row.errors.id = 'Duplicado nesta lista.'
    else if (isDuplicatePatrimonio(id)) row.errors.id = 'Já existe no inventário.'

    const serial = row.serialNumber.trim()
    if (serialRequired.value && !serial) row.errors.serialNumber = 'Obrigatório para TI.'
    else if (serial && seenSerials.has(serial.toLowerCase())) row.errors.serialNumber = 'Duplicado nesta lista.'
    else if (serial && isDuplicateSerial(serial)) row.errors.serialNumber = 'Já existe no inventário.'

    if (id) seenIds.add(id)
    if (serial) seenSerials.add(serial.toLowerCase())
    if (row.errors.id || row.errors.serialNumber) ok = false
  }
  return ok
}

function resetAll() {
  Object.assign(shared, { category: '', brand: '', model: '', status: 'ATIVO', condition: 'NOVO', unit: '', location: '', acquisitionDate: '', supplier: '', value: '' })
  Object.keys(sharedErrors).forEach((k) => delete sharedErrors[k])
  rows.splice(0, rows.length, newRow(), newRow(), newRow())
}

const submitting = ref(false)

async function submit() {
  const sharedOk = validateShared()
  const rowsOk = validateRows()
  if (!sharedOk || !rowsOk) {
    pushToast('Corrija os campos destacados antes de cadastrar o lote.', { variant: 'error' })
    return
  }
  const acquisitionDate = toIsoDisplay(shared.acquisitionDate)
  submitting.value = true
  try {
    await createItems(rows.map((row) => ({
      brand: shared.brand.trim(),
      model: shared.model.trim(),
      id: row.id.trim(),
      serialNumber: row.serialNumber.trim(),
      category: shared.category,
      unit: shared.unit,
      location: shared.location,
      status: shared.status,
      condition: shared.condition,
      acquisitionDate,
      supplier: shared.supplier.trim() || 'Não informado',
      value: shared.value.trim(),
    })))
  } catch (e) {
    // Lote é tudo-ou-nada: nada foi gravado; mostra a linha que falhou e mantém o formulário.
    pushToast(e instanceof Error ? e.message : 'Falha ao cadastrar o lote.', { variant: 'error', title: 'Lote não cadastrado' })
    return
  } finally {
    submitting.value = false
  }
  pushToast(`${rows.length} itens cadastrados com sucesso.`, { variant: 'success', title: 'Lote criado' })
  emit('created', rows.length)
  resetAll()
  emit('close')
}

function close() {
  resetAll()
  emit('close')
}
</script>

<template>
  <PModal :open="props.open" title="Cadastro em lote" size="lg" @close="close">
    <div class="batch">
      <p class="batch__intro">
        Preencha os dados comuns uma única vez e informe apenas o patrimônio e o número de série de cada item abaixo.
      </p>

      <div class="batch__shared">
        <PSelect label="Categoria" placeholder="Selecione" :options="categoryOptions.map((c) => ({ label: c, value: c }))" v-model="shared.category" :error="sharedErrors.category" />
        <PInput label="Marca" placeholder="Ex: Dell" v-model="shared.brand" :error="sharedErrors.brand" />
        <PInput label="Modelo" placeholder="Ex: Latitude 5420" v-model="shared.model" :error="sharedErrors.model" />
        <PSelect label="Status" :options="ITEM_STATUS_OPTIONS" v-model="shared.status" />
        <PSelect label="Condição" :options="ITEM_CONDITION_OPTIONS" v-model="shared.condition" />
        <PSelect label="Unidade responsável" placeholder="Selecione" :options="unitOptions.map((u) => ({ label: u, value: u }))" v-model="shared.unit" :error="sharedErrors.unit" />
        <PSelect label="Localização" placeholder="Selecione" :options="locationOptions.map((l) => ({ label: l, value: l }))" v-model="shared.location" />
        <PDatePicker label="Data de aquisição" v-model="shared.acquisitionDate" :error="sharedErrors.acquisitionDate" />
        <PInput label="Fornecedor" placeholder="Ex: Dell Brasil Ltda." v-model="shared.supplier" />
        <PInput label="Valor de aquisição (por item)" placeholder="Ex: R$ 6.480,00" v-model="shared.value" :error="sharedErrors.value" />
      </div>

      <PAlert v-if="serialRequired" variant="info">
        Número de série é obrigatório para cada item desta categoria.
      </PAlert>

      <div class="batch__rows">
        <div class="batch__rows-header">
          <span>Patrimônio</span>
          <span>Número de série{{ serialRequired ? ' *' : '' }}</span>
          <span></span>
        </div>
        <div v-for="(row, idx) in rows" :key="idx" class="batch__row">
          <PInput placeholder="Ex: 10201" v-model="row.id" :error="row.errors.id" />
          <PInput placeholder="Ex: ABC123" v-model="row.serialNumber" :error="row.errors.serialNumber" />
          <PIconButton label="Remover linha" variant="ghost" :disabled="rows.length <= 1" @click="removeRow(idx)">
            <AppIcon name="close" :size="14" />
          </PIconButton>
        </div>
        <button class="batch__add" @click="addRow">
          <AppIcon name="plus" :size="13" /> Adicionar linha
        </button>
      </div>
    </div>

    <template #footer>
      <span class="batch__count">{{ rows.length }} {{ rows.length === 1 ? 'item' : 'itens' }} neste lote</span>
      <PButton variant="secondary" size="sm" @click="close">Cancelar</PButton>
      <PButton size="sm" :loading="submitting" @click="submit">Cadastrar lote</PButton>
    </template>
  </PModal>
</template>

<style scoped>
.batch { display: flex; flex-direction: column; gap: 16px; }
.batch__intro { margin: 0; font-size: 13px; color: var(--color-text-secondary); }

.batch__shared { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px 14px; }

.batch__rows { display: flex; flex-direction: column; gap: 8px; }
.batch__rows-header {
  display: grid; grid-template-columns: 1fr 1fr 32px; gap: 10px;
  font-size: 11.5px; text-transform: uppercase; letter-spacing: 0.03em; color: var(--color-text-muted);
  padding: 0 2px;
}
.batch__row { display: grid; grid-template-columns: 1fr 1fr 32px; gap: 10px; align-items: start; }
.batch__add {
  display: inline-flex; align-items: center; gap: 6px; align-self: flex-start;
  background: none; border: none; color: var(--color-primary-600); font-size: 12.5px; cursor: pointer; padding: 4px 2px;
}
.batch__add:hover { text-decoration: underline; }

.batch__count { font-size: 12px; color: var(--color-text-muted); margin-right: auto; }

@media (max-width: 640px) {
  .batch__shared { grid-template-columns: 1fr; }
  .batch__row { grid-template-columns: 1fr 1fr 28px; }
}
</style>
