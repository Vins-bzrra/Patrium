<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { setBreadcrumb } from '@/composables/useBreadcrumb'
import { useRouter } from 'vue-router'
import { recentAuditEntries, loadRecentActivity } from '@/store/auditActions'
import { formatRelative } from '@/utils/format'
import { getDashboardSummary, type ApiResumoDashboard } from '@/api/dashboard'
import PPageHeader from '@/components/ui/PPageHeader.vue'
import AppIcon from '@/components/icons/AppIcon.vue'

onMounted(async () => {
  setBreadcrumb([{ label: 'Dashboard' }])
  // Indicadores vêm prontos do backend (contagens no banco), sem baixar as listas completas.
  const [summary] = await Promise.all([getDashboardSummary(), loadRecentActivity(8)])
  resumo.value = summary
})

const resumo = ref<ApiResumoDashboard>({
  inventario: { total: 0, emUso: 0, disponivel: 0, manutencao: 0, baixado: 0 },
  transferencias: { aprovacao: 0, envio: 0, recebimento: 0 },
  chamados: { abertos: 0, criticos: 0, aguardando: 0 },
})

// --- Ações rápidas: as tarefas mais frequentes do dia a dia ---
const router = useRouter()
const quickActions = [
  { label: 'Novo item', icon: 'asset', to: '/inventario' },
  { label: 'Nova transferência', icon: 'transfer', to: '/transferencias' },
  { label: 'Novo chamado', icon: 'ticket', to: '/chamados' },
  { label: 'Buscar item', icon: 'search', to: '/inventario' },
]
function runQuickAction(label: string) {
  const action = quickActions.find((a) => a.label === label)
  if (action) router.push(action.to)
}

// --- Atividade recente: últimos eventos da trilha de auditoria ---
const ACTIVITY_ROUTES: Record<string, (id: string) => string> = {
  Transferencia: (id) => `/transferencias/${id}`,
  Chamado: (id) => `/chamados/${id}`,
  UnidadeOrganizacional: (id) => `/organizacao/unidades/${id}`,
  Localizacao: (id) => `/organizacao/localizacoes/${id}`,
  CategoriaItem: (id) => `/organizacao/categorias/${id}`,
}
const activities = computed(() =>
  recentAuditEntries.map((e) => {
    const patrimonio = e.entityType === 'Item' ? e.itemPatrimonio : null
    const to = patrimonio ? `/inventario/${patrimonio}` : (ACTIVITY_ROUTES[e.entityType]?.(e.entityId) ?? `/auditoria?entidade=${e.entityType}&id=${e.entityId}`)
    return {
      id: e.id,
      actor: e.actor,
      action: e.description,
      targetLabel: patrimonio ? `Patrimônio ${patrimonio}` : `${e.entityTypeLabel} #${e.entityId}`,
      targetTo: to,
      timestamp: formatRelative(e.isoTimestamp),
    }
  }),
)

// --- Indicadores operacionais (apenas os que orientam uma decisão) ---
const inventorySummary = computed(() => resumo.value.inventario)
const transferSummary = computed(() => resumo.value.transferencias)
const ticketSummary = computed(() => resumo.value.chamados)

// --- O que precisa de atenção agora ---
const alerts = computed(() => {
  const list: { severity: 'error' | 'warning'; text: string; to: string }[] = []
  if (ticketSummary.value.criticos > 0) {
    list.push({ severity: 'error', text: `${ticketSummary.value.criticos} chamado(s) crítico(s) aguardando atendimento`, to: '/chamados' })
  }
  if (transferSummary.value.aprovacao > 0) {
    list.push({ severity: 'warning', text: `${transferSummary.value.aprovacao} transferência(s) aguardando sua aprovação`, to: '/transferencias' })
  }
  if (transferSummary.value.envio > 0) {
    list.push({ severity: 'warning', text: `${transferSummary.value.envio} transferência(s) aguardando envio`, to: '/transferencias' })
  }
  if (inventorySummary.value.manutencao > 0) {
    list.push({ severity: 'warning', text: `${inventorySummary.value.manutencao} item(ns) em manutenção`, to: '/inventario' })
  }
  return list
})
</script>

