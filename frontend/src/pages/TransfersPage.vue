<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { setBreadcrumb } from '@/composables/useBreadcrumb'
import { TRANSFER_STATUS_LABELS, TRANSFER_TYPE_LABELS } from '@/data/enums'
import PSelect from '@/components/ui/PSelect.vue'
import type { ApiTipoTransferencia } from '@/api/types'
import { loadTransfersPage, type TransferRecord, getAvailableActions, approveTransfer, sendTransfer, receiveTransfer } from '@/store/transferActions'
import { loadUnits, loadLocations } from '@/store/orgCache'
import { transferStatusVariant } from '@/utils/status'
import { pushToast } from '@/composables/useToast'
import PPageHeader from '@/components/ui/PPageHeader.vue'
import PButton from '@/components/ui/PButton.vue'
import PBadge from '@/components/ui/PBadge.vue'
import PDropdown from '@/components/ui/PDropdown.vue'
import TransferCard from '@/components/transfers/TransferCard.vue'
import TransferReasonDrawer, { type ReasonKind } from '@/components/transfers/TransferReasonDrawer.vue'
import TransferCreateDrawer from '@/components/transfers/TransferCreateDrawer.vue'
import PPagination from '@/components/ui/PPagination.vue'

const PAGE_SIZE = 25

// Paginação feita no backend; a tela guarda só a página atual.
const records = ref<TransferRecord[]>([])
const page = ref(1)
const totalPages = ref(1)
const total = ref(0)
/** Filtro por tipo, aplicado no backend (vazio = todos). */
const tipo = ref<ApiTipoTransferencia | ''>('')
const TIPO_OPTIONS = Object.entries(TRANSFER_TYPE_LABELS).map(([value, label]) => ({ value, label }))
let seq = 0

async function loadPage() {
  const mine = ++seq
  const result = await loadTransfersPage(page.value, PAGE_SIZE, tipo.value)
  if (mine !== seq) return
  records.value = result.records
  totalPages.value = result.totalPages
  total.value = result.total
}

onMounted(async () => {
  setBreadcrumb([{ label: 'Transferências' }])
  await Promise.all([loadUnits(), loadLocations(), loadPage()])
})

watch(page, () => loadPage())
watch(tipo, () => {
  if (page.value === 1) loadPage()
  else page.value = 1
})

function onCreated() {
  if (page.value === 1) loadPage()
  else page.value = 1
}

const router = useRouter()

function openTransfer(id: string) {
  router.push(`/transferencias/${id}`)
}

function originsLabel(t: TransferRecord) {
  const origins = [...new Set(t.items.map((i) => i.origin))]
  return origins.length > 1 ? `${origins.length} origens` : origins[0]
}

const reasonOpen = ref(false)
const reasonKind = ref<ReasonKind | null>(null)
const reasonTransfer = ref<TransferRecord | null>(null)
const createOpen = ref(false)

async function onAction(value: string, t: TransferRecord) {
  if (value === 'aprovar') {
    await approveTransfer(t)
    pushToast(`Transferência ${t.id} aprovada.`, { variant: 'success' })
  } else if (value === 'enviar') {
    await sendTransfer(t)
    pushToast(`Itens da transferência ${t.id} marcados como enviados.`, { variant: 'success' })
  } else if (value === 'receber') {
    await receiveTransfer(t)
    pushToast(`Recebimento da transferência ${t.id} confirmado.`, { variant: 'success', title: 'Transferência concluída' })
  } else if (value === 'recusar' || value === 'cancelar') {
    reasonKind.value = value
    reasonTransfer.value = t
    reasonOpen.value = true
  }
}
</script>

