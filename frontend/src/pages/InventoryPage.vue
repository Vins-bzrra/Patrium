<script setup lang="ts">
import { onMounted, reactive, computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { setBreadcrumb } from '@/composables/useBreadcrumb'
import { ITEM_STATUS_LABELS, ITEM_CONDITION_LABELS } from '@/data/enums'
import { mapItem, type InventoryItem } from '@/store/inventoryActions'
import { loadUnits, loadLocations, loadCategories } from '@/store/orgCache'
import { listItemsPage, getItemFilterOptions, type ApiOpcoesFiltroInventario } from '@/api/items'
import { itemStatusVariant, conditionVariant } from '@/utils/status'
import PPageHeader from '@/components/ui/PPageHeader.vue'
import PButton from '@/components/ui/PButton.vue'
import PBadge from '@/components/ui/PBadge.vue'
import PDropdown from '@/components/ui/PDropdown.vue'
import PEmptyState from '@/components/ui/PEmptyState.vue'
import PPagination from '@/components/ui/PPagination.vue'
import InventoryFilters, { type InventoryFilterState } from '@/components/inventory/InventoryFilters.vue'
import InventoryItemCard from '@/components/inventory/InventoryItemCard.vue'
import ItemCreateDrawer from '@/components/item-forms/ItemCreateDrawer.vue'
import ItemBatchCreateModal from '@/components/item-forms/ItemBatchCreateModal.vue'
import ItemOperationDrawer, { type OperationKind } from '@/components/item-forms/ItemOperationDrawer.vue'

const PAGE_SIZE = 25

const router = useRouter()

const filters = reactive<InventoryFilterState>({
  brand: '',
  model: '',
  patrimonio: '',
  serialNumber: '',
  category: '',
  status: '',
  unit: '',
  location: '',
})

// Filtragem e paginação acontecem no backend; a tela guarda só a página atual.
const pageItems = ref<InventoryItem[]>([])
const page = ref(1)
const totalPages = ref(1)
const total = ref(0)
const totalGeral = ref(0)
const loading = ref(false)
const options = ref<ApiOpcoesFiltroInventario>({ brand: [], category: [], status: [], unit: [], location: [] })
let seq = 0
let debounce: ReturnType<typeof setTimeout> | undefined

async function loadPage() {
  const mine = ++seq
  loading.value = true
  try {
    const result = await listItemsPage({ ...filters }, page.value, PAGE_SIZE)
    if (mine !== seq) return
    pageItems.value = result.conteudo.map(mapItem)
    totalPages.value = result.totalPaginas
    total.value = result.total
    totalGeral.value = result.totalGeral
  } finally {
    if (mine === seq) loading.value = false
  }
}

async function loadOptions() {
  options.value = await getItemFilterOptions()
}

/** Recarrega página e opções de filtro (após cadastro, baixa ou outra operação). */
async function refreshAll() {
  await Promise.all([loadPage(), loadOptions()])
}

onMounted(async () => {
  setBreadcrumb([{ label: 'Inventário' }])
  await Promise.all([loadUnits(), loadLocations(), loadCategories(), refreshAll()])
})

// Campos de texto esperam o usuário parar de digitar; selects aplicam na hora.
watch(
  () => ({ ...filters }),
  (now, before) => {
    page.value = 1
    clearTimeout(debounce)
    const typed = (['model', 'patrimonio', 'serialNumber'] as const).some((k) => now[k] !== before[k])
    if (typed) debounce = setTimeout(loadPage, 300)
    else loadPage()
  },
)
watch(page, () => loadPage())

const activeCount = computed(() => Object.values(filters).filter(Boolean).length)

function clearFilters() {
  (Object.keys(filters) as (keyof InventoryFilterState)[]).forEach((k) => (filters[k] = ''))
}

function openItem(id: string) {
  router.push(`/inventario/${id}`)
}

// --- Criação ---
const createOpen = ref(false)
const batchOpen = ref(false)

function onCreateClosed() {
  createOpen.value = false
  refreshAll()
}

// --- Operações rápidas a partir da listagem ---
const operation = ref<OperationKind | null>(null)
const operationItem = ref<InventoryItem | null>(null)

function onRowAction(value: string, item: InventoryItem) {
  if (value === 'ver') return openItem(item.id)
  operationItem.value = item
  operation.value = value as OperationKind
}
function closeOperation() {
  operation.value = null
  // A operação pode tirar o item do filtro atual (ex.: status), então a página é recarregada.
  loadPage()
}
</script>

<template>
  <div>
    <PPageHeader title="Inventário" description="Todos os ativos patrimoniais. Use os filtros para localizar um item específico.">
      <template #actions>
        <PButton variant="secondary" size="sm" @click="batchOpen = true">Cadastro em lote</PButton>
        <PButton size="sm" @click="createOpen = true">Novo item</PButton>
      </template>
    </PPageHeader>

    <InventoryFilters
      :model-value="filters"
      @update:model-value="(v) => Object.assign(filters, v)"
      :brand-options="options.brand"
      :category-options="options.category"
      :status-options="options.status"
      :unit-options="options.unit"
      :location-options="options.location"
      :active-count="activeCount"
      @clear="clearFilters"
    />

    <p class="inv-count">
      {{ total }} de {{ totalGeral }} itens<template v-if="totalPages > 1"> · página {{ page }} de {{ totalPages }}</template>
      <span v-if="loading" class="inv-loading">· carregando…</span>
    </p>

    <PEmptyState v-if="!pageItems.length && !loading" title="Nenhum item encontrado" description="Ajuste ou limpe os filtros para ver outros resultados.">
      <template #action><PButton size="sm" variant="secondary" @click="clearFilters">Limpar filtros</PButton></template>
    </PEmptyState>

    <!-- Desktop/tablet: tabela operacional -->
    <div v-else class="inv-table-wrap">
      <table class="inv-table">
        <thead>
          <tr>
            <th>Marca</th>
            <th>Modelo</th>
            <th>Patrimônio</th>
            <th>Nº de série</th>
            <th>Categoria</th>
            <th>Status</th>
            <th>Condição</th>
            <th>Unidade</th>
            <th>Localização</th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in pageItems" :key="item.id" class="inv-table__row" @click="openItem(item.id)">
            <td>{{ item.brand }}</td>
            <td>{{ item.model }}</td>
            <td><span class="inv-mono">{{ item.id }}</span></td>
            <td><span class="inv-mono">{{ item.serialNumber }}</span></td>
            <td>{{ item.category }}</td>
            <td><PBadge :variant="itemStatusVariant(item.status)">{{ ITEM_STATUS_LABELS[item.status] }}</PBadge></td>
            <td><PBadge :variant="conditionVariant(item.condition)">{{ ITEM_CONDITION_LABELS[item.condition] }}</PBadge></td>
            <td>{{ item.unit }}</td>
            <td>{{ item.location }}</td>
            <td @click.stop>
              <PDropdown
                :items="[
                  { label: 'Ver detalhes', value: 'ver' },
                  { label: 'Transferir', value: 'transferir' },
                  { label: 'Atribuir responsável', value: 'atribuir' },
                  { label: item.status === 'MANUTENCAO' ? 'Retirar de manutenção' : 'Colocar em manutenção', value: item.status === 'MANUTENCAO' ? 'retirar-manutencao' : 'manutencao' },
                  { label: 'Dar baixa', value: 'baixa', danger: true },
                ]"
                @select="(v) => onRowAction(v, item)"
              >
                <template #trigger>
                  <span class="inv-table__more" aria-label="Mais ações">⋯</span>
                </template>
              </PDropdown>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- Mobile: cartões touch-friendly -->
    <div v-if="pageItems.length" class="inv-cards">
      <InventoryItemCard v-for="item in pageItems" :key="item.id" :item="item" @action="onRowAction" />
    </div>

    <div v-if="totalPages > 1" class="inv-pagination">
      <PPagination v-model:page="page" :total-pages="totalPages" />
    </div>

    <ItemCreateDrawer :open="createOpen" @close="onCreateClosed" />
    <ItemBatchCreateModal :open="batchOpen" @close="batchOpen = false" @created="refreshAll" />
    <ItemOperationDrawer :open="!!operation" :kind="operation" :item="operationItem" @close="closeOperation" />
  </div>
