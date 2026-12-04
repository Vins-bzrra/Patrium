<script setup lang="ts">
import { computed, reactive, ref, watch, watchEffect } from 'vue'
import { useRoute } from 'vue-router'
import { setBreadcrumb } from '@/composables/useBreadcrumb'
import { reportDefinitions } from '@/data/reportDefinitions'
import { exportCSV, downloadBlob } from '@/utils/export'
import { exportTable } from '@/api/exports'
import { pushToast } from '@/composables/useToast'
import { runReport, type ReportResult } from '@/api/reports'
import PSelect from '@/components/ui/PSelect.vue'
import PDatePicker from '@/components/ui/PDatePicker.vue'
import PButton from '@/components/ui/PButton.vue'
import PEmptyState from '@/components/ui/PEmptyState.vue'
import AppIcon from '@/components/icons/AppIcon.vue'

const route = useRoute()

const report = computed(() => reportDefinitions.find((r) => r.id === route.params.id) ?? reportDefinitions[0])

const filters = reactive<Record<string, string>>({})

watchEffect(() => {
  // reseta filtros ao trocar de relatório
  Object.keys(filters).forEach((k) => delete filters[k])
  for (const f of report.value.filters) filters[f.key] = ''
  setBreadcrumb([
    { label: 'Relatórios', to: '/relatorios' },
    { label: report.value.title },
  ])
})

// O relatório é calculado no backend; a tela só envia os filtros e exibe o resultado.
const EMPTY: ReportResult = { preview: { kind: 'table', columns: [], rows: [] }, csvColumns: [], csvRows: [], opcoes: {} }
const result = ref<ReportResult>(EMPTY)
const loading = ref(false)
/** Evita mostrar "nenhum registro" antes da primeira resposta do backend. */
const loaded = ref(false)
const loadError = ref('')
let seq = 0
let debounce: ReturnType<typeof setTimeout> | undefined

async function execute() {
  const mine = ++seq
  loading.value = true
  loadError.value = ''
  try {
    const data = await runReport(report.value.id, { ...filters })
    if (mine === seq) result.value = data
  } catch (e) {
    if (mine === seq) loadError.value = e instanceof Error ? e.message : 'Falha ao gerar o relatório.'
  } finally {
    if (mine === seq) {
      loading.value = false
      loaded.value = true
    }
  }
}

watch(
  () => [report.value.id, JSON.stringify(filters)],
  ([id], old) => {
    clearTimeout(debounce)
    // Troca de relatório executa na hora; mudança de filtro espera o usuário parar de digitar.
    if (!old || id !== old[0]) {
      result.value = EMPTY
      execute()
    } else {
      debounce = setTimeout(execute, 250)
    }
  },
  { immediate: true },
)

const maxCount = computed(() => {
  if (result.value.preview.kind !== 'breakdown') return 1
  return Math.max(1, ...result.value.preview.items.map((i) => i.count))
})

function clearFilters() {
  for (const key of Object.keys(filters)) filters[key] = ''
}

const exporting = ref<'' | 'csv' | 'xlsx' | 'pdf'>('')

/** A pré-visualização traz só as primeiras linhas; a exportação busca o relatório completo. */
function fetchFull(): Promise<ReportResult> {
  return runReport(report.value.id, { ...filters }, true)
}

async function onExportCsv() {
  exporting.value = 'csv'
  try {
    const full = await fetchFull()
    exportCSV(report.value.id, full.csvColumns, full.csvRows)
    pushToast('Exportação CSV gerada.', { variant: 'success' })
  } catch (e) {
    pushToast(e instanceof Error ? e.message : 'Falha ao exportar o relatório.', { variant: 'error' })
  } finally {
    exporting.value = ''
  }
}

/** Resumo dos filtros aplicados, impresso no subtítulo do arquivo exportado. */
function filtersSummary(): string {
  const parts = report.value.filters
    .filter((f) => filters[f.key])
    .map((f) => `${f.label}: ${filters[f.key]}`)
  return parts.length ? parts.join(' · ') : 'Sem filtros'
}

async function onExport(formato: 'xlsx' | 'pdf') {
  exporting.value = formato
  try {
    const full = await fetchFull()
    const blob = await exportTable(formato, report.value.id, {
      titulo: report.value.title,
      subtitulo: filtersSummary(),
      colunas: full.csvColumns,
      linhas: full.csvRows,
    })
    downloadBlob(blob, `${report.value.id}.${formato}`)
    pushToast(`Exportação ${formato === 'xlsx' ? 'Excel' : 'PDF'} gerada.`, { variant: 'success' })
  } catch (e) {
    pushToast(e instanceof Error ? e.message : 'Falha ao exportar o relatório.', { variant: 'error' })
  } finally {
    exporting.value = ''
  }
}
</script>

