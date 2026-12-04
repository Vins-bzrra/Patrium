<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { setBreadcrumb } from '@/composables/useBreadcrumb'
import { mapEntry, ACTION_LABELS, type AuditEntry } from '@/store/auditActions'
import { auditPage, auditFilterOptions } from '@/api/audit'
import { ENTITY_TYPE_LABELS } from '@/data/enums'
import PPageHeader from '@/components/ui/PPageHeader.vue'
import PSelect from '@/components/ui/PSelect.vue'
import PInput from '@/components/ui/PInput.vue'
import PDatePicker from '@/components/ui/PDatePicker.vue'
import PBadge from '@/components/ui/PBadge.vue'
import PPagination from '@/components/ui/PPagination.vue'
import PEmptyState from '@/components/ui/PEmptyState.vue'
import AppIcon from '@/components/icons/AppIcon.vue'

const route = useRoute()
const router = useRouter()

const PAGE_SIZE = 15

onMounted(async () => {
  setBreadcrumb([{ label: 'Auditoria' }])
  const opcoes = await auditFilterOptions()
  actionCodes.value = opcoes.acoes
  actorOptions.value = opcoes.atores
})

// Rotas por tipo de entidade (nomes técnicos do backend). Itens são roteados pelo patrimônio,
// que o backend envia junto com o evento (itemPatrimonio).
const ENTITY_ROUTES: Record<string, (id: string) => string> = {
  Transferencia: (id) => `/transferencias/${id}`,
  Chamado: (id) => `/chamados/${id}`,
  UnidadeOrganizacional: (id) => `/organizacao/unidades/${id}`,
  Localizacao: (id) => `/organizacao/localizacoes/${id}`,
  CategoriaItem: (id) => `/organizacao/categorias/${id}`,
}

function entityRoute(entry: AuditEntry): string | null {
  if (entry.entityType === 'Item') {
    return entry.itemPatrimonio ? `/inventario/${entry.itemPatrimonio}` : null
  }
  const fn = ENTITY_ROUTES[entry.entityType]
  return fn ? fn(entry.entityId) : null
}

function entityBadgeVariant(entityType: string) {
  switch (entityType) {
    case 'Item': return 'info'
    case 'Transferencia': return 'warning'
    case 'Chamado': return 'error'
    case 'UnidadeOrganizacional':
    case 'Localizacao':
    case 'CategoriaItem': return 'primary'
    default: return 'neutral'
  }
}

const filters = reactive({
  entity: (route.query.entidade as string) || '',
  id: (route.query.id as string) || '',
  action: '',
  actor: '',
  from: '',
  to: '',
})

function isoNow(): string {
  return new Date().toISOString().slice(0, 19)
}
function isoDaysAgo(days: number): string {
  const d = new Date()
  d.setDate(d.getDate() - days)
  return d.toISOString().slice(0, 19)
}

// Filtros, ordenação e paginação acontecem no backend; a tela guarda só a página atual.
const pageItems = ref<AuditEntry[]>([])
const page = ref(1)
const totalPages = ref(1)
const total = ref(0)
const loading = ref(false)
const actionCodes = ref<string[]>([])
const actorOptions = ref<string[]>([])
let seq = 0
let debounce: ReturnType<typeof setTimeout> | undefined

async function reload() {
  const mine = ++seq
  loading.value = true
  try {
    const result = await auditPage({
      inicio: filters.from ? `${filters.from}T00:00:00` : isoDaysAgo(365),
      fim: filters.to ? `${filters.to}T23:59:59` : isoNow(),
      tipo: filters.entity || undefined,
      id: filters.id.trim() || undefined,
      acao: filters.action || undefined,
      ator: filters.actor || undefined,
      page: page.value,
      size: PAGE_SIZE,
    })
    if (mine !== seq) return
    pageItems.value = result.conteudo.map(mapEntry)
    totalPages.value = result.totalPaginas
    total.value = result.total
  } finally {
    if (mine === seq) loading.value = false
  }
}

onMounted(reload)
watch(
  () => ({ ...filters }),
  (now, before) => {
    page.value = 1
    clearTimeout(debounce)
    // O campo ID é digitado: espera o usuário parar; os demais filtros aplicam na hora.
    if (now.id !== before.id) debounce = setTimeout(reload, 300)
    else reload()
  },
)
watch(page, () => reload())

const entityOptions = computed(() => Object.entries(ENTITY_TYPE_LABELS).map(([value, label]) => ({ value, label })))
const actionOptions = computed(() => actionCodes.value.map((code) => ({ value: code, label: ACTION_LABELS[code] ?? code })))

const activeCount = computed(() => Object.values(filters).filter(Boolean).length)

function clearFilters() {
  (Object.keys(filters) as (keyof typeof filters)[]).forEach((k) => (filters[k] = ''))
  router.replace({ query: {} })
}

function openEntity(entry: AuditEntry) {
  const r = entityRoute(entry)
  if (r) router.push(r)
}
</script>

