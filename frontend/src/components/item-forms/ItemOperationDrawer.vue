<script setup lang="ts">
import { computed, reactive, watch } from 'vue'
import { MOTIVO_BAIXA_OPTIONS, MOTIVO_BAIXA_LABELS, type MotivoBaixa } from '@/data/enums'
import type { InventoryItem } from '@/store/inventoryActions'
import {
  changeUnit,
  changeLocation,
  startMaintenance,
  endMaintenance,
  returnItem,
  registerLoan,
  assignResponsible,
  writeOffItem,
} from '@/store/inventoryActions'
import { units, locations } from '@/store/orgCache'
import { createTransfer } from '@/store/transferActions'
import { pushToast } from '@/composables/useToast'
import PDrawer from '@/components/ui/PDrawer.vue'
import PButton from '@/components/ui/PButton.vue'
import PInput from '@/components/ui/PInput.vue'
import PSelect from '@/components/ui/PSelect.vue'
import PAlert from '@/components/ui/PAlert.vue'

export type OperationKind =
  | 'transferir'
  | 'unidade'
  | 'localizacao'
  | 'manutencao'
  | 'retirar-manutencao'
  | 'devolver'
  | 'emprestimo'
  | 'atribuir'
  | 'baixa'

const props = defineProps<{ open: boolean; kind: OperationKind | null; item: InventoryItem | null }>()
const emit = defineEmits<{ close: [] }>()

const unitOptions = computed(() => units.filter((u) => u.active).map((u) => u.name))
const locationOptions = computed(() => locations.filter((l) => l.active).map((l) => l.name))

const form = reactive({ unit: '', location: '', assignee: '', reason: '', note: '' })
const errors = reactive<Record<string, string>>({})
const step = reactive({ value: 'form' as 'form' | 'confirm' })

watch(
  () => props.open,
  (isOpen) => {
    if (isOpen) {
      Object.assign(form, { unit: '', location: '', assignee: '', reason: '', note: '' })
      Object.keys(errors).forEach((k) => delete errors[k])
      step.value = 'form'
    }
  },
)

const titles: Record<OperationKind, string> = {
  transferir: 'Transferir item',
  unidade: 'Alterar unidade/setor',
  localizacao: 'Alterar localização',
  manutencao: 'Colocar em manutenção',
  'retirar-manutencao': 'Retirar de manutenção',
  devolver: 'Registrar devolução',
  emprestimo: 'Registrar empréstimo',
  atribuir: 'Atribuir responsável',
  baixa: 'Dar baixa no item',
}

const title = computed(() => (props.kind ? titles[props.kind] : ''))

function validate(): boolean {
  const next: Record<string, string> = {}
  const k = props.kind
  if (k === 'transferir' && !form.unit) next.unit = 'Selecione a unidade de destino.'
  if (k === 'unidade' && !form.unit) next.unit = 'Selecione a nova unidade.'
  if (k === 'localizacao' && !form.location.trim()) next.location = 'Informe a nova localização.'
  if (k === 'emprestimo' && !form.assignee.trim()) next.assignee = 'Informe para quem o item está sendo emprestado.'
  if (k === 'atribuir' && !form.assignee.trim()) next.assignee = 'Informe o responsável pelo item.'
  if (k === 'baixa') {
    if (!form.reason) next.reason = 'Selecione o motivo da baixa.'
    if (form.reason === 'OUTRO' && !form.note.trim()) next.note = 'Descreva o motivo.'
  }
  Object.keys(errors).forEach((key) => delete errors[key])
  Object.assign(errors, next)
  return Object.keys(next).length === 0
}

async function execute() {
  try {
    await run()
  } catch (e) {
    pushToast(e instanceof Error ? e.message : 'Não foi possível concluir a operação.', { variant: 'error' })
  }
}

async function run() {
  const item = props.item
  if (!item || !props.kind) return
  switch (props.kind) {
    case 'transferir': {
      const id = await createTransfer({ itemApiIds: [item.apiId], destinationUnitName: form.unit, destinationLocationName: item.location, reason: 'Transferência de item' })
      pushToast(`Transferência ${id} solicitada para ${form.unit}. Aguardando aprovação.`, { variant: 'success', title: 'Transferência solicitada' })
      break
    }
    case 'unidade':
      await changeUnit(item, form.unit)
      pushToast(`Unidade do item ${item.id} alterada para ${form.unit}.`, { variant: 'success' })
      break
    case 'localizacao':
      await changeLocation(item, form.location.trim())
      pushToast(`Localização do item ${item.id} alterada.`, { variant: 'success' })
      break
    case 'manutencao':
      await startMaintenance(item)
      pushToast(`Item ${item.id} colocado em manutenção.`, { variant: 'success' })
      break
    case 'retirar-manutencao':
      await endMaintenance(item)
      pushToast(`Item ${item.id} retirado de manutenção.`, { variant: 'success' })
      break
    case 'devolver':
      await returnItem(item)
      pushToast(`Devolução do item ${item.id} registrada.`, { variant: 'success' })
      break
    case 'emprestimo':
      await registerLoan(item, form.assignee.trim())
      pushToast(`Empréstimo do item ${item.id} registrado para ${form.assignee.trim()}.`, { variant: 'success' })
      break
    case 'atribuir':
      await assignResponsible(item, form.assignee.trim())
      pushToast(`${form.assignee.trim()} agora é responsável pelo item ${item.id}.`, { variant: 'success' })
      break
    case 'baixa':
      await writeOffItem(item, form.reason, form.note.trim())
      pushToast(`Item ${item.id} baixado (${MOTIVO_BAIXA_LABELS[form.reason as MotivoBaixa]}).`, { variant: 'success', title: 'Baixa registrada' })
      break
  }
  emit('close')
}