<template>
  <div class="dash">
    <PPageHeader title="Dashboard" description="O que está acontecendo no inventário e o que precisa da sua atenção." />

    <!-- Ações rápidas -->
    <div class="dash-actions">
      <button v-for="a in quickActions" :key="a.label" class="dash-action" @click="runQuickAction(a.label)">
        <AppIcon :name="a.icon" :size="17" />
        <span>{{ a.label }}</span>
      </button>
    </div>

    <!-- Precisa de atenção -->
    <section v-if="alerts.length" class="dash-alerts">
      <h2>Precisa da sua atenção</h2>
      <ul>
        <li v-for="(a, i) in alerts" :key="i">
          <RouterLink :to="a.to" class="dash-alert" :class="`dash-alert--${a.severity}`">
            <span class="dash-alert__dot"></span>
            <span class="dash-alert__text">{{ a.text }}</span>
            <AppIcon name="chevronDown" :size="12" class="dash-alert__arrow" />
          </RouterLink>
        </li>
      </ul>
    </section>

    <!-- Indicadores por módulo -->
    <div class="dash-modules">
      <RouterLink to="/inventario" class="dash-module">
        <header>
          <span class="dash-module__icon"><AppIcon name="inventory" :size="16" /></span>
          <strong>Inventário</strong>
          <span class="dash-module__total">{{ inventorySummary.total }}</span>
        </header>
        <ul class="dash-module__breakdown">
          <li><span>Em uso</span><strong>{{ inventorySummary.emUso }}</strong></li>
          <li><span>Disponíveis</span><strong>{{ inventorySummary.disponivel }}</strong></li>
          <li><span>Manutenção</span><strong class="is-warning">{{ inventorySummary.manutencao }}</strong></li>
          <li><span>Baixados</span><strong>{{ inventorySummary.baixado }}</strong></li>
        </ul>
      </RouterLink>

      <RouterLink to="/transferencias" class="dash-module">
        <header>
          <span class="dash-module__icon"><AppIcon name="transfer" :size="16" /></span>
          <strong>Transferências</strong>
          <span class="dash-module__total">{{ transferSummary.aprovacao + transferSummary.envio + transferSummary.recebimento }}</span>
        </header>
        <ul class="dash-module__breakdown">
          <li><span>Aguardando aprovação</span><strong :class="{ 'is-warning': transferSummary.aprovacao }">{{ transferSummary.aprovacao }}</strong></li>
          <li><span>Aguardando envio</span><strong>{{ transferSummary.envio }}</strong></li>
          <li><span>Aguardando recebimento</span><strong>{{ transferSummary.recebimento }}</strong></li>
        </ul>
      </RouterLink>

      <RouterLink to="/chamados" class="dash-module">
        <header>
          <span class="dash-module__icon"><AppIcon name="ticket" :size="16" /></span>
          <strong>Chamados</strong>
          <span class="dash-module__total">{{ ticketSummary.abertos }}</span>
        </header>
        <ul class="dash-module__breakdown">
          <li><span>Críticos</span><strong :class="{ 'is-error': ticketSummary.criticos }">{{ ticketSummary.criticos }}</strong></li>
          <li><span>Aguardando atendimento</span><strong>{{ ticketSummary.aguardando }}</strong></li>
          <li><span>Em atendimento</span><strong>{{ ticketSummary.abertos - ticketSummary.aguardando }}</strong></li>
        </ul>
      </RouterLink>
    </div>

    <!-- Atividade recente -->
    <section class="dash-activity">
      <h2>Atividade recente</h2>
      <ul>
        <li v-for="act in activities" :key="act.id">
          <RouterLink :to="act.targetTo" class="dash-activity__row">
            <span class="dash-activity__dot"></span>
            <span class="dash-activity__text">
              <strong>{{ act.actor }}</strong> — {{ act.action }} <strong class="dash-activity__target">· {{ act.targetLabel }}</strong>
            </span>
            <span class="dash-activity__time">{{ act.timestamp }}</span>
          </RouterLink>
        </li>
      </ul>
    </section>
  </div>
</template>

<style scoped>
.dash { display: flex; flex-direction: column; gap: 22px; }

/* Ações rápidas */
.dash-actions { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; }
.dash-action {
  display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 6px;
  padding: 14px 10px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  color: var(--color-text-secondary);
  cursor: pointer;
  font-family: var(--font-sans);
}
.dash-action:hover { border-color: var(--color-primary-400); color: var(--color-text-primary); }
.dash-action span { font-size: 12px; font-weight: 500; text-align: center; }