<template>
  <div>
    <PPageHeader title="Auditoria" description="Trilha técnica de eventos de todo o sistema: quem fez o quê, quando e em qual registro." />

    <div class="aud-filters">
      <PSelect class="aud-filters__field" label="Entidade" placeholder="Todas" :options="entityOptions" v-model="filters.entity" />
      <PInput class="aud-filters__field" label="ID" placeholder="Ex: 102394" v-model="filters.id" />
      <PSelect class="aud-filters__field" label="Ação" placeholder="Todas" :options="actionOptions" v-model="filters.action" />
      <PSelect class="aud-filters__field" label="Ator" placeholder="Todos" :options="actorOptions.map((a) => ({ label: a, value: a }))" v-model="filters.actor" />
      <PDatePicker class="aud-filters__field" label="De" v-model="filters.from" />
      <PDatePicker class="aud-filters__field" label="Até" v-model="filters.to" />
    </div>
    <div v-if="activeCount" class="aud-filters__clear-row">
      <button class="aud-filters__clear" @click="clearFilters">Limpar filtros ({{ activeCount }})</button>
    </div>

    <p class="aud-count">{{ total }} eventos<template v-if="totalPages > 1"> · página {{ page }} de {{ totalPages }}</template><span v-if="loading"> · carregando…</span></p>

    <PEmptyState v-if="!pageItems.length && !loading" title="Nenhum evento encontrado" description="Ajuste os filtros para ver outros resultados." />

    <template v-else>
      <!-- Desktop/tablet -->
      <div class="aud-table-wrap">
        <table class="aud-table">
          <thead>
            <tr>
              <th>Ator</th>
              <th>Data/hora</th>
              <th>Entidade</th>
              <th>Ação</th>
              <th>Descrição</th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="e in pageItems"
              :key="e.id"
              class="aud-table__row"
              :class="{ 'aud-table__row--linkable': entityRoute(e) }"
              @click="openEntity(e)"
            >
              <td>
                <div class="aud-actor"><strong>{{ e.actor }}</strong><span>{{ e.actorRegistration }}</span></div>
              </td>
              <td class="aud-muted">{{ e.timestamp }}</td>
              <td>
                <PBadge :variant="entityBadgeVariant(e.entityType)">{{ e.entityTypeLabel }}</PBadge>
                <span class="aud-entity-label">#{{ e.entityId }}</span>
              </td>
              <td class="aud-muted">{{ e.action }}</td>
              <td class="aud-desc">{{ e.description }}</td>
            </tr>
          </tbody>
        </table>
      </div>

      <!-- Mobile -->
      <div class="aud-cards">
        <button v-for="e in pageItems" :key="e.id" class="aud-card" @click="openEntity(e)">
          <div class="aud-card__top">
            <PBadge :variant="entityBadgeVariant(e.entityType)">{{ e.entityTypeLabel }}</PBadge>
            <span class="aud-card__time">{{ e.timestamp }}</span>
          </div>
          <p class="aud-card__desc">{{ e.description }}</p>
          <div class="aud-card__footer">
            <span>{{ e.actor }} · {{ e.actorRegistration }}</span>
            <AppIcon v-if="entityRoute(e)" name="chevronDown" :size="12" class="aud-card__arrow" />
          </div>
        </button>
      </div>

      <div v-if="totalPages > 1" class="aud-pagination"><PPagination v-model:page="page" :total-pages="totalPages" /></div>
    </template>
  </div>
</template>

<style scoped>
.aud-filters { display: grid; grid-template-columns: repeat(auto-fit, minmax(130px, 1fr)); gap: 10px; margin-bottom: 8px; }
.aud-filters__clear-row { margin-bottom: 14px; }
.aud-filters__clear { background: none; border: none; color: var(--color-text-muted); font-size: 12px; text-decoration: underline; cursor: pointer; padding: 0; }
.aud-count { font-size: 12.5px; color: var(--color-text-muted); margin: 0 0 10px; }

.aud-table-wrap { overflow-x: auto; border: 1px solid var(--color-border); border-radius: var(--radius-md); }
.aud-table { width: 100%; border-collapse: collapse; font-size: 13px; }
.aud-table thead th {
  text-align: left; font-size: 11.5px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.04em;
  color: var(--color-text-muted); padding: 9px 12px; background: var(--color-background);
  border-bottom: 1px solid var(--color-border); white-space: nowrap;
}
.aud-table tbody td { padding: 10px 12px; border-bottom: 1px solid var(--color-border); color: var(--color-text-primary); vertical-align: top; }
.aud-table tbody tr:last-child td { border-bottom: none; }
.aud-table__row--linkable { cursor: pointer; }
.aud-table__row--linkable:hover { background: var(--color-background); }
.aud-muted { color: var(--color-text-muted); font-size: 12px; white-space: nowrap; }
.aud-desc { font-size: 12.5px; color: var(--color-text-secondary); min-width: 280px; }
.aud-entity-label { display: block; margin-top: 3px; font-size: 11.5px; color: var(--color-text-muted); white-space: nowrap; max-width: 160px; overflow: hidden; text-overflow: ellipsis; }

.aud-actor { display: flex; flex-direction: column; white-space: nowrap; }
.aud-actor strong { font-size: 13px; }
.aud-actor span { font-size: 11px; color: var(--color-text-muted); font-family: var(--font-mono); }

.aud-cards { display: none; flex-direction: column; gap: 10px; }
.aud-card { display: flex; flex-direction: column; gap: 8px; text-align: left; padding: 14px; background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-md); cursor: pointer; font-family: var(--font-sans); }
.aud-card:active { background: var(--color-background); }
.aud-card__top { display: flex; align-items: center; justify-content: space-between; }
.aud-card__time { font-size: 11.5px; color: var(--color-text-muted); }
.aud-card__desc { margin: 0; font-size: 13px; color: var(--color-text-primary); line-height: 1.4; }
.aud-card__footer { display: flex; align-items: center; justify-content: space-between; font-size: 12px; color: var(--color-text-muted); }
.aud-card__arrow { transform: rotate(-90deg); }

.aud-pagination { display: flex; justify-content: center; margin-top: 16px; }

@media (max-width: 767px) {
  .aud-table-wrap { display: none; }
  .aud-cards { display: flex; }
}
</style>
