<script setup lang="ts">
import { computed, reactive, watch } from 'vue'
import { UNIT_TYPE_OPTIONS, type UnitType } from '@/data/enums'
import { units, type OrgUnit, createUnit, updateUnit, unitDescendantIds } from '@/store/orgActions'
import { pushToast } from '@/composables/useToast'
import PDrawer from '@/components/ui/PDrawer.vue'
import PButton from '@/components/ui/PButton.vue'
import PInput from '@/components/ui/PInput.vue'
import PSelect from '@/components/ui/PSelect.vue'

const props = defineProps<{ open: boolean; unit?: OrgUnit | null; defaultParent?: string }>()
const emit = defineEmits<{ close: []; saved: [id: string] }>()

const form = reactive({ name: '', type: '' as UnitType | '', parent: '' })
const errors = reactive<Record<string, string>>({})

const isEdit = computed(() => !!props.unit)

watch(
  () => props.open,
  (isOpen) => {
    if (!isOpen) return
    if (props.unit) {
      form.name = props.unit.name
      form.type = props.unit.type
      form.parent = props.unit.parent ?? ''
    } else {
      form.name = ''
      form.type = ''
      form.parent = props.defaultParent ?? ''
    }
    Object.keys(errors).forEach((k) => delete errors[k])
  },
)

const parentOptions = computed(() => {
  const excluded = props.unit ? new Set(unitDescendantIds(props.unit.id)) : new Set<string>()
  return units.filter((u) => !excluded.has(u.id)).map((u) => ({ label: u.name, value: u.id }))
})

function validate(): boolean {
  const next: Record<string, string> = {}
  if (!form.name.trim()) next.name = 'Informe o nome da unidade.'
  if (!form.type) next.type = 'Selecione o tipo.'
  Object.keys(errors).forEach((k) => delete errors[k])
  Object.assign(errors, next)
  return Object.keys(next).length === 0
}

async function submit() {
  if (!validate()) return
  const data = { name: form.name.trim(), type: form.type as UnitType, parent: form.parent || undefined }
  if (props.unit) {
    await updateUnit(props.unit, data)
    pushToast(`Unidade "${data.name}" atualizada.`, { variant: 'success' })
    emit('saved', props.unit.id)
  } else {
    const created = await createUnit(data)
    pushToast(`Unidade "${data.name}" criada.`, { variant: 'success', title: 'Unidade criada' })
    emit('saved', created.id)
  }
  emit('close')
}

function close() {
  emit('close')
}
</script>

<template>
  <PDrawer :open="open" :title="isEdit ? 'Editar unidade' : 'Nova unidade'" width="400px" @close="close">
    <div class="uform">
      <PInput label="Nome" placeholder="Ex: Secretaria de TI" v-model="form.name" :error="errors.name" />
      <PSelect label="Tipo" placeholder="Selecione" :options="UNIT_TYPE_OPTIONS" v-model="form.type" :error="errors.type" />
      <PSelect label="Unidade superior" placeholder="Nenhuma (raiz)" :options="parentOptions" v-model="form.parent" />
    </div>
    <template #footer>
      <PButton variant="secondary" size="sm" @click="close">Cancelar</PButton>
      <PButton size="sm" @click="submit">{{ isEdit ? 'Salvar alterações' : 'Criar unidade' }}</PButton>
    </template>
  </PDrawer>
</template>

<style scoped>
.uform { display: flex; flex-direction: column; gap: 14px; }
</style>
