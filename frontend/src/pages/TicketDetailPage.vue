<script setup lang="ts">
import { computed, onMounted, ref, watchEffect } from 'vue'
import { useRoute } from 'vue-router'
import { setBreadcrumb } from '@/composables/useBreadcrumb'
import { TICKET_STATUS_LABELS, TICKET_PRIORITY_LABELS, TICKET_CATEGORY_LABELS, TRANSFER_STATUS_LABELS } from '@/data/enums'
import { tickets, ticketEvents, loadTicket, loadTicketEvents, type TicketRecord, getAvailableActions, startTicket, closeTicket, addComment } from '@/store/ticketActions'
import { units, loadUnits } from '@/store/orgCache'
import { isExternal } from '@/store/permissions'
import FavoriteToggle from '@/components/tickets/FavoriteToggle.vue'
import { unitItemCount, unitTicketCount, loadOrgCounts } from '@/store/orgActions'
import { ticketStatusVariant, priorityVariant, transferStatusVariant } from '@/utils/status'
import { openTransferDocument } from '@/store/transferActions'
import { signTransferDocument } from '@/api/transfers'
import { items, loadItems } from '@/store/inventoryActions'
import { locations, loadLocations } from '@/store/orgCache'
import TransferCreateDrawer from '@/components/transfers/TransferCreateDrawer.vue'
import { pushToast } from '@/composables/useToast'
import PBadge from '@/components/ui/PBadge.vue'
import PButton from '@/components/ui/PButton.vue'
import PDropdown from '@/components/ui/PDropdown.vue'
import PModal from '@/components/ui/PModal.vue'
import AppIcon from '@/components/icons/AppIcon.vue'
import TicketTimeline from '@/components/tickets/TicketTimeline.vue'
import TicketActionDrawer, { type TicketActionKind } from '@/components/tickets/TicketActionDrawer.vue'

const route = useRoute()

const ticket = computed<TicketRecord | undefined>(() => tickets.find((t) => t.id === route.params.id))
const unit = computed(() => units.find((u) => u.name === ticket.value?.unit))

onMounted(async () => {
  if (!isExternal.value) await Promise.all([loadUnits(), loadOrgCounts()])
  const t = await loadTicket(Number(route.params.id))
  await loadTicketEvents(t)
})

watchEffect(() => {
  if (!ticket.value) return
  setBreadcrumb([
    { label: 'Chamados', to: '/chamados' },
    { label: `#${ticket.value.id}` },
  ])
})

const actions = computed(() => (ticket.value ? getAvailableActions(ticket.value) : []))
const primaryAction = computed(() => actions.value.find((a) => a.primary))
const secondaryActions = computed(() => actions.value.filter((a) => !a.primary))

const actionOpen = ref(false)
const actionKind = ref<TicketActionKind | null>(null)

async function onAction(value: string) {
  const t = ticket.value
  if (!t) return
  try {
    if (value === 'iniciar') {
      await startTicket(t)
      pushToast(`Atendimento do chamado #${t.id} iniciado.`, { variant: 'success' })
      return
    }
    if (value === 'fechar') {
      await closeTicket(t)
      pushToast(`Chamado #${t.id} fechado.`, { variant: 'success' })
      return
    }
  } catch (e) {
    pushToast(e instanceof Error ? e.message : 'Não foi possível concluir a ação.', { variant: 'error' })
    return
  }
  actionKind.value = value as TicketActionKind
  actionOpen.value = true
}

async function onComment(text: string) {
  if (!ticket.value) return
  try {
    await addComment(ticket.value, text)
    pushToast('Comentário adicionado.', { variant: 'success' })
  } catch (e) {
    pushToast(e instanceof Error ? e.message : 'Não foi possível adicionar o comentário.', { variant: 'error' })
  }
}

// O backend só aceita comentários enquanto o chamado não estiver fechado ou cancelado.
const canComment = computed(() => !!ticket.value && !['FECHADO', 'CANCELADO'].includes(ticket.value.status))

const canOpenTransfer = computed(() => !isExternal.value && !!ticket.value && !['FECHADO', 'CANCELADO'].includes(ticket.value.status))
const transferOpen = ref(false)