<template>
  <div class="rd">
    <header class="rd__header">
      <div>
        <p class="rd__eyebrow">{{ report.category }}</p>
        <h1>{{ report.title }}</h1>
        <p class="rd__desc">{{ report.description }}</p>
      </div>
    </header>

    <div class="rd__layout">
      <!-- Filtros e parâmetros -->
      <aside class="rd__filters">
        <h3>Filtros</h3>
        <template v-if="report.filters.length">
          <template v-for="f in report.filters" :key="f.key">
            <PSelect
              v-if="f.type === 'select'"
              :label="f.label"
              placeholder="Todos"
              :options="result.opcoes[f.key] ?? []"
              :model-value="filters[f.key]"
              @update:model-value="(v) => (filters[f.key] = v)"
            />
            <PDatePicker
              v-else
              :label="f.label"
              :model-value="filters[f.key]"
              @update:model-value="(v) => (filters[f.key] = v)"
            />
          </template>
          <button class="rd__clear" @click="clearFilters">Limpar filtros</button>
        </template>
        <p v-else class="rd__no-filters">Este relatório não possui filtros — ele sempre considera todos os registros.</p>

        <div class="rd__export">
          <h3>Exportar</h3>
          <div class="rd__export-buttons">
            <PButton size="sm" variant="secondary" :loading="exporting === 'csv'" :disabled="!!exporting" @click="onExportCsv">CSV</PButton>
            <PButton size="sm" variant="secondary" :loading="exporting === 'xlsx'" :disabled="!!exporting" @click="onExport('xlsx')">Excel</PButton>
            <PButton size="sm" variant="secondary" :loading="exporting === 'pdf'" :disabled="!!exporting" @click="onExport('pdf')">PDF</PButton>
          </div>
        </div>
      </aside>

      <!-- Pré-visualização -->
      <section class="rd__preview">
        <h3>Pré-visualização <span v-if="loading" class="rd__loading">atualizando…</span></h3>
        <p v-if="loadError" class="rd__error">{{ loadError }}</p>

        <p v-if="!loaded" class="rd__count">Carregando relatório…</p>
        <div v-else-if="result.preview.kind === 'summary'" class="rd__summary">
          <strong>{{ result.preview.value }}</strong>
          <span>{{ result.preview.label }}</span>
          <small v-if="result.preview.sublabel">{{ result.preview.sublabel }}</small>
        </div>

        <div v-else-if="result.preview.kind === 'breakdown'">
          <PEmptyState v-if="!result.preview.items.length" title="Nenhum dado para os filtros aplicados" />
          <ul v-else class="rd__breakdown">
            <li v-for="b in result.preview.items" :key="b.label" class="rd__breakdown-row">
              <div class="rd__breakdown-top">
                <span>{{ b.label }}</span>
                <span class="rd__breakdown-count">{{ b.count }}<template v-if="b.extra"> · {{ b.extra }}</template></span>
              </div>
              <div class="rd__breakdown-bar"><div :style="{ width: (b.count / maxCount) * 100 + '%' }"></div></div>
            </li>
          </ul>
          <p v-if="result.preview.total" class="rd__count">Total: {{ result.preview.total }}</p>
        </div>

        <div v-else-if="result.preview.kind === 'table'">
          <PEmptyState v-if="!result.preview.rows.length" title="Nenhum registro encontrado" description="Ajuste os filtros para ver outros resultados." />
          <p v-else-if="result.preview.summary" class="rd__count">{{ result.preview.summary }}</p>
          <div v-if="result.preview.rows.length" class="rd__table-wrap">
            <table class="rd__table">
              <thead>
                <tr><th v-for="c in result.preview.columns" :key="c">{{ c }}</th></tr>
              </thead>
              <tbody>
                <tr v-for="(row, i) in result.preview.rows" :key="i">
                  <td v-for="(cell, j) in row" :key="j">{{ cell }}</td>
                </tr>
              </tbody>
            </table>
          </div>
          <p v-if="(result.preview.totalRows ?? 0) > result.preview.rows.length" class="rd__count">
            Mostrando {{ result.preview.rows.length }} de {{ result.preview.totalRows }} — exporte para ver todos.
          </p>
        </div>

        <div v-if="result.details?.rows.length" class="rd__details">
          <h3>
            Registros detalhados ({{ result.details.total ?? result.details.rows.length }})
            <template v-if="(result.details.total ?? 0) > result.details.rows.length"> · mostrando os {{ result.details.rows.length }} primeiros — exporte para ver todos</template>
          </h3>
          <div class="rd__table-wrap">
            <table class="rd__table">
              <thead>
                <tr><th v-for="c in result.details.columns" :key="c">{{ c }}</th></tr>
              </thead>
              <tbody>
                <tr v-for="(row, i) in result.details.rows" :key="i">
                  <td v-for="(cell, j) in row" :key="j">{{ cell }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>

        <p class="rd__hint"><AppIcon name="link" :size="12" /> A pré-visualização reflete os dados atuais do sistema com os filtros aplicados.</p>
      </section>
    </div>
  </div>
</template>

<style scoped>
.rd { display: flex; flex-direction: column; gap: 18px; }

.rd__header h1 { margin: 6px 0 4px; }
.rd__eyebrow { margin: 0; font-size: 11.5px; text-transform: uppercase; letter-spacing: 0.04em; color: var(--color-text-muted); }
.rd__desc { margin: 0; font-size: 13px; color: var(--color-text-secondary); max-width: 640px; }

.rd__layout { display: grid; grid-template-columns: 240px 1fr; gap: 16px; align-items: start; }

.rd__filters { background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-md); padding: 16px; display: flex; flex-direction: column; gap: 14px; }
.rd__filters h3 { margin: 0; font-size: 12px; text-transform: uppercase; letter-spacing: 0.04em; color: var(--color-text-muted); }
.rd__clear { align-self: flex-start; background: none; border: none; color: var(--color-text-muted); font-size: 12px; text-decoration: underline; cursor: pointer; padding: 0; }
.rd__no-filters { margin: 0; font-size: 12.5px; color: var(--color-text-muted); }
.rd__export { border-top: 1px solid var(--color-border); padding-top: 14px; display: flex; flex-direction: column; gap: 10px; }
.rd__export-buttons { display: flex; gap: 6px; flex-wrap: wrap; }

