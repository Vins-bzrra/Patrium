<script setup lang="ts">
import { isStrongPassword, PASSWORD_RULE_MESSAGE } from '@/utils/password'
import { computed, reactive, watch } from 'vue'
import { USER_ROLE_LABELS, type UserRole } from '@/data/enums'
import { units, loadUnits } from '@/store/orgCache'
import PAlert from '@/components/ui/PAlert.vue'
import { createUser, isDuplicateRegistration } from '@/store/userActions'
import { pushToast } from '@/composables/useToast'
import PDrawer from '@/components/ui/PDrawer.vue'
import PButton from '@/components/ui/PButton.vue'
import PInput from '@/components/ui/PInput.vue'
import PSelect from '@/components/ui/PSelect.vue'

const props = defineProps<{ open: boolean }>()
const emit = defineEmits<{ close: []; created: [] }>()

const ROLE_OPTIONS = (['USER', 'OPERATOR', 'ADMIN'] as UserRole[]).map((r) => ({ label: USER_ROLE_LABELS[r], value: r }))

const form = reactive({ name: '', lastName: '', registration: '', password: '', role: '' as UserRole | '', unitId: '' })
const unitOptions = computed(() => units.filter((u) => u.active).map((u) => ({ label: u.name, value: u.id })))
const unitRequired = computed(() => form.role === 'USER')
const errors = reactive<Record<string, string>>({})

watch(
  () => props.open,
  (isOpen) => {
    if (!isOpen) return
    form.name = ''
    form.lastName = ''
    form.registration = ''
    form.password = ''
    form.role = ''
    form.unitId = ''
    Object.keys(errors).forEach((k) => delete errors[k])
    loadUnits().catch(() => {})
  },
)

function validate(): boolean {
  const next: Record<string, string> = {}
  if (!form.name.trim()) next.name = 'Informe o nome.'
  if (!form.registration.trim()) next.registration = 'Informe a matrícula.'
  else if (isDuplicateRegistration(form.registration)) next.registration = 'Já existe um usuário com esta matrícula.'
  if (!form.password.trim()) next.password = 'Informe uma senha inicial.'
  else if (!isStrongPassword(form.password)) next.password = PASSWORD_RULE_MESSAGE
  if (!form.role) next.role = 'Selecione o papel do usuário.'
  if (unitRequired.value && !form.unitId) next.unitId = 'Usuário externo precisa de uma unidade.'
  Object.keys(errors).forEach((k) => delete errors[k])
  Object.assign(errors, next)
  return Object.keys(next).length === 0
}

async function submit() {
  if (!validate()) return
  try {
    await createUser({
      name: form.name,
      lastName: form.lastName,
      registration: form.registration,
      password: form.password,
      role: form.role as UserRole,
      unitId: form.unitId ? Number(form.unitId) : null,
    })
  } catch (e) {
    pushToast(e instanceof Error ? e.message : 'Falha ao cadastrar o usuário.', { variant: 'error' })
    return
  }
  pushToast(`Usuário ${form.name} cadastrado.`, { variant: 'success', title: 'Usuário criado' })
  emit('created')
  emit('close')
}

function close() {
  emit('close')
}
</script>

<template>
  <PDrawer :open="open" title="Novo usuário" width="380px" @close="close">
    <div class="uform">
      <PInput label="Nome" placeholder="Ex: Maria" v-model="form.name" :error="errors.name" />
      <PInput label="Sobrenome" placeholder="Ex: Fernandes" v-model="form.lastName" />
      <PInput label="Matrícula" placeholder="Ex: MAT-0088" v-model="form.registration" :error="errors.registration" />
      <PInput label="Senha inicial" type="password" v-model="form.password" :error="errors.password" />
      <PSelect label="Papel" placeholder="Selecione" :options="ROLE_OPTIONS" v-model="form.role" :error="errors.role" />
      <PSelect
        :label="unitRequired ? 'Unidade' : 'Unidade (opcional)'"
        placeholder="Selecione"
        :options="unitOptions"
        v-model="form.unitId"
        :error="errors.unitId"
      />
      <PAlert v-if="unitRequired" variant="info">
        O usuário externo só abre chamados para esta unidade e só pode relacionar itens dela.
      </PAlert>
    </div>
    <template #footer>
      <PButton variant="secondary" size="sm" @click="close">Cancelar</PButton>
      <PButton size="sm" @click="submit">Cadastrar usuário</PButton>
    </template>
  </PDrawer>
</template>

<style scoped>
.uform { display: flex; flex-direction: column; gap: 14px; }
</style>
