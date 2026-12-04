<script setup lang="ts">
import { computed, onMounted, ref, watchEffect } from 'vue'
import { useRoute } from 'vue-router'
import { setBreadcrumb } from '@/composables/useBreadcrumb'
import { TRANSFER_STATUS_LABELS, TRANSFER_TYPE_LABELS } from '@/data/enums'
import { transfers, loadTransfer, type TransferRecord, getAvailableActions, todosTermosProntos, getNextAction, approveTransfer, sendTransfer, receiveTransfer, isHalted } from '@/store/transferActions'
import { units, loadUnits, loadLocations } from '@/store/orgCache'
import { loadEntityAudit, entityAuditEntries } from '@/store/auditActions'
import { transferStatusVariant } from '@/utils/status'
import { pushToast } from '@/composables/useToast'
import PBadge from '@/components/ui/PBadge.vue'
import PButton from '@/components/ui/PButton.vue'
import PDropdown from '@/components/ui/PDropdown.vue'
import PTabs from '@/components/ui/PTabs.vue'
import PTimeline from '@/components/ui/PTimeline.vue'
import PAlert from '@/components/ui/PAlert.vue'
import AppIcon from '@/components/icons/AppIcon.vue'
import TransferProgressStepper from '@/components/transfers/TransferProgressStepper.vue'
import TransferReasonDrawer, { type ReasonKind } from '@/components/transfers/TransferReasonDrawer.vue'
import TransferDocumentPanel from '@/components/transfers/TransferDocumentPanel.vue'

const route = useRoute()

const transfer = computed<TransferRecord | undefined>(() => transfers.find((t) => t.id === route.params.id))
const nextAction = computed(() => (transfer.value ? getNextAction(transfer.value) : null))

onMounted(async () => {
  await Promise.all([loadUnits(), loadLocations()])
  await loadTransfer(Number(route.params.id))
  if (transfer.value?.status === 'EM_TRANSITO' && !todosTermosProntos(transfer.value)) tab.value = 'documento'
  if (transfer.value) await loadEntityAudit('Transferencia', transfer.value.apiId)
})

watchEffect(() => {
  if (!transfer.value) return
  setBreadcrumb([
    { label: 'Transferências', to: '/transferencias' },
    { label: transfer.value.id },
  ])
})

const tab = ref('visao-geral')
const tabs = computed(() => [
  { label: 'Visão geral', value: 'visao-geral' },
  { label: `Itens (${transfer.value?.items.length ?? 0})`, value: 'itens' },
  { label: 'Documento', value: 'documento' },
  { label: 'Auditoria', value: 'auditoria' },
])

const actions = computed(() => (transfer.value ? getAvailableActions(transfer.value) : []))
const primaryAction = computed(() => actions.value.find((a) => a.primary))
const secondaryActions = computed(() => actions.value.filter((a) => !a.primary))

const reasonOpen = ref(false)
const reasonKind = ref<ReasonKind | null>(null)

async function onAction(value: string) {
  const t = transfer.value
  if (!t) return
  if (value === 'aprovar') {
    await approveTransfer(t)
    pushToast(`Transferência ${t.id} aprovada.`, { variant: 'success' })
  } else if (value === 'enviar') {
    await sendTransfer(t)
    pushToast(`Itens da transferência ${t.id} marcados como enviados.`, { variant: 'success' })
  } else if (value === 'receber') {
    try {
      await receiveTransfer(t)
      pushToast(`Recebimento da transferência ${t.id} confirmado. O chamado vinculado foi encerrado.`, { variant: 'success', title: 'Transferência concluída' })
    } catch (e) {
      tab.value = 'documento'
      pushToast(e instanceof Error ? e.message : 'Falha ao confirmar o recebimento.', { variant: 'error' })
    }
  } else if (value === 'recusar' || value === 'cancelar') {
    reasonKind.value = value
    reasonOpen.value = true
  }
}

function unitHref(name: string) {
  const u = units.find((unit) => unit.name === name)
  return u ? `/organizacao?unidade=${u.id}` : '/organizacao'
}
</script>