async function openTransferDrawer() {
  transferOpen.value = true
  // Evita recarregar as listas inteiras (itens/localizações) a cada abertura — isso
  // travava o formulário por reprocessar arrays grandes sempre que o drawer era aberto.
  await Promise.all([items.length ? Promise.resolve() : loadItems(), locations.length ? Promise.resolve() : loadLocations()])
}

async function onTransferCreated() {
  if (!ticket.value) return
  const t = await loadTicket(ticket.value.apiId)
  await loadTicketEvents(t)
}

async function viewTransferDocument(transferApiId: number) {
  try {
    await openTransferDocument(transferApiId)
  } catch (e) {
    pushToast(e instanceof Error ? e.message : 'Falha ao abrir o documento.', { variant: 'error' })
  }
}

function unitHref(name: string) {
  const u = units.find((unit) => unit.name === name)
  return u ? `/organizacao?unidade=${u.id}` : '/organizacao'
}

// Cliente externo assina em nome dele mesmo o termo de uma transferência aberta a partir do
// próprio chamado — sem precisar da tela completa de Transferências, que é só para a equipe interna.
function canSignTransfer(tr: TicketRecord['transfers'][number]) {
  return isExternal.value && tr.status === 'EM_TRANSITO' && tr.document?.origin === 'GERADO' && !tr.document.signed
}

const signTransferOpen = ref(false)
const signingTransferId = ref<number | null>(null)
const signingTransfer = ref(false)

function openSignTransfer(transferApiId: number) {
  signingTransferId.value = transferApiId
  signTransferOpen.value = true
}

async function confirmSignTransfer() {
  if (!signingTransferId.value || !ticket.value) return
  signingTransfer.value = true
  try {
    await signTransferDocument(signingTransferId.value)
    const t = await loadTicket(ticket.value.apiId)
    await loadTicketEvents(t)
    signTransferOpen.value = false
    pushToast('Recebimento assinado.', { variant: 'success' })
  } catch (e) {
    pushToast(e instanceof Error ? e.message : 'Falha ao assinar.', { variant: 'error' })
  } finally {
    signingTransfer.value = false
  }
}
</script>

