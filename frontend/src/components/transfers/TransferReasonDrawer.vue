<script setup lang="ts">
import { reactive, watch, computed } from 'vue'
import type { TransferRecord } from '@/store/transferActions'
import { rejectTransfer, cancelTransfer } from '@/store/transferActions'
import { pushToast } from '@/composables/useToast'
import PDrawer from '@/components/ui/PDrawer.vue'
import PButton from '@/components/ui/PButton.vue'
import PInput from '@/components/ui/PInput.vue'
import PAlert from '@/components/ui/PAlert.vue'

export type ReasonKind = 'recusar' | 'cancelar'

const props = defineProps<{ open: boolean; kind: ReasonKind | null; transfer: TransferRecord | null }>()
const emit = defineEmits<{ close: [] }>()

const form = reactive({ reason: '' })
const errors = reactive<Record<string, string>>({})
const step = reactive({ value: 'form' as 'form' | 'confirm' })

watch(
  () => props.open,
  (isOpen) => {
    if (isOpen) {
      form.reason = ''
      Object.keys(errors).forEach((k) => delete errors[k])
      step.value = 'form'
    }
  },
)

const title = computed(() => (props.kind === 'recusar' ? 'Recusar transferência' : 'Cancelar transferência'))

function validate(): boolean {
  if (!form.reason.trim()) {
    errors.reason = 'Informe o motivo.'
    return false
  }
  delete errors.reason
  return true
}

function submit() {
  if (!validate()) return
  if (props.kind === 'cancelar') {
    step.value = 'confirm'
    return
  }
  execute()
}

async function execute() {
  const t = props.transfer
  if (!t || !props.kind) return
  if (props.kind === 'recusar') {
    await rejectTransfer(t, form.reason.trim())
    pushToast(`Transferência ${t.id} recusada.`, { variant: 'error', title: 'Transferência recusada' })
  } else {
    await cancelTransfer(t, form.reason.trim())
    pushToast(`Transferência ${t.id} cancelada.`, { variant: 'error', title: 'Transferência cancelada' })
  }
  emit('close')
}

function close() {
  emit('close')
}
</script>

<template>
  <PDrawer :open="open" :title="title" width="400px" @close="close">
    <div v-if="transfer" class="reason-form">
      <template v-if="step.value === 'form'">
        <PAlert v-if="kind === 'recusar'" variant="warning">
          O solicitante será notificado e a transferência será encerrada sem movimentar os itens.
        </PAlert>
        <PAlert v-else variant="warning">
          Cancelar interrompe o fluxo imediatamente. Os {{ transfer.items.length }} item(ns) permanecerão em sua unidade atual.
        </PAlert>
        <PInput
          :label="kind === 'recusar' ? 'Motivo da recusa' : 'Motivo do cancelamento'"
          placeholder="Descreva o motivo"
          v-model="form.reason"
          :error="errors.reason"
        />
      </template>
      <template v-else>
        <PAlert variant="error" title="Confirme o cancelamento">
          A transferência <strong>{{ transfer.id }}</strong> será encerrada e os {{ transfer.items.length }} item(ns) envolvidos continuarão na unidade de origem atual.
          Para mover os itens novamente será necessário abrir uma nova transferência. Esta ação não pode ser desfeita.
        </PAlert>
        <p class="reason-form__desc">Motivo: <strong>{{ form.reason }}</strong></p>
      </template>
    </div>

    <template #footer>
      <PButton variant="secondary" size="sm" @click="close">Voltar</PButton>
      <PButton v-if="!(kind === 'cancelar' && step.value === 'confirm')" size="sm" variant="danger" @click="submit">
        {{ kind === 'cancelar' ? 'Continuar' : 'Recusar transferência' }}
      </PButton>
      <PButton v-else size="sm" variant="danger" @click="execute">Confirmar cancelamento</PButton>
    </template>
  </PDrawer>
</template>

<style scoped>
.reason-form { display: flex; flex-direction: column; gap: 14px; }
.reason-form__desc { margin: 0; font-size: 13px; color: var(--color-text-secondary); }
</style>