<template>
  <div v-if="transfer" class="trd">
    <header class="trd__header">
      <div class="trd__text">
        <div class="trd__title-row">
          <h1>{{ transfer.id }}</h1>
          <PBadge :variant="transferStatusVariant(transfer.status)">{{ TRANSFER_STATUS_LABELS[transfer.status] }}</PBadge>
        </div>
        <p class="trd__sub">
          {{ transfer.items.length }} {{ transfer.items.length === 1 ? 'item' : 'itens' }} · Solicitada por {{ transfer.requester }} em {{ transfer.date }}
        </p>
      </div>
      <div v-if="actions.length" class="trd__actions">
        <PButton v-if="primaryAction" size="sm" @click="onAction(primaryAction.value)">{{ primaryAction.label }}</PButton>
        <PDropdown v-if="secondaryActions.length" :items="secondaryActions" @select="onAction">
          <template #trigger>
            <PButton variant="secondary" size="sm">Mais ações ▾</PButton>
          </template>
        </PDropdown>
      </div>
    </header>

    <div class="trd__panel">
      <TransferProgressStepper :transfer="transfer" />
    </div>

    <PAlert v-if="isHalted(transfer) && transfer.haltReason" :variant="transfer.status === 'RECUSADA' ? 'error' : 'neutral'" :title="transfer.status === 'RECUSADA' ? 'Motivo da recusa' : 'Motivo do cancelamento'">
      {{ transfer.haltReason }}
    </PAlert>

    <PAlert v-else-if="nextAction" variant="info">
      Próxima ação: <strong>{{ nextAction.label }}</strong> — responsável: <strong>{{ nextAction.responsible }}</strong>
    </PAlert>

    <!-- Relações contextuais -->
    <div class="trd__relations">
      <RouterLink :to="unitHref(transfer.destination)" class="trd__relation">
        <AppIcon name="building" :size="15" />
        <div><span>Destino</span><strong>{{ transfer.destination }}</strong></div>
      </RouterLink>
      <button class="trd__relation" @click="tab = 'itens'">
        <AppIcon name="inventory" :size="15" />
        <div><span>Itens</span><strong>{{ transfer.items.length }} nesta transferência</strong></div>
      </button>
      <RouterLink v-if="transfer.ticketApiId" :to="`/chamados/${transfer.ticketApiId}`" class="trd__relation">
        <AppIcon name="ticket" :size="15" />
        <div><span>Chamado</span><strong>#{{ transfer.ticketApiId }}</strong></div>
      </RouterLink>
      <button class="trd__relation" @click="tab = 'documento'">
        <AppIcon :name="transfer.document?.ready ? 'check' : 'flag'" :size="15" />
        <div>
          <span>Termo de transferência</span>
          <strong>{{ !transfer.document ? 'Pendente' : transfer.document.ready ? (transfer.document.origin === 'GERADO' ? 'Assinado' : 'Digitalizado') : 'Aguardando assinatura' }}</strong>
        </div>
      </button>
      <RouterLink :to="`/auditoria?entidade=Transferencia&id=${transfer.id}`" class="trd__relation">
        <AppIcon name="audit" :size="15" />
        <div><span>Auditoria</span><strong>Ver trilha</strong></div>
      </RouterLink>
    </div>

    <div class="trd__tabs-wrap">
      <PTabs v-model="tab" :tabs="tabs" class="trd__tabs" />
    </div>

    <section v-if="tab === 'visao-geral'" class="trd__content">
      <div class="trd__data-grid">
        <div class="trd__data"><span>Solicitante</span><strong>{{ transfer.requester }}</strong></div>
        <div class="trd__data"><span>Destino</span><strong>{{ transfer.destination }}</strong></div>
        <div class="trd__data"><span>Tipo</span><strong>{{ TRANSFER_TYPE_LABELS[transfer.tipo] }}</strong></div>