.rd__preview { min-width: 0; background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-md); padding: 18px; display: flex; flex-direction: column; gap: 16px; }
.rd__preview h3 { margin: 0; font-size: 12px; text-transform: uppercase; letter-spacing: 0.04em; color: var(--color-text-muted); }

.rd__summary { display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 4px; padding: 32px 0; text-align: center; }
.rd__summary strong { font-size: 34px; font-weight: 600; color: var(--color-text-primary); font-variant-numeric: tabular-nums; }
.rd__summary span { font-size: 13.5px; color: var(--color-text-secondary); }
.rd__summary small { font-size: 12px; color: var(--color-text-muted); }

.rd__breakdown { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 12px; }
.rd__breakdown-top { display: flex; justify-content: space-between; font-size: 13px; margin-bottom: 4px; }
.rd__breakdown-top span:first-child { color: var(--color-text-primary); }
.rd__breakdown-count { color: var(--color-text-muted); font-variant-numeric: tabular-nums; }
.rd__breakdown-bar { height: 6px; border-radius: 3px; background: var(--color-background); overflow: hidden; }
.rd__breakdown-bar div { height: 100%; background: var(--color-primary-500); border-radius: 3px; }

.rd__table-wrap { overflow-x: auto; border: 1px solid var(--color-border); border-radius: var(--radius-md); }
.rd__table { width: 100%; border-collapse: collapse; font-size: 13px; white-space: nowrap; }
.rd__table thead th {
  text-align: left; font-size: 11.5px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.04em;
  color: var(--color-text-muted); padding: 9px 12px; background: var(--color-background);
  border-bottom: 1px solid var(--color-border);
}
.rd__table tbody td { padding: 9px 12px; border-bottom: 1px solid var(--color-border); color: var(--color-text-primary); }
.rd__table tbody tr:last-child td { border-bottom: none; }

.rd__count { margin: 0; font-size: 12.5px; color: var(--color-text-secondary); }
.rd__details { display: flex; flex-direction: column; gap: 10px; border-top: 1px solid var(--color-border); padding-top: 16px; }
.rd__details .rd__table-wrap { max-height: 480px; overflow: auto; }
.rd__hint { display: flex; align-items: center; gap: 6px; margin: 0; font-size: 11.5px; color: var(--color-text-muted); }

@media (max-width: 679px) {
  .rd__layout { grid-template-columns: 1fr; }
}
.rd__loading { font-size: 11px; font-weight: 400; color: var(--color-text-muted); margin-left: 6px; }
.rd__error { margin: 0 0 10px; font-size: 12.5px; color: var(--color-error-500); }
</style>