<template>
  <div>
    <PPageHeader title="Transferências" description="Movimentação de itens entre unidades. Acompanhe solicitação, aprovação, envio e recebimento.">
      <template #actions>
        <PButton size="sm" @click="createOpen = true">Nova transferência</PButton>
      </template>
    </PPageHeader>

    <div class="tr-filters">
      <PSelect label="Tipo" placeholder="Todos" :options="TIPO_OPTIONS" v-model="tipo" />
    </div>

    <p class="tr-count">{{ total }} transferências<template v-if="totalPages > 1"> · página {{ page }} de {{ totalPages }}</template></p>

    <!-- Desktop/tablet: tabela operacional -->
    <div class="tr-table-wrap">
      <table class="tr-table">
        <thead>
          <tr>
            <th>Código</th>
            <th>Tipo</th>
            <th>Status</th>
            <th>Solicitante</th>
            <th>Origem</th>
            <th>Destino</th>
            <th>Qtd.</th>
            <th>Data</th>
            <th>Responsável</th>
            <th>Última atualização</th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="t in records" :key="t.id" class="tr-table__row" @click="openTransfer(t.id)">
            <td><span class="tr-mono">{{ t.id }}</span></td>
            <td>{{ TRANSFER_TYPE_LABELS[t.tipo] }}</td>
            <td><PBadge :variant="transferStatusVariant(t.status)">{{ TRANSFER_STATUS_LABELS[t.status] }}</PBadge></td>
            <td>{{ t.requester }}</td>
            <td>{{ originsLabel(t) }}</td>
            <td>{{ t.destination }}</td>
            <td>{{ t.items.length }}</td>
            <td>{{ t.date }}</td>
            <td>{{ t.responsible }}</td>
            <td class="tr-updated">{{ t.updatedAt }}</td>
            <td @click.stop>
              <PDropdown v-if="getAvailableActions(t).length" :items="getAvailableActions(t)" @select="(v) => onAction(v, t)">
                <template #trigger>
                  <span class="tr-table__more" aria-label="Ações">⋯</span>
                </template>
              </PDropdown>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- Mobile: cartões com ação primária acessível -->
    <div class="tr-cards">
      <TransferCard v-for="t in records" :key="t.id" :transfer="t" @action="onAction" />
    </div>

    <div v-if="totalPages > 1" class="tr-pagination">
      <PPagination v-model:page="page" :total-pages="totalPages" />
    </div>

    <TransferReasonDrawer :open="reasonOpen" :kind="reasonKind" :transfer="reasonTransfer" @close="reasonOpen = false" />
    <TransferCreateDrawer :open="createOpen" @close="createOpen = false" @created="onCreated" />
  </div>
</template>

<style scoped>
.tr-filters { display: flex; gap: 12px; margin-bottom: 12px; max-width: 280px; }
.tr-count { font-size: 12.5px; color: var(--color-text-muted); margin: 0 0 10px; }

.tr-table-wrap { overflow-x: auto; border: 1px solid var(--color-border); border-radius: var(--radius-md); }
.tr-table { width: 100%; border-collapse: collapse; font-size: 13px; white-space: nowrap; }
.tr-table thead th {
  text-align: left; font-size: 11.5px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.04em;
  color: var(--color-text-muted); padding: 9px 12px; background: var(--color-background);
  border-bottom: 1px solid var(--color-border);
}
.tr-table tbody td { padding: 10px 12px; border-bottom: 1px solid var(--color-border); color: var(--color-text-primary); }
.tr-table tbody tr:last-child td { border-bottom: none; }
.tr-table__row { cursor: pointer; }
.tr-table__row:hover { background: var(--color-background); }
.tr-mono { font-family: var(--font-mono); font-size: 12.5px; color: var(--color-text-secondary); }
.tr-updated { color: var(--color-text-muted); font-size: 12px; }
.tr-table__more {
  display: inline-flex; align-items: center; justify-content: center;
  width: 32px; height: 32px; border-radius: var(--radius-sm); color: var(--color-text-muted); cursor: pointer; font-size: 16px; line-height: 1;
}
.tr-table__more:hover { background: var(--color-surface); color: var(--color-text-primary); }

.tr-cards { display: none; flex-direction: column; gap: 10px; }
.tr-pagination { display: flex; justify-content: center; margin-top: 14px; }

@media (max-width: 767px) {
  .tr-table-wrap { display: none; }
  .tr-cards { display: flex; }
}
</style>
