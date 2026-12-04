<script setup lang="ts">
import { computed, reactive, watch } from 'vue'
import { categories, type ItemCategory, createCategory, updateCategory, categoryDescendantIds } from '@/store/orgActions'
import { pushToast } from '@/composables/useToast'
import PDrawer from '@/components/ui/PDrawer.vue'
import PButton from '@/components/ui/PButton.vue'
import PInput from '@/components/ui/PInput.vue'
import PSelect from '@/components/ui/PSelect.vue'

const props = defineProps<{ open: boolean; category?: ItemCategory | null; defaultParent?: string }>()
const emit = defineEmits<{ close: []; saved: [id: string] }>()

const form = reactive({ name: '', parent: '' })
const errors = reactive<Record<string, string>>({})
const isEdit = computed(() => !!props.category)

watch(
  () => props.open,
  (isOpen) => {
    if (!isOpen) return
    if (props.category) {
      form.name = props.category.name
      form.parent = props.category.parent ?? ''
    } else {
      form.name = ''
      form.parent = props.defaultParent ?? ''
    }
    Object.keys(errors).forEach((k) => delete errors[k])
  },
)

const parentOptions = computed(() => {
  const excluded = props.category ? new Set(categoryDescendantIds(props.category.id)) : new Set<string>()
  return categories.filter((c) => !excluded.has(c.id)).map((c) => ({ label: c.name, value: c.id }))
})

function validate(): boolean {
  if (!form.name.trim()) {
    errors.name = 'Informe o nome da categoria.'
    return false
  }
  delete errors.name
  return true
}

async function submit() {
  if (!validate()) return
  const data = { name: form.name.trim(), parent: form.parent || undefined }
  if (props.category) {
    await updateCategory(props.category, data)
    pushToast(`Categoria "${data.name}" atualizada.`, { variant: 'success' })
    emit('saved', props.category.id)
  } else {
    const created = await createCategory(data)
    pushToast(`Categoria "${data.name}" criada.`, { variant: 'success', title: 'Categoria criada' })
    emit('saved', created.id)
  }
  emit('close')
}

function close() {
  emit('close')
}
</script>

<template>
  <PDrawer :open="open" :title="isEdit ? 'Editar categoria' : (defaultParent ? 'Nova subcategoria' : 'Nova categoria')" width="380px" @close="close">
    <div class="cform">
      <PInput label="Nome" placeholder="Ex: Notebook" v-model="form.name" :error="errors.name" />
      <PSelect label="Categoria superior" placeholder="Nenhuma (raiz)" :options="parentOptions" v-model="form.parent" />
    </div>
    <template #footer>
      <PButton variant="secondary" size="sm" @click="close">Cancelar</PButton>
      <PButton size="sm" @click="submit">{{ isEdit ? 'Salvar alterações' : 'Criar categoria' }}</PButton>
    </template>
  </PDrawer>
</template>

<style scoped>
.cform { display: flex; flex-direction: column; gap: 14px; }
</style>