<template>
  <div v-if="ticket" class="tkd">
    <header class="tkd__header">
      <div class="tkd__text">
        <div class="tkd__title-row">
          <span class="tkd__code">#{{ ticket.id }}</span>
          <FavoriteToggle v-if="isExternal" :ticket-api-id="ticket.apiId" />
          <PBadge :variant="priorityVariant(ticket.priority)">{{ TICKET_PRIORITY_LABELS[ticket.priority] }}</PBadge>
          <PBadge :variant="ticketStatusVariant(ticket.status)">{{ TICKET_STATUS_LABELS[ticket.status] }}</PBadge>
        </div>
        <h1>{{ ticket.title }}</h1>
        <p class="tkd__sub">{{ TICKET_CATEGORY_LABELS[ticket.category] }} · Aberto em {{ ticket.openedAt }}</p>
      </div>
      <div v-if="actions.length || canOpenTransfer" class="tkd__actions">
        <PButton v-if="canOpenTransfer" variant="secondary" size="sm" @click="openTransferDrawer">Abrir transferência</PButton>
        <PButton v-if="primaryAction" size="sm" @click="onAction(primaryAction.value)">{{ primaryAction.label }}</PButton>
        <PDropdown v-if="secondaryActions.length" :items="secondaryActions" @select="onAction">
          <template #trigger>
            <PButton variant="secondary" size="sm">Mais ações ▾</PButton>
          </template>
        </PDropdown>
      </div>
    </header>

    <!-- Relações contextuais -->
    <div class="tkd__relations">
      <RouterLink v-if="ticket.itemId && !isExternal" :to="`/inventario/${ticket.itemId}`" class="tkd__relation">
        <AppIcon name="inventory" :size="15" />
        <div><span>Item</span><strong>Patrimônio {{ ticket.itemId }}{{ ticket.itemLabel ? ` — ${ticket.itemLabel}` : '' }}</strong></div>
      </RouterLink>
      <RouterLink v-if="!isExternal" :to="unitHref(ticket.unit)" class="tkd__relation">
        <AppIcon name="building" :size="15" />
        <div><span>Unidade</span><strong>{{ ticket.unit }}</strong></div>
      </RouterLink>
      <div class="tkd__relation tkd__relation--static">
        <AppIcon name="user" :size="15" />
        <div><span>Solicitante</span><strong>{{ ticket.requester }}</strong></div>
      </div>
      <div class="tkd__relation tkd__relation--static">
        <AppIcon name="user" :size="15" />
        <div><span>Responsável</span><strong>{{ ticket.responsible ?? 'Não atribuído' }}</strong></div>
      </div>
      <RouterLink v-if="!isExternal" :to="`/auditoria?entidade=Chamado&id=${ticket.id}`" class="tkd__relation">
        <AppIcon name="audit" :size="15" />
        <div><span>Auditoria</span><strong>Ver trilha</strong></div>
      </RouterLink>
    </div>

    <!-- Timeline é o centro da experiência -->
    <div class="tkd__layout">
      <section class="tkd__timeline-panel">
        <h2>Linha do tempo</h2>
        <TicketTimeline :events="ticketEvents[ticket.id] ?? []" :can-comment="canComment" @comment="onComment" />
      </section>

      <aside class="tkd__sidebar">
        <div v-if="ticket.transfers.length" class="tkd__info-card">
          <h3>Transferências</h3>
          <div v-for="tr in ticket.transfers" :key="tr.apiId" class="tkd__transfer">
            <div class="tkd__transfer-head">
              <RouterLink v-if="!isExternal" :to="`/transferencias/${tr.apiId}`" class="tkd__transfer-link">Transferência {{ tr.apiId }}</RouterLink>
              <span v-else class="tkd__transfer-link">Transferência {{ tr.apiId }}</span>
              <PBadge :variant="transferStatusVariant(tr.status)">{{ TRANSFER_STATUS_LABELS[tr.status] }}</PBadge>
            </div>
            <template v-if="tr.document">
              <p class="tkd__doc-name">{{ tr.document.fileName }}</p>
              <p class="tkd__unit-desc">
                <template v-if="tr.document.signed">Termo assinado por {{ tr.document.signedBy }} em {{ tr.document.signedAt }}</template>
                <template v-else-if="tr.document.origin === 'UPLOAD'">Termo assinado (arquivo digitalizado)</template>
                <template v-else>Aguardando assinatura de quem recebe</template>
              </p>
              <div class="tkd__doc-actions">
                <PButton v-if="tr.document.signed" size="sm" variant="secondary" @click="viewTransferDocument(tr.apiId)">Visualizar termo assinado</PButton>
                <PButton v-if="canSignTransfer(tr)" size="sm" @click="openSignTransfer(tr.apiId)">Assinar recebimento</PButton>
              </div>
            </template>
            <p v-else class="tkd__hint">O termo é anexado aqui quando a transferência for aprovada.</p>
          </div>
        </div>
        <div class="tkd__info-card">
          <h3>Detalhes</h3>
          <div class="tkd__data"><span>Categoria</span><strong>{{ TICKET_CATEGORY_LABELS[ticket.category] }}</strong></div>
          <div class="tkd__data"><span>Aberto em</span><strong>{{ ticket.openedAt }}</strong></div>
          <div class="tkd__data"><span>Última atualização</span><strong>{{ ticket.updatedAt }}</strong></div>
        </div>
        <div class="tkd__info-card">
          <h3>Descrição</h3>
          <p class="tkd__unit-desc">{{ ticket.description }}</p>
          <template v-if="ticket.solution">
            <h3 class="tkd__subhead">Solução</h3>
            <p class="tkd__unit-desc">{{ ticket.solution }}</p>
          </template>
          <template v-if="ticket.closingReason">
            <h3 class="tkd__subhead">Motivo do encerramento</h3>
            <p class="tkd__unit-desc">{{ ticket.closingReason }}</p>
          </template>
        </div>
        <div v-if="unit && !isExternal" class="tkd__info-card">
          <h3>Unidade</h3>
          <p class="tkd__unit-desc">{{ unitItemCount(unit.id) }} itens · {{ unitTicketCount(unit.id) }} chamados nesta unidade.</p>
        </div>
      </aside>
    </div>

    <TicketActionDrawer :open="actionOpen" :kind="actionKind" :ticket="ticket" @close="actionOpen = false" />
    <TransferCreateDrawer
      :open="transferOpen"
      :ticket-api-id="ticket.apiId"
      :ticket-item-id="ticket.itemId"
      :tipo-sugerido="ticket.category === 'SUBSTITUICAO' ? 'SUBSTITUICAO' : undefined"
      @close="transferOpen = false"
      @created="onTransferCreated"
    />

    <PModal :open="signTransferOpen" title="Assinar recebimento" size="sm" @close="signTransferOpen = false">
      <p class="tkd__sign-declaration">
        Confirmo que recebi os itens da transferência {{ signingTransferId }}.
      </p>
      <template #footer>
        <PButton variant="secondary" size="sm" @click="signTransferOpen = false">Cancelar</PButton>
        <PButton size="sm" :loading="signingTransfer" @click="confirmSignTransfer">Confirmar e assinar</PButton>
      </template>
    </PModal>
  </div>