/* Alertas */
.dash-alerts h2, .dash-activity h2 { margin: 0 0 10px; font-size: 13px; text-transform: uppercase; letter-spacing: 0.04em; color: var(--color-text-muted); }
.dash-alerts ul { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 6px; }
.dash-alert {
  display: flex; align-items: center; gap: 10px;
  padding: 10px 12px;
  border-radius: var(--radius-md);
  border: 1px solid var(--color-border);
  background: var(--color-surface);
  text-decoration: none;
  color: var(--color-text-primary);
  font-size: 13px;
}
.dash-alert:hover { border-color: var(--color-border-strong); }
.dash-alert__dot { width: 7px; height: 7px; border-radius: 50%; flex-shrink: 0; }
.dash-alert--warning .dash-alert__dot { background: var(--color-warning-500); }
.dash-alert--error .dash-alert__dot { background: var(--color-error-500); }
.dash-alert--warning { border-left: 3px solid var(--color-warning-500); }
.dash-alert--error { border-left: 3px solid var(--color-error-500); }
.dash-alert__text { flex: 1; }
.dash-alert__arrow { color: var(--color-text-muted); transform: rotate(-90deg); flex-shrink: 0; }

/* Indicadores por módulo */
.dash-modules { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; }
.dash-module {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  padding: 14px 16px;
  text-decoration: none;
  display: block;
}
.dash-module:hover { border-color: var(--color-primary-400); }
.dash-module header { display: flex; align-items: center; gap: 8px; margin-bottom: 10px; }
.dash-module__icon {
  width: 26px; height: 26px; flex-shrink: 0;
  display: flex; align-items: center; justify-content: center;
  border-radius: var(--radius-sm);
  background: var(--color-primary-50); color: var(--color-primary-700);
}
:global(.dark) .dash-module__icon { background: var(--color-primary-900); color: var(--color-primary-200); }
.dash-module header strong { font-size: 13px; color: var(--color-text-primary); flex: 1; }
.dash-module__total { font-size: 18px; font-weight: 600; color: var(--color-text-primary); font-variant-numeric: tabular-nums; }

.dash-module__breakdown { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 5px; }
.dash-module__breakdown li { display: flex; align-items: center; justify-content: space-between; font-size: 12.5px; color: var(--color-text-secondary); }
.dash-module__breakdown strong { font-variant-numeric: tabular-nums; color: var(--color-text-primary); font-weight: 600; }
.dash-module__breakdown strong.is-warning { color: var(--color-warning-600); }
.dash-module__breakdown strong.is-error { color: var(--color-error-600); }

/* Atividade recente */
.dash-activity ul { list-style: none; margin: 0; padding: 0; }
.dash-activity__row {
  display: flex; align-items: center; gap: 10px;
  padding: 9px 4px;
  border-bottom: 1px solid var(--color-border);
  text-decoration: none;
  color: var(--color-text-primary);
}
.dash-activity li:last-child .dash-activity__row { border-bottom: none; }
.dash-activity__row:hover { background: var(--color-surface); }
.dash-activity__dot { width: 5px; height: 5px; border-radius: 50%; background: var(--color-text-muted); flex-shrink: 0; }
.dash-activity__text { flex: 1; font-size: 13px; min-width: 0; }
.dash-activity__target { color: var(--color-primary-600); }
.dash-activity__time { font-size: 11.5px; color: var(--color-text-muted); white-space: nowrap; flex-shrink: 0; }

/* Tablet */
@media (max-width: 1024px) {
  .dash-modules { grid-template-columns: repeat(3, 1fr); gap: 10px; }
  .dash-module { padding: 12px 14px; }
}

/* Mobile: não empilhar tudo igual ao desktop — comprime indicadores,
   prioriza ações e alertas, e simplifica a atividade recente. */
@media (max-width: 767px) {
  .dash { gap: 18px; }

  .dash-actions { grid-template-columns: repeat(2, 1fr); }
  .dash-action { flex-direction: row; justify-content: flex-start; padding: 12px; }
  .dash-action span { font-size: 12.5px; text-align: left; }

  .dash-modules {
    grid-template-columns: none;
    grid-auto-flow: column;
    grid-auto-columns: 78%;
    overflow-x: auto;
    padding-bottom: 4px;
    scroll-snap-type: x mandatory;
    margin: 0 -16px;
    padding-left: 16px;
    padding-right: 16px;
  }
  .dash-module { scroll-snap-align: start; }

  .dash-activity__time { display: none; }
}
</style>
