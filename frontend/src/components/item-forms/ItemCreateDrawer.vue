<script setup lang="ts">
import { reactive, computed } from 'vue'
import { ITEM_STATUS_OPTIONS, ITEM_CONDITION_OPTIONS, type ItemStatus, type ItemCondition } from '@/data/enums'
import { createItem, isSerialRequired, isDuplicatePatrimonio, isDuplicateSerial } from '@/store/inventoryActions'
import { units, locations, categories } from '@/store/orgCache'
import { pushToast } from '@/composables/useToast'
import PDrawer from '@/components/ui/PDrawer.vue'
import PInput from '@/components/ui/PInput.vue'
import PSelect from '@/components/ui/PSelect.vue'
import PDatePicker from '@/components/ui/PDatePicker.vue'
import PButton from '@/components/ui/PButton.vue'
import PAlert from '@/components/ui/PAlert.vue'

const props = defineProps<{ open: boolean }>()
const emit = defineEmits<{ close: []; created: [id: string] }>()

const categoryOptions = computed(() => categories.filter((c) => c.active).map((c) => c.name).sort())
const unitOptions = computed(() => units.filter((u) => u.active).map((u) => u.name))
const locationOptions = computed(() => locations.filter((l) => l.active).map((l) => l.name))

const emptyForm = () => ({
  category: '',
  brand: '',
  model: '',
  id: '',
  serialNumber: '',
  status: 'ATIVO' as ItemStatus,
  condition: 'NOVO' as ItemCondition,
  unit: '',
  location: '',
  acquisitionDate: '',
  supplier: '',
  value: '',
})

const form = reactive(emptyForm())
const errors = reactive<Record<string, string>>({})
const submitAttempted = { value: false }

const serialRequired = computed(() => isSerialRequired(form.category))

function resetForm() {
  Object.assign(form, emptyForm())
  Object.keys(errors).forEach((k) => delete errors[k])
  submitAttempted.value = false
}

function toIsoDisplay(iso: string): string {
  if (!iso) return ''
  const [y, m, d] = iso.split('-')
  return `${d}/${m}/${y}`
}

function validate(): boolean {
  const next: Record<string, string> = {}
  if (!form.category) next.category = 'Selecione uma categoria.'
  if (!form.brand.trim()) next.brand = 'Informe a marca.'
  if (!form.model.trim()) next.model = 'Informe o modelo.'
  if (!form.id.trim()) next.id = 'Informe o número de patrimônio.'
  else if (!/^\d{4,}$/.test(form.id.trim())) next.id = 'O patrimônio deve conter apenas números (mín. 4 dígitos).'
  else if (isDuplicatePatrimonio(form.id)) next.id = `Já existe um item cadastrado com o patrimônio ${form.id.trim()}.`

  if (serialRequired.value && !form.serialNumber.trim()) {
    next.serialNumber = 'Número de série é obrigatório para itens de informática.'
  } else if (form.serialNumber.trim() && isDuplicateSerial(form.serialNumber)) {
    next.serialNumber = 'Já existe um item cadastrado com este número de série.'
  }

  if (!form.unit) next.unit = 'Selecione a unidade responsável.'
  if (!form.acquisitionDate) next.acquisitionDate = 'Informe a data de aquisição.'
  if (!form.value.trim()) next.value = 'Informe o valor de aquisição.'
  else if (!/\d/.test(form.value)) next.value = 'Informe um valor numérico válido.'

  Object.keys(errors).forEach((k) => delete errors[k])
  Object.assign(errors, next)
  return Object.keys(next).length === 0
}

async function submit() {
  submitAttempted.value = true
  if (!validate()) {
    pushToast('Corrija os campos destacados antes de continuar.', { variant: 'error' })
    return
  }
  const id = form.id.trim()
  try {
    await createItem({
      brand: form.brand.trim(),
      model: form.model.trim(),
      id,
      serialNumber: form.serialNumber.trim(),
      category: form.category,
      unit: form.unit,
      location: form.location,
      status: form.status,
      condition: form.condition,
      acquisitionDate: toIsoDisplay(form.acquisitionDate),
      supplier: form.supplier.trim() || 'Não informado',
      value: form.value.trim(),
    })
  } catch (e) {
    pushToast(e instanceof Error ? e.message : 'Não foi possível cadastrar o item.', { variant: 'error' })
    return
  }
  pushToast(`Item ${id} cadastrado com sucesso.`, { variant: 'success', title: 'Item criado' })
  emit('created', id)
  resetForm()
  emit('close')
}

function close() {
  resetForm()
  emit('close')
}
</script>

<template>
  <PDrawer :open="props.open" title="Novo item" width="420px" @close="close">
    <div class="item-form">
      <PAlert v-if="serialRequired" variant="info">
        Para itens de <strong>Equipamentos de TI</strong>, o número de série é obrigatório.
      </PAlert>

      <PSelect label="Categoria" placeholder="Selecione" :options="categoryOptions.map((c) => ({ label: c, value: c }))" v-model="form.category" :error="errors.category" />
      <PInput label="Marca" placeholder="Ex: Dell" v-model="form.brand" :error="errors.brand" />
      <PInput label="Modelo" placeholder="Ex: Latitude 5420" v-model="form.model" :error="errors.model" />
      <PInput label="Patrimônio" placeholder="Ex: 102450" v-model="form.id" :error="errors.id" />
      <PInput
        label="Número de série"
        :placeholder="serialRequired ? 'Obrigatório para este tipo de item' : 'Ex: SN-7F2A91'"
        v-model="form.serialNumber"
        :error="errors.serialNumber"
        :hint="serialRequired && !errors.serialNumber ? 'Obrigatório para itens de informática' : undefined"
      />
      <PSelect label="Status" :options="ITEM_STATUS_OPTIONS" v-model="form.status" />
      <PSelect label="Condição" :options="ITEM_CONDITION_OPTIONS" v-model="form.condition" />
      <PSelect label="Unidade responsável" placeholder="Selecione" :options="unitOptions.map((u) => ({ label: u, value: u }))" v-model="form.unit" :error="errors.unit" />
      <PSelect label="Localização" placeholder="Selecione" :options="locationOptions.map((l) => ({ label: l, value: l }))" v-model="form.location" />
      <PDatePicker label="Data de aquisição" v-model="form.acquisitionDate" :error="errors.acquisitionDate" />
      <PInput label="Fornecedor" placeholder="Ex: Dell Brasil Ltda." v-model="form.supplier" />
      <PInput label="Valor de aquisição" placeholder="Ex: R$ 6.480,00" v-model="form.value" :error="errors.value" />
    </div>

    <template #footer>
      <PButton variant="secondary" size="sm" @click="close">Cancelar</PButton>
      <PButton size="sm" @click="submit">Cadastrar item</PButton>
    </template>
  </PDrawer>
</template>

<style scoped>
.item-form { display: flex; flex-direction: column; gap: 14px; }
</style>
