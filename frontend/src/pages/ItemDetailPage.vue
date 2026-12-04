<script setup lang="ts">
import { computed, onMounted, ref, watchEffect } from 'vue'
import { useRoute } from 'vue-router'
import { setBreadcrumb } from '@/composables/useBreadcrumb'
import { items, itemChanges, itemMovements, loadItemByPatrimonio, loadItemChanges } from '@/store/inventoryActions'
import { ITEM_STATUS_LABELS, ITEM_CONDITION_LABELS, TRANSFER_STATUS_LABELS, TICKET_STATUS_LABELS, MOTIVO_BAIXA_LABELS } from '@/data/enums'
import { units, loadUnits, loadLocations, loadCategories } from '@/store/orgCache'
import { useRelated } from '@/composables/useRelated'
import { loadEntityAudit, entityAuditEntries } from '@/store/auditActions'
import { itemStatusVariant, conditionVariant, transferStatusVariant, ticketStatusVariant } from '@/utils/status'
import PBadge from '@/components/ui/PBadge.vue'
import PButton from '@/components/ui/PButton.vue'
import PDropdown from '@/components/ui/PDropdown.vue'
import PTabs from '@/components/ui/PTabs.vue'
import AppIcon from '@/components/icons/AppIcon.vue'
import ItemOperationDrawer, { type OperationKind } from '@/components/item-forms/ItemOperationDrawer.vue'

const route = useRoute()

const item = computed(() => items.find((i) => i.id === route.params.id))
const changeLog = computed(() => (item.value ? itemChanges[item.value.id] ?? [] : []))
const movements = computed(() => (item.value ? itemMovements[item.value.id] ?? [] : []))
const unit = computed(() => units.find((u) => u.name === item.value?.unit))
// Transferências e chamados deste item, filtrados no backend.
const { transfers: itemTransfers, tickets: itemTickets, reload: reloadRelated } = useRelated('itemId', () => item.value?.apiId)

onMounted(async () => {
  await Promise.all([loadUnits(), loadLocations(), loadCategories()])
  const loaded = await loadItemByPatrimonio(route.params.id as string)
  if (!loaded) return
  await Promise.all([loadItemChanges(loaded), loadEntityAudit('Item', loaded.apiId)])
})

watchEffect(() => {
  if (!item.value) return
  setBreadcrumb([
    { label: 'Inventário', to: '/inventario' },
    { label: item.value.category, to: '/inventario' },
    { label: `Patrimônio ${item.value.id}` },
  ])
})

const tab = ref('visao-geral')
const tabs = computed(() => [
  { label: 'Visão geral', value: 'visao-geral' },
  { label: `Histórico (${movements.value.length})`, value: 'historico' },
  { label: `Alterações (${changeLog.value.length})`, value: 'alteracoes' },
  { label: `Transferências (${itemTransfers.value.length})`, value: 'transferencias' },
  { label: `Chamados (${itemTickets.value.length})`, value: 'chamados' },
  { label: 'Auditoria', value: 'auditoria' },
])

// --- Ações disponíveis, adaptadas ao status atual do item ---
const actionItems = computed(() => {
  if (!item.value) return []
  const list: { label: string; value: string; danger?: boolean }[] = [
    { label: 'Atribuir responsável', value: 'atribuir' },
    { label: 'Alterar localização', value: 'localizacao' },
    { label: 'Alterar unidade/setor', value: 'unidade' },
  ]
  if (item.value.status === 'MANUTENCAO') {
    list.push({ label: 'Retirar de manutenção', value: 'retirar-manutencao' })
  } else if (item.value.status !== 'BAIXADO') {
    list.push({ label: 'Colocar em manutenção', value: 'manutencao' })
  }
  list.push({ label: 'Registrar empréstimo', value: 'emprestimo' })
  if (item.value.assignedTo) list.push({ label: 'Devolver', value: 'devolver' })
  if (item.value.status !== 'BAIXADO') list.push({ label: 'Dar baixa', value: 'baixa', danger: true })
  return list
})