</template>

<style scoped>
.tkd { display: flex; flex-direction: column; gap: 18px; }

.tkd__header { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; flex-wrap: wrap; }
.tkd__title-row { display: flex; align-items: center; gap: 8px; margin-bottom: 6px; }
.tkd__code { font-family: var(--font-mono); font-size: 13px; color: var(--color-text-muted); }
.tkd__text h1 { margin: 0; }
.tkd__sub { margin: 4px 0 0; font-size: 13px; color: var(--color-text-secondary); }
.tkd__actions { display: flex; gap: 8px; flex-shrink: 0; }

.tkd__relations { display: grid; grid-template-columns: repeat(auto-fit, minmax(160px, 1fr)); gap: 10px; }
.tkd__relation {
  display: flex; align-items: center; gap: 10px;
  padding: 10px 12px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  text-decoration: none;
  font-family: var(--font-sans);
}
.tkd__relation:not(.tkd__relation--static):hover { border-color: var(--color-primary-400); }
.tkd__relation--static { cursor: default; }
.tkd__relation svg { color: var(--color-text-muted); flex-shrink: 0; }
.tkd__relation div { display: flex; flex-direction: column; min-width: 0; }
.tkd__relation span { font-size: 11px; color: var(--color-text-muted); }
.tkd__relation strong { font-size: 13px; color: var(--color-text-primary); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.tkd__layout { display: grid; grid-template-columns: minmax(0, 2fr) minmax(220px, 1fr); gap: 16px; align-items: start; }

.tkd__timeline-panel { background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-md); padding: 20px; }
.tkd__timeline-panel h2 { margin: 0 0 18px; font-size: 14px; }

.tkd__sidebar { display: flex; flex-direction: column; gap: 12px; }
.tkd__info-card { background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-md); padding: 16px; }
.tkd__info-card h3 { margin: 0 0 12px; font-size: 12px; text-transform: uppercase; letter-spacing: 0.04em; color: var(--color-text-muted); }
.tkd__data { display: flex; align-items: center; justify-content: space-between; padding: 6px 0; font-size: 13px; }
.tkd__data span { color: var(--color-text-muted); }
.tkd__data strong { color: var(--color-text-primary); font-weight: 500; }
.tkd__unit-desc { margin: 0; font-size: 12.5px; color: var(--color-text-secondary); white-space: pre-line; }
.tkd__subhead { margin-top: 14px !important; }
.tkd__doc-name { margin: 0 0 4px; font-size: 12.5px; font-family: var(--font-mono); color: var(--color-text-primary); word-break: break-all; }
.tkd__doc-btn { margin-top: 10px; }
.tkd__doc-actions { display: flex; gap: 8px; flex-wrap: wrap; margin-top: 10px; }
.tkd__sign-declaration { margin: 0; font-size: 13px; color: var(--color-text-secondary); line-height: 1.5; }
.tkd__hint { margin: 6px 0 0; font-size: 11.5px; color: var(--color-text-muted); }
.tkd__transfer { padding: 10px 0; border-top: 1px solid var(--color-border); }
.tkd__transfer:first-of-type { border-top: none; padding-top: 0; }
.tkd__transfer-head { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-bottom: 6px; }
.tkd__transfer-link { font-size: 13px; font-weight: 500; color: var(--color-primary-600); text-decoration: none; }

@media (max-width: 639px) {
  .tkd__layout { grid-template-columns: 1fr; }
}

@media (max-width: 767px) {
  .tkd__header { flex-direction: column; align-items: stretch; }
  .tkd__actions { width: 100%; }
  .tkd__actions .p-btn { flex: 1; }
}
</style>
