<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { setBreadcrumb } from '@/composables/useBreadcrumb'
import { reportDefinitions, REPORT_CATEGORIES, type ReportCategory } from '@/data/reportDefinitions'
import PPageHeader from '@/components/ui/PPageHeader.vue'
import AppIcon from '@/components/icons/AppIcon.vue'

onMounted(() => setBreadcrumb([{ label: 'Relatórios' }]))

const router = useRouter()

const categoryMeta: Record<ReportCategory, { icon: string; description: string }> = {
  Inventário: { icon: 'inventory', description: 'Composição e situação dos itens do inventário.' },
  Patrimonial: { icon: 'asset', description: 'Valor financeiro do patrimônio registrado.' },
  Transferências: { icon: 'transfer', description: 'Movimentação de itens entre unidades.' },
  Chamados: { icon: 'ticket', description: 'Volume e desempenho do atendimento.' },
  Legados: { icon: 'history', description: 'Histórico de movimentações e alterações.' },
}

const sections = computed(() =>
  REPORT_CATEGORIES.map((category) => ({
    category,
    meta: categoryMeta[category],
    reports: reportDefinitions.filter((r) => r.category === category),
  })),
)

function open(id: string) {
  router.push(`/relatorios/${id}`)
}
</script>

<template>
  <div>
    <PPageHeader title="Relatórios" description="Relatórios operacionais organizados por contexto. Escolha um relatório para filtrar, pré-visualizar e exportar." />

    <div class="rpt-sections">
      <section v-for="s in sections" :key="s.category" class="rpt-section">
        <header class="rpt-section__header">
          <span class="rpt-section__icon"><AppIcon :name="s.meta.icon" :size="17" /></span>
          <div>
            <h2>{{ s.category }}</h2>
            <p>{{ s.meta.description }}</p>
          </div>
        </header>

        <ul class="rpt-list">
          <li v-for="r in s.reports" :key="r.id">
            <button class="rpt-row" @click="open(r.id)">
              <div class="rpt-row__text">
                <strong>{{ r.title }}</strong>
                <span>{{ r.description }}</span>
              </div>
              <AppIcon name="chevronDown" :size="13" class="rpt-row__arrow" />
            </button>
          </li>
        </ul>
      </section>
    </div>
  </div>
</template>

<style scoped>
.rpt-sections { display: flex; flex-direction: column; gap: 28px; }

.rpt-section__header { display: flex; align-items: flex-start; gap: 12px; margin-bottom: 10px; }
.rpt-section__icon {
  width: 32px; height: 32px; flex-shrink: 0;
  display: flex; align-items: center; justify-content: center;
  border-radius: var(--radius-sm);
  background: var(--color-primary-50); color: var(--color-primary-700);
}
:global(.dark) .rpt-section__icon { background: var(--color-primary-900); color: var(--color-primary-200); }
.rpt-section__header h2 { margin: 0; font-size: 15px; }
.rpt-section__header p { margin: 2px 0 0; font-size: 12.5px; color: var(--color-text-muted); }

.rpt-list { list-style: none; margin: 0; padding: 0; border: 1px solid var(--color-border); border-radius: var(--radius-md); overflow: hidden; background: var(--color-surface); }
.rpt-row {
  display: flex; align-items: center; justify-content: space-between; gap: 12px;
  width: 100%; text-align: left;
  padding: 13px 16px;
  border: none; border-bottom: 1px solid var(--color-border);
  background: none; cursor: pointer; font-family: var(--font-sans);
}
.rpt-list li:last-child .rpt-row { border-bottom: none; }
.rpt-row:hover { background: var(--color-background); }
.rpt-row__text { display: flex; flex-direction: column; gap: 2px; min-width: 0; }
.rpt-row__text strong { font-size: 13.5px; color: var(--color-text-primary); }
.rpt-row__text span { font-size: 12.5px; color: var(--color-text-muted); }
.rpt-row__arrow { color: var(--color-text-muted); transform: rotate(-90deg); flex-shrink: 0; }
</style>