const operation = ref<OperationKind | null>(null)
function runAction(value: string) {
  operation.value = value as OperationKind
}
function closeOperation() {
  operation.value = null
  // Uma operação (ex.: transferir) pode criar registros relacionados ao item.
  reloadRelated()
}
</script>

<template>
  <div v-if="item" class="item-page">
    <!-- Cabeçalho de identificação -->
    <header class="item-header">
      <div class="item-header__text">
        <div class="item-header__title-row">
          <h1>{{ item.brand }} {{ item.model }}</h1>
          <PBadge :variant="itemStatusVariant(item.status)">{{ ITEM_STATUS_LABELS[item.status] }}</PBadge>
          <PBadge :variant="conditionVariant(item.condition)">{{ ITEM_CONDITION_LABELS[item.condition] }}</PBadge>
          <PBadge v-if="item.loanOverdue" variant="error">Empréstimo vencido</PBadge>
        </div>
        <p class="item-header__sub">
          Patrimônio <span class="mono">{{ item.id }}</span> · Nº de série <span class="mono">{{ item.serialNumber }}</span> · {{ item.category }}
        </p>
      </div>
      <div class="item-header__actions">
        <PButton size="sm" @click="runAction('transferir')">Transferir item</PButton>
        <PDropdown :items="actionItems" @select="runAction">
          <template #trigger>
            <PButton variant="secondary" size="sm">Mais ações ▾</PButton>
          </template>
        </PDropdown>
      </div>
    </header>

    <!-- Relações contextuais — nunca uma ilha -->
    <div class="item-relations">
      <RouterLink v-if="unit" :to="`/organizacao?unidade=${unit.id}`" class="item-relation">
        <AppIcon name="building" :size="15" />
        <div><span>Unidade</span><strong>{{ item.unit }}</strong></div>
      </RouterLink>
      <RouterLink to="/organizacao" class="item-relation">
        <AppIcon name="mapPin" :size="15" />
        <div><span>Localização</span><strong>{{ item.location }}</strong></div>
      </RouterLink>
      <button class="item-relation" @click="tab = 'transferencias'">
        <AppIcon name="transfer" :size="15" />
        <div><span>Transferências</span><strong>{{ itemTransfers.length }} registradas</strong></div>
      </button>
      <button class="item-relation" @click="tab = 'chamados'">
        <AppIcon name="ticket" :size="15" />
        <div><span>Chamados</span><strong>{{ itemTickets.length }} relacionados</strong></div>
      </button>
      <button class="item-relation" @click="tab = 'auditoria'">
        <AppIcon name="audit" :size="15" />
        <div><span>Auditoria</span><strong>{{ entityAuditEntries.length }} eventos</strong></div>
      </button>
    </div>

    <div class="item-tabs-wrap">
      <PTabs v-model="tab" :tabs="tabs" class="item-tabs" />
    </div>

    <!-- Visão geral: Identificação + Situação -->
    <section v-if="tab === 'visao-geral'" class="item-panel item-panel--split">
      <div class="item-subsection">
        <h3>Identificação</h3>
        <div class="item-data-grid">
          <div class="item-data"><span>Marca</span><strong>{{ item.brand }}</strong></div>
          <div class="item-data"><span>Modelo</span><strong>{{ item.model }}</strong></div>
          <div class="item-data"><span>Patrimônio</span><strong class="mono">{{ item.id }}</strong></div>
          <div class="item-data"><span>Número de série</span><strong class="mono">{{ item.serialNumber }}</strong></div>
          <div class="item-data"><span>Categoria</span><strong>{{ item.category }}</strong></div>
        </div>
      </div>
      <div class="item-subsection">
        <h3>Situação</h3>
        <div class="item-data-grid">
          <div class="item-data"><span>Unidade</span><strong>{{ item.unit }}</strong></div>
          <div class="item-data"><span>Localização</span><strong>{{ item.location }}</strong></div>
          <div class="item-data"><span>{{ item.loanedAt ? 'Emprestado para' : 'Responsável' }}</span><strong>{{ item.assignedTo ?? '— Não atribuído' }}</strong></div>
          <div v-if="item.loanDueDate" class="item-data">
            <span>Devolução prevista</span>
            <strong :class="{ 'item-overdue': item.loanOverdue }">{{ item.loanDueDate }}<template v-if="item.loanOverdue"> · vencido</template></strong>
          </div>
          <div class="item-data"><span>Data de aquisição</span><strong>{{ item.acquisitionDate }}</strong></div>
          <div class="item-data"><span>Fornecedor</span><strong>{{ item.supplier }}</strong></div>
          <div class="item-data"><span>Valor</span><strong class="mono">{{ item.value }}</strong></div>
          <template v-if="item.status === 'BAIXADO'">
            <div class="item-data"><span>Motivo da baixa</span><strong>{{ item.writeOffReason ? MOTIVO_BAIXA_LABELS[item.writeOffReason] : '—' }}</strong></div>
            <div class="item-data"><span>Data da baixa</span><strong>{{ item.writeOffDate ?? '—' }}</strong></div>
          </template>
        </div>
      </div>
    </section>

    <section v-else-if="tab === 'historico'" class="item-panel">
      <ul v-if="movements.length" class="item-list">
        <li v-for="(m, i) in movements" :key="i">
          <div class="item-list__row item-list__row--static">
            <div><strong>{{ m.type }}: {{ m.from }} → {{ m.to }}</strong><span>{{ m.actor }} · {{ m.timestamp }}</span></div>
          </div>
        </li>
      </ul>
      <p v-else class="item-empty">Nenhuma movimentação física registrada para este item.</p>
    </section>

    <section v-else-if="tab === 'alteracoes'" class="item-panel">
      <ul v-if="changeLog.length" class="item-list">
        <li v-for="(c, i) in changeLog" :key="i">
          <div class="item-list__row item-list__row--static">
            <div><strong>{{ c.field }} alterado de "{{ c.from }}" para "{{ c.to }}"</strong><span>{{ c.actor }} · {{ c.timestamp }}</span></div>
          </div>
        </li>
      </ul>
      <p v-else class="item-empty">Nenhuma alteração registrada para este item.</p>
    </section>

    <section v-else-if="tab === 'transferencias'" class="item-panel">
      <ul v-if="itemTransfers.length" class="item-list">
        <li v-for="t in itemTransfers" :key="t.id">
          <RouterLink :to="`/transferencias/${t.id}`" class="item-list__row">
            <div><strong>#{{ t.id }}</strong><span>{{ t.items.find((i) => i.itemId === item!.id)?.origin }} → {{ t.destination }} · {{ t.date }}</span></div>
            <PBadge :variant="transferStatusVariant(t.status)">{{ TRANSFER_STATUS_LABELS[t.status] }}</PBadge>
          </RouterLink>
        </li>
      </ul>
      <p v-else class="item-empty">Nenhuma transferência registrada para este item.</p>
    </section>

    <section v-else-if="tab === 'chamados'" class="item-panel">
      <ul v-if="itemTickets.length" class="item-list">
        <li v-for="t in itemTickets" :key="t.id">
          <RouterLink :to="`/chamados/${t.id}`" class="item-list__row">
            <div><strong>#{{ t.id }} — {{ t.title }}</strong><span>{{ t.requester }} · {{ t.openedAt }}</span></div>
            <PBadge :variant="ticketStatusVariant(t.status)">{{ TICKET_STATUS_LABELS[t.status] }}</PBadge>
          </RouterLink>
        </li>
      </ul>
      <p v-else class="item-empty">Nenhum chamado aberto para este item.</p>
    </section>

    <section v-else-if="tab === 'auditoria'" class="item-panel">
      <ul v-if="entityAuditEntries.length" class="item-list">
        <li v-for="e in entityAuditEntries" :key="e.id">
          <div class="item-list__row item-list__row--static">
            <div><strong>{{ e.description }}</strong><span>{{ e.actor }} · {{ e.timestamp }}</span></div>
          </div>
        </li>
      </ul>
      <p v-else class="item-empty">Nenhum evento de auditoria para este item ainda.</p>
      <RouterLink :to="`/auditoria?entidade=Item&id=${item.apiId}`" class="item-audit-link">Ver na auditoria completa →</RouterLink>
    </section>

    <ItemOperationDrawer :open="!!operation" :kind="operation" :item="item" @close="closeOperation" />
  </div>
