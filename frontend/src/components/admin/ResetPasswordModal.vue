<script setup lang="ts">
import { isStrongPassword, PASSWORD_RULE_MESSAGE } from '@/utils/password'
import { reactive, watch } from 'vue'
import type { AppUser } from '@/store/userActions'
import { resetPassword } from '@/store/userActions'
import { pushToast } from '@/composables/useToast'
import PModal from '@/components/ui/PModal.vue'
import PButton from '@/components/ui/PButton.vue'
import PAlert from '@/components/ui/PAlert.vue'
import PInput from '@/components/ui/PInput.vue'

const props = defineProps<{ open: boolean; user: AppUser | null }>()
const emit = defineEmits<{ close: [] }>()

const form = reactive({ newPassword: '' })
const errors = reactive<Record<string, string>>({})

watch(
  () => props.open,
  (isOpen) => {
    if (!isOpen) return
    form.newPassword = ''
    Object.keys(errors).forEach((k) => delete errors[k])
  },
)

async function confirm() {
  if (!props.user) return
  if (!form.newPassword.trim()) {
    errors.newPassword = 'Informe a nova senha.'
    return
  }
  if (!isStrongPassword(form.newPassword.trim())) {
    errors.newPassword = PASSWORD_RULE_MESSAGE
    return
  }
  try {
    await resetPassword(props.user, form.newPassword.trim())
    pushToast(`Senha de ${props.user.name} redefinida.`, { variant: 'success' })
    emit('close')
  } catch (e) {
    pushToast(e instanceof Error ? e.message : 'Não foi possível redefinir a senha.', { variant: 'error' })
  }
}
</script>

<template>
  <PModal :open="open" title="Resetar senha" size="sm" @close="emit('close')">
    <div v-if="user" class="reset-form">
      <PAlert variant="info">{{ user.name }} precisará usar a nova senha no próximo acesso.</PAlert>
      <PInput label="Nova senha" type="password" v-model="form.newPassword" :error="errors.newPassword" />
    </div>
    <template #footer>
      <PButton variant="secondary" size="sm" @click="emit('close')">Cancelar</PButton>
      <PButton size="sm" @click="confirm">Resetar senha</PButton>
    </template>
  </PModal>
</template>

<style scoped>
.reset-form { display: flex; flex-direction: column; gap: 14px; }
</style>
