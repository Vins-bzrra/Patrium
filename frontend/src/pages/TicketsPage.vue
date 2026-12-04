<script setup lang="ts">
import { onMounted, reactive, computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { setBreadcrumb } from '@/composables/useBreadcrumb'
import { TICKET_STATUS_OPTIONS, TICKET_PRIORITY_OPTIONS, TICKET_CATEGORY_OPTIONS, TICKET_STATUS_LABELS, TICKET_PRIORITY_LABELS, TICKET_CATEGORY_LABELS } from '@/data/enums'
import { loadTicketsPage, type TicketRecord, getAvailableActions, startTicket, closeTicket } from '@/store/ticketActions'
import { loadUnits } from '@/store/orgCache'
import { listResponsibles } from '@/api/users'
import { isExternal } from '@/store/permissions'
import FavoriteToggle from '@/components/tickets/FavoriteToggle.vue'
import { ticketStatusVariant, priorityVariant } from '@/utils/status'
import { pushToast } from '@/composables/useToast'
import PPageHeader from '@/components/ui/PPageHeader.vue'
import PButton from '@/components/ui/PButton.vue'
import PBadge from '@/components/ui/PBadge.vue'
import PDropdown from '@/components/ui/PDropdown.vue'
import PEmptyState from '@/components/ui/PEmptyState.vue'
import TicketFilters, { type TicketFilterState } from '@/components/tickets/TicketFilters.vue'
import TicketCard from '@/components/tickets/TicketCard.vue'
import TicketCreateDrawer from '@/components/tickets/TicketCreateDrawer.vue'
import TicketActionDrawer, { type TicketActionKind } from '@/components/tickets/TicketActionDrawer.vue'
import PPagination from '@/components/ui/PPagination.vue'

const PAGE_SIZE = 25

const router = useRouter()

const filters = reactive<TicketFilterState>({ status: '', priority: '', category: '', responsible: '', from: '', to: '' })
const activeCount = computed(() => Object.values(filters).filter(Boolean).length)

// Filtragem e paginação acontecem no backend; a tela guarda só a página atual.
const records = ref<TicketRecord[]>([])
const page = ref(1)
const totalPages = ref(1)
const total = ref(0)
const totalGeral = ref(0)
const loading = ref(false)
const responsibleOptions = ref<{ label: string; value: string }[]>([])
let seq = 0

async function loadPage() {
  const mine = ++seq
  loading.value = true
  try {
    const result = await loadTicketsPage({ ...filters }, page.value, PAGE_SIZE)
    if (mine !== seq) return
    records.value = result.records
    totalPages.value = result.totalPages
    total.value = result.total
    totalGeral.value = result.totalGeral
  } finally {
    if (mine === seq) loading.value = false
  }
}

onMounted(async () => {
  setBreadcrumb([{ label: 'Chamados' }])
  // Cliente externo não consulta unidades nem responsáveis: o formulário e os filtros dele não usam esses dados.
  if (!isExternal.value) {
    listResponsibles()
      .then((users) => (responsibleOptions.value = users.map((u) => ({ label: `${u.name} ${u.lastName ?? ''}`.trim(), value: String(u.id) }))))
      .catch(() => {})
    await loadUnits()
  }
  await loadPage()
})

watch(
  () => ({ ...filters }),
  () => {
    if (page.value === 1) loadPage()
    else page.value = 1
  },
)
watch(page, () => loadPage())

function clearFilters() {
  (Object.keys(filters) as (keyof TicketFilterState)[]).forEach((k) => (filters[k] = ''))
}

function openTicket(id: string) {
  router.push(`/chamados/${id}`)
}

const createOpen = ref(false)
const actionOpen = ref(false)
const actionKind = ref<TicketActionKind | null>(null)
const actionTicket = ref<TicketRecord | null>(null)

async function onAction(value: string, t: TicketRecord) {
  if (value === 'iniciar') {
    await startTicket(t)
    pushToast(`Atendimento do chamado #${t.id} iniciado.`, { variant: 'success' })
  } else if (value === 'fechar') {
    await closeTicket(t)
    pushToast(`Chamado #${t.id} fechado.`, { variant: 'success' })
  } else {
    actionKind.value = value as TicketActionKind
    actionTicket.value = t
    actionOpen.value = true
  }
}
</script>

<template>
  <div>
    <PPageHeader title="Chamados" description="Central de atendimento do patrimônio. Acompanhe solicitações do abertura ao fechamento.">
      <template #actions>
        <PButton size="sm" @click="createOpen = true">Novo chamado</PButton>
      </template>
    </PPageHeader>

    <TicketFilters
      :model-value="filters"
      @update:model-value="(v) => Object.assign(filters, v)"
      :status-options="TICKET_STATUS_OPTIONS.map((o) => o.value)"
      :priority-options="TICKET_PRIORITY_OPTIONS.map((o) => o.value)"
      :category-options="TICKET_CATEGORY_OPTIONS.map((o) => o.value)"
      :responsible-options="responsibleOptions"
      :active-count="activeCount"
      @clear="clearFilters"
    />

    <p class="tk-count">{{ total }} de {{ totalGeral }} chamados<template v-if="totalPages > 1"> · página {{ page }} de {{ totalPages }}</template></p>

    <PEmptyState v-if="!records.length && !loading" title="Nenhum chamado encontrado" description="Ajuste ou limpe os filtros para ver outros resultados.">
      <template #action><PButton size="sm" variant="secondary" @click="clearFilters">Limpar filtros</PButton></template>
    </PEmptyState>

    <!-- Desktop/tablet: tabela operacional -->
    <div v-else class="tk-table-wrap">
      <table class="tk-table">
        <thead>
          <tr>
            <th>Código</th>
            <th>Título</th>
            <th>Prioridade</th>
            <th>Categoria</th>
            <th>Status</th>
            <th>Solicitante</th>
            <th>Responsável</th>
            <th>Item</th>
            <th>Abertura</th>
            <th>Última atualização</th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="t in records" :key="t.id" class="tk-table__row" tabindex="0" @click="openTicket(t.id)" @keydown.enter="openTicket(t.id)">
            <td>
              <span class="tk-code">
                <FavoriteToggle v-if="isExternal" :ticket-api-id="t.apiId" :size="14" @click.stop />
                <span class="tk-mono">#{{ t.id }}</span>
              </span>
            </td>
            <td class="tk-title">{{ t.title }}</td>
            <td><PBadge :variant="priorityVariant(t.priority)">{{ TICKET_PRIORITY_LABELS[t.priority] }}</PBadge></td>
            <td>{{ TICKET_CATEGORY_LABELS[t.category] }}</td>
            <td><PBadge :variant="ticketStatusVariant(t.status)">{{ TICKET_STATUS_LABELS[t.status] }}</PBadge></td>
            <td>{{ t.requester }}</td>
            <td>{{ t.responsible ?? '—' }}</td>
            <td>
              <RouterLink v-if="t.itemId && !isExternal" :to="`/inventario/${t.itemId}`" class="tk-link" @click.stop>{{ t.itemLabel || t.itemId }}</RouterLink>
              <span v-else-if="t.itemId">{{ t.itemLabel || t.itemId }}</span>
              <span v-else class="tk-muted">—</span>
            </td>
            <td class="tk-muted">{{ t.openedAt.split(' ')[0] }}</td>
            <td class="tk-muted">{{ t.updatedAt }}</td>
            <td @click.stop>
              <PDropdown v-if="getAvailableActions(t).length" :items="getAvailableActions(t)" @select="(v) => onAction(v, t)">
                <template #trigger>
                  <span class="tk-table__more" aria-label="Ações">⋯</span>
                </template>
              </PDropdown>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- Mobile: cartões com ação primária acessível -->
    <div v-if="records.length" class="tk-cards">
      <TicketCard v-for="t in records" :key="t.id" :ticket="t" @action="onAction" />
    </div>

    <div v-if="totalPages > 1" class="tk-pagination">
      <PPagination v-model:page="page" :total-pages="totalPages" />
    </div>

    <TicketCreateDrawer :open="createOpen" @close="createOpen = false" @created="openTicket" />
    <TicketActionDrawer :open="actionOpen" :kind="actionKind" :ticket="actionTicket" @close="actionOpen = false" />
  </div>
</template>

<style scoped>
.tk-count { font-size: 12.5px; color: var(--color-text-muted); margin: 0 0 10px; }

.tk-table-wrap { overflow-x: auto; border: 1px solid var(--color-border); border-radius: var(--radius-md); }
.tk-table { width: 100%; border-collapse: collapse; font-size: 13px; white-space: nowrap; }
.tk-table thead th {
  text-align: left; font-size: 11.5px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.04em;
  color: var(--color-text-muted); padding: 9px 12px; background: var(--color-background);
  border-bottom: 1px solid var(--color-border);
}
.tk-table tbody td { padding: 10px 12px; border-bottom: 1px solid var(--color-border); color: var(--color-text-primary); }
.tk-table tbody tr:last-child td { border-bottom: none; }
.tk-table__row { cursor: pointer; }
.tk-table__row:hover { background: var(--color-background); }
.tk-title { max-width: 240px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.tk-mono { font-family: var(--font-mono); font-size: 12.5px; color: var(--color-text-secondary); }
.tk-muted { color: var(--color-text-muted); font-size: 12px; }
.tk-link { color: var(--color-primary-600); text-decoration: none; }
.tk-link:hover { text-decoration: underline; }
.tk-table__more {
  display: inline-flex; align-items: center; justify-content: center;
  width: 32px; height: 32px; border-radius: var(--radius-sm); color: var(--color-text-muted); cursor: pointer; font-size: 16px; line-height: 1;
}
.tk-table__more:hover { background: var(--color-surface); color: var(--color-text-primary); }

.tk-cards { display: none; flex-direction: column; gap: 10px; }
.tk-pagination { display: flex; justify-content: center; margin-top: 14px; }

@media (max-width: 767px) {
  .tk-table-wrap { display: none; }
  .tk-cards { display: flex; }
}
.tk-code { display: inline-flex; align-items: center; gap: 2px; }
</style>