</template>

<style scoped>
.inv-count { font-size: 12.5px; color: var(--color-text-muted); margin: 0 0 10px; }
.inv-loading { margin-left: 4px; }
.inv-pagination { display: flex; justify-content: center; margin-top: 14px; }

.inv-table-wrap { overflow-x: auto; border: 1px solid var(--color-border); border-radius: var(--radius-md); }
.inv-table { width: 100%; border-collapse: collapse; font-size: 13px; white-space: nowrap; }
.inv-table thead th {
  text-align: left; font-size: 11.5px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.04em;
  color: var(--color-text-muted); padding: 9px 12px; background: var(--color-background);
  border-bottom: 1px solid var(--color-border);
}
.inv-table tbody td { padding: 10px 12px; border-bottom: 1px solid var(--color-border); color: var(--color-text-primary); }
.inv-table tbody tr:last-child td { border-bottom: none; }
.inv-table__row { cursor: pointer; }
.inv-table__row:hover { background: var(--color-background); }
.inv-mono { font-family: var(--font-mono); font-size: 12.5px; color: var(--color-text-secondary); }
.inv-table__more {
  display: inline-flex; align-items: center; justify-content: center;
  width: 32px; height: 32px; border-radius: var(--radius-sm); color: var(--color-text-muted); cursor: pointer; font-size: 16px; line-height: 1;
}
.inv-table__more:hover { background: var(--color-surface); color: var(--color-text-primary); }

.inv-cards { display: none; flex-direction: column; gap: 10px; }

@media (max-width: 767px) {
  .inv-table-wrap { display: none; }
  .inv-cards { display: flex; }
}
</style>