</template>

<style scoped>
.item-page { display: flex; flex-direction: column; gap: 18px; }

.item-header { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; flex-wrap: wrap; }
.item-header__title-row { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.item-header__title-row h1 { margin: 0; }
.item-header__sub { margin: 4px 0 0; font-size: 13px; color: var(--color-text-secondary); }
.item-header__actions { display: flex; gap: 8px; flex-shrink: 0; }
.mono { font-family: var(--font-mono); }

.item-relations {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 10px;
}
.item-relation {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  text-decoration: none;
  cursor: pointer;
  text-align: left;
  font-family: var(--font-sans);
}
.item-relation:hover { border-color: var(--color-primary-400); }
.item-relation svg { color: var(--color-text-muted); flex-shrink: 0; }
.item-relation div { display: flex; flex-direction: column; min-width: 0; }
.item-relation span { font-size: 11px; color: var(--color-text-muted); }
.item-relation strong { font-size: 13px; color: var(--color-text-primary); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.item-tabs-wrap { overflow-x: auto; }
.item-tabs { min-width: max-content; }

.item-panel { background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-md); padding: 18px; }
.item-panel--split { display: flex; flex-direction: column; gap: 22px; }

.item-subsection h3 { margin: 0 0 14px; font-size: 12px; text-transform: uppercase; letter-spacing: 0.04em; color: var(--color-text-muted); }
.item-data-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 16px; }
.item-data { display: flex; flex-direction: column; gap: 4px; }
.item-data span { font-size: 11.5px; color: var(--color-text-muted); text-transform: uppercase; letter-spacing: 0.03em; }
.item-data strong { font-size: 13.5px; color: var(--color-text-primary); }

