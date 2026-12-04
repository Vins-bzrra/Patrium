<script setup lang="ts">
import { computed, reactive, watch } from 'vue'
import type { OrgLocation } from '@/store/orgActions'
import { createLocation, updateLocation } from '@/store/orgActions'
import { pushToast } from '@/composables/useToast'
import PDrawer from '@/components/ui/PDrawer.vue'
import PButton from '@/components/ui/PButton.vue'
import PInput from '@/components/ui/PInput.vue'

const props = defineProps<{ open: boolean; location?: OrgLocation | null }>()
const emit = defineEmits<{ close: []; saved: [id: string] }>()

const form = reactive({ name: '', description: '' })
const errors = reactive<Record<string, string>>({})
const isEdit = computed(() => !!props.location)

watch(
  () => props.open,
  (isOpen) => {
    if (!isOpen) return
    form.name = props.location?.name ?? ''
    form.description = props.location?.description ?? ''
    Object.keys(errors).forEach((k) => delete errors[k])
  },
)

function validate(): boolean {
  if (!form.name.trim()) {
    errors.name = 'Informe o nome da localização.'
    return false
  }
  delete errors.name
  return true
}

async function submit() {
  if (!validate()) return
  const data = { name: form.name.trim(), description: form.description.trim() || undefined }
  if (props.location) {
    await updateLocation(props.location, data)
    pushToast(`Localização "${data.name}" atualizada.`, { variant: 'success' })
    emit('saved', props.location.id)
  } else {
    const created = await createLocation(data)
    pushToast(`Localização "${data.name}" criada.`, { variant: 'success', title: 'Localização criada' })
    emit('saved', created.id)
  }
  emit('close')
}

function close() {
  emit('close')
}
</script>

<template>
  <PDrawer :open="open" :title="isEdit ? 'Editar localização' : 'Nova localização'" width="380px" @close="close">
    <div class="lform">
      <PInput label="Nome" placeholder="Ex: Depósito Central" v-model="form.name" :error="errors.name" />
      <PInput label="Descrição (opcional)" placeholder="Ex: Térreo do bloco administrativo" v-model="form.description" />
    </div>
    <template #footer>
      <PButton variant="secondary" size="sm" @click="close">Cancelar</PButton>
      <PButton size="sm" @click="submit">{{ isEdit ? 'Salvar alterações' : 'Criar localização' }}</PButton>
    </template>
  </PDrawer>
</template>

<style scoped>
.lform { display: flex; flex-direction: column; gap: 14px; }
</style>
