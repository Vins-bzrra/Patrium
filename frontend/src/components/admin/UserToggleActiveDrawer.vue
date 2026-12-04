<script setup lang="ts">
import { computed, reactive, watch } from 'vue'
import type { AppUser } from '@/store/userActions'
import { inactivateUser, reactivateUser } from '@/store/userActions'
import { pushToast } from '@/composables/useToast'
import PDrawer from '@/components/ui/PDrawer.vue'
import PButton from '@/components/ui/PButton.vue'
import PInput from '@/components/ui/PInput.vue'
import PAlert from '@/components/ui/PAlert.vue'

const props = defineProps<{ open: boolean; user: AppUser | null }>()
const emit = defineEmits<{ close: [] }>()

const form = reactive({ reason: '' })
const errors = reactive<Record<string, string>>({})

watch(
  () => props.open,
  (isOpen) => {
    if (!isOpen) return
    form.reason = ''
    Object.keys(errors).forEach((k) => delete errors[k])
  },
)

const willActivate = computed(() => !!props.user && !props.user.active)

async function submit() {
  const user = props.user
  if (!user) return
  if (willActivate.value) {
    await reactivateUser(user, form.reason.trim())
    pushToast(`Usuário ${user.name} reativado.`, { variant: 'success' })
  } else {
    if (!form.reason.trim()) {
      errors.reason = 'Informe o motivo.'
      return
    }
    await inactivateUser(user, form.reason.trim())
    pushToast(`Usuário ${user.name} inativado.`, { variant: 'success' })
  }
  emit('close')
}

function close() {
  emit('close')
}
</script>

<template>
  <PDrawer :open="open" :title="willActivate ? 'Reativar usuário' : 'Inativar usuário'" width="380px" @close="close">
    <div v-if="user" class="utoggle">
      <PAlert :variant="willActivate ? 'info' : 'warning'">
        <template v-if="willActivate">O usuário {{ user.name }} voltará a ter acesso ao sistema com o papel {{ user.role }}.</template>
        <template v-else>{{ user.name }} perderá acesso ao sistema imediatamente.</template>
      </PAlert>
      <PInput :label="willActivate ? 'Motivo da reativação (opcional)' : 'Motivo da inativação'" placeholder="Descreva o motivo" v-model="form.reason" :error="errors.reason" />
    </div>
    <template #footer>
      <PButton variant="secondary" size="sm" @click="close">Cancelar</PButton>
      <PButton size="sm" :variant="willActivate ? 'primary' : 'danger'" @click="submit">{{ willActivate ? 'Reativar' : 'Inativar' }}</PButton>
    </template>
  </PDrawer>
</template>

<style scoped>
.utoggle { display: flex; flex-direction: column; gap: 14px; }
</style>