<div class="trd__data"><span>Quantidade de itens</span><strong>{{ transfer.items.length }}</strong></div>
        <div class="trd__data"><span>Data da solicitação</span><strong>{{ transfer.date }}</strong></div>
        <div class="trd__data"><span>Responsável atual</span><strong>{{ transfer.responsible }}</strong></div>
        <div class="trd__data"><span>Última atualização</span><strong>{{ transfer.updatedAt }}</strong></div>
      </div>
    </section>

    <section v-else-if="tab === 'itens'" class="trd__content">
      <ul class="trd__item-list">
        <li v-for="ref in transfer.items" :key="ref.itemId">
          <RouterLink :to="`/inventario/${ref.itemId}`" class="trd__item-row">
            <div>
              <strong>{{ ref.itemLabel }}</strong>
              <span>Patrimônio {{ ref.itemId }}<template v-if="ref.destination"> · Destino: {{ ref.destination }}</template></span>
              <span v-if="ref.papel === 'ENTREGUE' && ref.substitutes" class="trd__substitution">Entra no lugar de {{ ref.substitutes }}</span>
              <span v-if="ref.papel === 'RECOLHIDO' && ref.replacedBy" class="trd__substitution">Sai por causa da troca por {{ ref.replacedBy }}</span>
            </div>
          </RouterLink>
        </li>
      </ul>
    </section>

    <section v-else-if="tab === 'documento'" class="trd__content">
      <TransferDocumentPanel :transfer="transfer" />
    </section>

    <section v-else-if="tab === 'auditoria'" class="trd__content">
      <PTimeline v-if="entityAuditEntries.length" :items="entityAuditEntries.map((e) => ({ title: e.action, description: e.description, timestamp: e.timestamp, variant: 'neutral' as const }))" />
      <p v-else class="trd__content--empty">Nenhum evento de auditoria para esta transferência ainda.</p>
    </section>

    <TransferReasonDrawer :open="reasonOpen" :kind="reasonKind" :transfer="transfer" @close="reasonOpen = false" />
  </div>
</template>

<style scoped>
.trd__substitution { color: var(--color-primary-600); font-weight: 500; }
.trd { display: flex; flex-direction: column; gap: 16px; }

.trd__header { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; flex-wrap: wrap; }
.trd__title-row { display: flex; align-items: center; gap: 10px; }
.trd__title-row h1 { margin: 0; font-family: var(--font-mono); }
.trd__sub { margin: 4px 0 0; font-size: 13px; color: var(--color-text-secondary); }
.trd__actions { display: flex; gap: 8px; flex-shrink: 0; }

.trd__panel { background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-md); padding: 18px; overflow-x: auto; }

.trd__relations { display: grid; grid-template-columns: repeat(auto-fit, minmax(160px, 1fr)); gap: 10px; }
.trd__relation {
  display: flex; align-items: center; gap: 10px;
  padding: 10px 12px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  text-decoration: none;
  cursor: pointer;
  text-align: left;
  font-family: var(--font-sans);
}
.trd__relation:hover { border-color: var(--color-primary-400); }
.trd__relation svg { color: var(--color-text-muted); flex-shrink: 0; }
.trd__relation div { display: flex; flex-direction: column; min-width: 0; }
.trd__relation span { font-size: 11px; color: var(--color-text-muted); }
.trd__relation strong { font-size: 13px; color: var(--color-text-primary); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.trd__tabs-wrap { overflow-x: auto; }
.trd__tabs { min-width: max-content; }

.trd__content { background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-md); padding: 18px; }
.trd__content--empty { margin: 0; font-size: 13px; color: var(--color-text-secondary); }

.trd__data-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 16px; }
.trd__data { display: flex; flex-direction: column; gap: 4px; }
.trd__data span { font-size: 11.5px; color: var(--color-text-muted); text-transform: uppercase; letter-spacing: 0.03em; }
.trd__data strong { font-size: 13.5px; color: var(--color-text-primary); }

.trd__item-list { list-style: none; margin: 0; padding: 0; }
.trd__item-row {
  display: flex; align-items: center; justify-content: space-between; gap: 10px;
  padding: 10px 4px;
  border-bottom: 1px solid var(--color-border);
  text-decoration: none;
}
.trd__item-list li:last-child .trd__item-row { border-bottom: none; }
.trd__item-row:hover { background: var(--color-background); }
.trd__item-row div { display: flex; flex-direction: column; }
.trd__item-row strong { font-size: 13px; color: var(--color-text-primary); }
.trd__item-row span { font-size: 11.5px; color: var(--color-text-muted); }

@media (max-width: 767px) {
  .trd__header { flex-direction: column; align-items: stretch; }
  .trd__actions { width: 100%; }
  .trd__actions .p-btn { flex: 1; }
}
</style>
