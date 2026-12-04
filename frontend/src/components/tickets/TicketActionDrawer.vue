<script setup lang="ts">
import { computed, reactive, watch } from 'vue'
import type { TicketRecord } from '@/store/ticketActions'
import { assignTicket, holdTicket, resolveTicket, reopenTicket, cancelTicket, addComment } from '@/store/ticketActions'
import { responsibleUsers, loadResponsibleUsers } from '@/store/userActions'
import { pushToast } from '@/composables/useToast'
import PDrawer from '@/components/ui/PDrawer.vue'
import PButton from '@/components/ui/PButton.vue'
import PInput from '@/components/ui/PInput.vue'
import PSelect from '@/components/ui/PSelect.vue'
import PAlert from '@/components/ui/PAlert.vue'

export type TicketActionKind = 'atribuir' | 'aguardar' | 'resolver' | 'reabrir' | 'cancelar'

const props = defineProps<{ open: boolean; kind: TicketActionKind | null; ticket: TicketRecord | null }>()
const emit = defineEmits<{ close: [] }>()

const responsibleOptions = computed(() => responsibleUsers.map((u) => ({ label: `${u.name} (${u.registration})`, value: String(u.apiId) })))

const form = reactive({ responsible: '', text: '' })
const errors = reactive<Record<string, string>>({})
const step = reactive({ value: 'form' as 'form' | 'confirm' })

watch(
  () => props.open,
  (isOpen) => {
    if (isOpen) {
      if (props.kind === 'atribuir') loadResponsibleUsers().catch(() => {})
      form.responsible = ''
      form.text = ''
      Object.keys(errors).forEach((k) => delete errors[k])
      step.value = 'form'
    }
  },
)

const titles: Record<TicketActionKind, string> = {
  atribuir: 'Atribuir responsável',
  aguardar: 'Colocar em aguardando',
  resolver: 'Resolver chamado',
  reabrir: 'Reabrir chamado',
  cancelar: 'Cancelar chamado',
}
const title = computed(() => (props.kind ? titles[props.kind] : ''))

function validate(): boolean {
  const next: Record<string, string> = {}
  if (props.kind === 'atribuir' && !form.responsible) next.responsible = 'Selecione um responsável.'
  if (props.kind === 'aguardar' && !form.text.trim()) next.text = 'Informe o motivo da espera.'
  if (props.kind === 'resolver' && !form.text.trim()) next.text = 'Descreva como o chamado foi resolvido.'
  if (props.kind === 'reabrir' && !form.text.trim()) next.text = 'Informe o motivo da reabertura.'
  if (props.kind === 'cancelar' && !form.text.trim()) next.text = 'Informe o motivo do cancelamento.'
  Object.keys(errors).forEach((k) => delete errors[k])
  Object.assign(errors, next)
  return Object.keys(next).length === 0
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
  try {
    await run()
  } catch (e) {
    pushToast(e instanceof Error ? e.message : 'Não foi possível concluir a ação.', { variant: 'error' })
  }
}

async function run() {
  const t = props.ticket
  if (!t || !props.kind) return
  switch (props.kind) {
    case 'atribuir':
      await assignTicket(t, Number(form.responsible))
      pushToast(`Responsável atribuído ao chamado #${t.id}.`, { variant: 'success' })
      break
    case 'aguardar':
      await addComment(t, form.text.trim())
      await holdTicket(t)
      pushToast(`Chamado #${t.id} em aguardando.`, { variant: 'warning' })
      break
    case 'resolver':
      await resolveTicket(t, form.text.trim())
      pushToast(`Chamado #${t.id} marcado como resolvido.`, { variant: 'success', title: 'Chamado resolvido' })
      break
    case 'reabrir':
      await reopenTicket(t, form.text.trim())
      pushToast(`Chamado #${t.id} reaberto.`, { variant: 'warning' })
      break
    case 'cancelar':
      await cancelTicket(t, form.text.trim())
      pushToast(`Chamado #${t.id} cancelado.`, { variant: 'error', title: 'Chamado cancelado' })
      break
  }
  emit('close')
}

function close() {
  emit('close')
}
</script>

<template>
  <PDrawer :open="open" :title="title" width="400px" @close="close">
    <div v-if="ticket" class="ta-form">
      <template v-if="kind === 'cancelar' && step.value === 'confirm'">
        <PAlert variant="error" title="Confirme o cancelamento">
          O chamado <strong>#{{ ticket.id }} — {{ ticket.title }}</strong> será encerrado sem resolução.
          O solicitante <strong>{{ ticket.requester }}</strong> será notificado. O histórico permanece acessível, mas o chamado só poderá voltar a ser trabalhado se for reaberto manualmente.
        </PAlert>
        <p class="ta-form__desc">Motivo: <strong>{{ form.text }}</strong></p>
      </template>

      <template v-else>
        <template v-if="kind === 'atribuir'">
          <p class="ta-form__desc">
            {{ ticket.responsible ? `Responsável atual: ${ticket.responsible}.` : 'Este chamado ainda não possui responsável.' }}
          </p>
          <PSelect label="Responsável" placeholder="Selecione" :options="responsibleOptions" v-model="form.responsible" :error="errors.responsible" />
        </template>

        <template v-else-if="kind === 'aguardar'">
          <PAlert variant="warning">O chamado sai do atendimento ativo até ser retomado.</PAlert>
          <PInput label="Motivo da espera" placeholder="Ex: aguardando peça, resposta do solicitante..." v-model="form.text" :error="errors.text" />
        </template>

        <template v-else-if="kind === 'resolver'">
          <PInput label="Nota de resolução" placeholder="Descreva o que foi feito para resolver o chamado" v-model="form.text" :error="errors.text" />
        </template>

        <template v-else-if="kind === 'reabrir'">
          <PAlert variant="warning">O chamado passa para o status "Reaberto" e poderá ter o atendimento retomado.</PAlert>
          <PInput label="Motivo da reabertura" placeholder="Por que este chamado precisa ser reaberto?" v-model="form.text" :error="errors.text" />
        </template>

        <template v-else-if="kind === 'cancelar'">
          <PAlert variant="warning">Cancelar encerra o chamado sem resolução. Use quando a solicitação não for mais necessária ou for duplicada.</PAlert>
          <PInput label="Motivo do cancelamento" placeholder="Descreva o motivo" v-model="form.text" :error="errors.text" />
        </template>
      </template>
    </div>

    <template #footer>
      <PButton variant="secondary" size="sm" @click="close">{{ kind === 'cancelar' && step.value === 'confirm' ? 'Voltar' : 'Cancelar' }}</PButton>
      <PButton
        v-if="!(kind === 'cancelar' && step.value === 'confirm')"
        size="sm"
        :variant="kind === 'cancelar' ? 'danger' : 'primary'"
        @click="submit"
      >
        {{ kind === 'cancelar' ? 'Continuar' : 'Confirmar' }}
      </PButton>
      <PButton v-else size="sm" variant="danger" @click="execute">Confirmar cancelamento</PButton>
    </template>
  </PDrawer>
</template>

<style scoped>
.ta-form { display: flex; flex-direction: column; gap: 14px; }
.ta-form__desc { margin: 0; font-size: 13px; color: var(--color-text-secondary); }
</style>