.item-list { list-style: none; margin: 0; padding: 0; }
.item-list__row {
  display: flex; align-items: center; justify-content: space-between; gap: 10px;
  padding: 10px 4px;
  border-bottom: 1px solid var(--color-border);
  text-decoration: none;
}
.item-list__row--static { cursor: default; }
.item-list li:last-child .item-list__row { border-bottom: none; }
.item-list__row:hover { background: var(--color-background); }
.item-list__row div { display: flex; flex-direction: column; }
.item-list__row strong { font-size: 13px; color: var(--color-text-primary); }
.item-list__row span { font-size: 11.5px; color: var(--color-text-muted); }

.item-empty { font-size: 13px; color: var(--color-text-muted); text-align: center; padding: 24px 0; margin: 0; }
.item-audit-link { display: inline-block; margin-top: 12px; font-size: 12.5px; color: var(--color-primary-600); text-decoration: none; }
.item-audit-link:hover { text-decoration: underline; }

/* A partir do tablet (sidebar já em modo trilho, mais espaço livre) identificação e situação ficam lado a lado */
@media (min-width: 680px) {
  .item-panel--split { flex-direction: row; }
  .item-subsection { flex: 1; }
}

@media (max-width: 767px) {
  .item-header { flex-direction: column; align-items: stretch; }
  .item-header__actions { width: 100%; }
  .item-header__actions .p-btn { flex: 1; }
}
.item-overdue { color: var(--color-error-500) !important; }
</style>