function submit() {
  if (!validate()) return
  if (props.kind === 'baixa') {
    step.value = 'confirm'
    return
  }
  execute()
}

function close() {
  emit('close')
}
</script>

<template>
  <PDrawer :open="open" :title="title" width="400px" @close="close">
    <div v-if="item" class="op-form">
      <!-- Transferir -->
      <template v-if="kind === 'transferir'">
        <p class="op-form__desc">O item será movido para a nova unidade após aprovação do responsável de destino.</p>
        <PSelect label="Unidade de destino" placeholder="Selecione" :options="unitOptions.filter((u) => u !== item!.unit).map((u) => ({ label: u, value: u }))" v-model="form.unit" :error="errors.unit" />
      </template>

      <!-- Alterar unidade -->
      <template v-else-if="kind === 'unidade'">
        <p class="op-form__desc">Use esta opção para corrigir o cadastro quando a unidade registrada estiver incorreta. Não gera fluxo de aprovação.</p>
        <PSelect label="Nova unidade" placeholder="Selecione" :options="unitOptions.filter((u) => u !== item!.unit).map((u) => ({ label: u, value: u }))" v-model="form.unit" :error="errors.unit" />
      </template>

      <!-- Alterar localização -->
      <template v-else-if="kind === 'localizacao'">
        <p class="op-form__desc">Localização atual: <strong>{{ item.location }}</strong></p>
        <PSelect label="Nova localização" placeholder="Selecione" :options="locationOptions.filter((l) => l !== item!.location).map((l) => ({ label: l, value: l }))" v-model="form.location" :error="errors.location" />
      </template>

      <!-- Manutenção -->
      <template v-else-if="kind === 'manutencao'">
        <p class="op-form__desc">O item deixará de aparecer como disponível ou em uso enquanto estiver em manutenção.</p>
      </template>
      <template v-else-if="kind === 'retirar-manutencao'">
        <p class="op-form__desc">O item voltará ao status "Ativo".</p>
      </template>

      <!-- Devolver -->
      <template v-else-if="kind === 'devolver'">
        <p class="op-form__desc">
          Responsável atual: <strong>{{ item.assignedTo ?? 'Nenhum' }}</strong>.
          O item ficará sem responsável atribuído e disponível para uso.
        </p>
      </template>

      <!-- Empréstimo -->
      <template v-else-if="kind === 'emprestimo'">
        <PInput label="Emprestado para" placeholder="Nome do responsável" v-model="form.assignee" :error="errors.assignee" />
      </template>

      <!-- Atribuir responsável -->
      <template v-else-if="kind === 'atribuir'">
        <PInput label="Responsável" placeholder="Nome do responsável" v-model="form.assignee" :error="errors.assignee" />
      </template>

      <!-- Baixa -->
      <template v-else-if="kind === 'baixa'">
        <template v-if="step.value === 'form'">
          <PAlert variant="warning" title="Ação permanente">
            Dar baixa remove o item da operação ativa do inventário.
          </PAlert>
          <PSelect label="Motivo da baixa" placeholder="Selecione o motivo" :options="MOTIVO_BAIXA_OPTIONS" v-model="form.reason" :error="errors.reason" />
          <PInput :label="form.reason === 'OUTRO' ? 'Descreva o motivo' : 'Observação (opcional)'" placeholder="Detalhes adicionais" v-model="form.note" :error="errors.note" />
        </template>
        <template v-else>
          <PAlert variant="error" title="Confirme a baixa do item">
            O patrimônio <strong>{{ item.id }} — {{ item.brand }} {{ item.model }}</strong> deixará de aparecer como disponível, em uso ou passível de transferência e empréstimo.
            O histórico e os registros de auditoria do item serão mantidos, mas esta ação não pode ser desfeita por um usuário comum.
          </PAlert>
          <p class="op-form__desc">Motivo: <strong>{{ MOTIVO_BAIXA_LABELS[form.reason as MotivoBaixa] }}</strong><span v-if="form.note"> — {{ form.note }}</span></p>
        </template>
      </template>
    </div>

    <template #footer>
      <PButton variant="secondary" size="sm" @click="close">Cancelar</PButton>
      <PButton
        v-if="!(kind === 'baixa' && step.value === 'confirm')"
        size="sm"
        :variant="kind === 'baixa' ? 'danger' : 'primary'"
        @click="submit"
      >
        {{ kind === 'baixa' ? 'Continuar' : 'Confirmar' }}
      </PButton>
      <PButton v-else size="sm" variant="danger" @click="execute">Confirmar baixa</PButton>
    </template>
  </PDrawer>
</template>

<style scoped>
.op-form { display: flex; flex-direction: column; gap: 14px; }
.op-form__desc { margin: 0; font-size: 13px; color: var(--color-text-secondary); line-height: 1.5; }
</style>
