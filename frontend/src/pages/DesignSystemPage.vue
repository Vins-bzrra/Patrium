<script setup lang="ts">
import { ref } from 'vue'
import { theme, toggleTheme } from '@/store/theme'
import { pushToast } from '@/composables/useToast'

import PButton from '@/components/ui/PButton.vue'
import PIconButton from '@/components/ui/PIconButton.vue'
import PInput from '@/components/ui/PInput.vue'
import PSelect from '@/components/ui/PSelect.vue'
import PCombobox from '@/components/ui/PCombobox.vue'
import PDatePicker from '@/components/ui/PDatePicker.vue'
import PCheckbox from '@/components/ui/PCheckbox.vue'
import PRadio from '@/components/ui/PRadio.vue'
import PSwitch from '@/components/ui/PSwitch.vue'
import PBadge from '@/components/ui/PBadge.vue'
import PStatus from '@/components/ui/PStatus.vue'
import PTooltip from '@/components/ui/PTooltip.vue'
import PAlert from '@/components/ui/PAlert.vue'
import PModal from '@/components/ui/PModal.vue'
import PDrawer from '@/components/ui/PDrawer.vue'
import PTabs from '@/components/ui/PTabs.vue'
import PBreadcrumb from '@/components/ui/PBreadcrumb.vue'
import PDropdown from '@/components/ui/PDropdown.vue'
import PTable from '@/components/ui/PTable.vue'
import PPagination from '@/components/ui/PPagination.vue'
import PEmptyState from '@/components/ui/PEmptyState.vue'
import PSkeleton from '@/components/ui/PSkeleton.vue'
import PTimeline from '@/components/ui/PTimeline.vue'
import PTree from '@/components/ui/PTree.vue'
import PSearchFilterBar from '@/components/ui/PSearchFilterBar.vue'

const sections = [
  ['cores', 'Cores'],
  ['tipografia', 'Tipografia'],
  ['espacamento', 'Espaçamento'],
  ['bordas', 'Bordas e Radius'],
  ['sombras', 'Sombras'],
  ['botoes', 'Button / IconButton'],
  ['formularios', 'Formulários'],
  ['feedback', 'Badge / Status / Tooltip / Alert / Toast'],
  ['overlays', 'Modal / Drawer'],
  ['navegacao', 'Tabs / Breadcrumb / Dropdown'],
  ['dados', 'Table / Pagination / Empty / Skeleton'],
  ['estrutura', 'Timeline / Tree / Search'],
  ['responsivo', 'Responsividade'],
] as const

const inputValue = ref('')
const inputError = ref('Patrimônio obrigatório')
const selectValue = ref('')
const comboValue = ref('')
const dateValue = ref('')
const checkValue = ref(true)
const switchValue = ref(true)
const radioValue = ref('a')
const tabValue = ref('itens')
const modalOpen = ref(false)
const drawerOpen = ref(false)
const page = ref(2)
const searchValue = ref('')

const comboOptions = [
  { label: 'STI — Infraestrutura', value: 'sti-infra' },
  { label: 'STI — Suporte', value: 'sti-suporte' },
  { label: 'Almoxarifado Central', value: 'almox' },
  { label: 'Depósito Central', value: 'deposito' },
]

const tableColumns = [
  { key: 'patrimonio', label: 'Patrimônio' },
  { key: 'descricao', label: 'Descrição' },
  { key: 'unidade', label: 'Unidade' },
  { key: 'status', label: 'Status', align: 'right' as const },
]
const tableRows = [
  { patrimonio: '102394', descricao: 'Notebook Dell Latitude 5420', unidade: 'STI', status: 'Ativo' },
  { patrimonio: '102395', descricao: 'Monitor LG 24"', unidade: 'Almoxarifado', status: 'Em transferência' },
  { patrimonio: '102396', descricao: 'Cadeira ergonômica', unidade: 'RH', status: 'Baixado' },
]

const timelineItems = [
  { title: 'Item transferido para STI', timestamp: '05/10/2026 14:20', variant: 'info' as const, description: 'Origem: Almoxarifado Central' },
  { title: 'Chamado #482 aberto', timestamp: '03/10/2026 09:02', variant: 'warning' as const, description: 'Defeito reportado na tela' },
  { title: 'Auditoria concluída', timestamp: '28/09/2026 17:45', variant: 'success' as const },
]

const treeNodes = [
  {
    label: 'Organização',
    value: 'org',
    children: [
      { label: 'STI', value: 'sti', children: [{ label: 'Infraestrutura', value: 'sti-infra' }, { label: 'Suporte', value: 'sti-suporte' }] },
      { label: 'Almoxarifado Central', value: 'almox' },
    ],
  },
]

const colorGroups = [
  { name: 'Primary', vars: ['50', '100', '200', '300', '400', '500', '600', '700', '800', '900'].map((s) => `--color-primary-${s}`) },
  { name: 'Secondary', vars: ['50', '100', '200', '300', '400', '500', '600', '700', '800', '900'].map((s) => `--color-secondary-${s}`) },
  { name: 'Accent', vars: ['50', '100', '200', '300', '400', '500', '600', '700', '800', '900'].map((s) => `--color-accent-${s}`) },
]

const semanticColors = [
  ['Success', '--color-success-500'],
  ['Warning', '--color-warning-500'],
  ['Error', '--color-error-500'],
  ['Info', '--color-info-500'],
]

const surfaceColors = [
  ['Background', '--color-background'],
  ['Surface', '--color-surface'],
  ['Surface elevated', '--color-surface-elevated'],
  ['Border', '--color-border'],
  ['Text primary', '--color-text-primary'],
  ['Text secondary', '--color-text-secondary'],
  ['Text muted', '--color-text-muted'],
]

const spacingScale = [1, 2, 3, 4, 5, 6, 8, 10, 12, 16, 20, 24]
const radiusScale = [
  ['xs', '2px'],
  ['sm', '3px'],
  ['md', '5px'],
  ['lg', '7px'],
  ['xl', '10px'],
]
</script>

<template>
  <div class="ds-page">
    <aside class="ds-sidebar">
      <div class="ds-sidebar__brand">
        <span class="ds-sidebar__mark">P</span>
        <div>
          <strong>Patrium</strong>
          <div class="ds-sidebar__sub">Design System</div>
        </div>
      </div>
      <nav class="ds-sidebar__nav">
        <a v-for="[id, label] in sections" :key="id" :href="`#${id}`">{{ label }}</a>
      </nav>
      <button class="ds-theme-toggle" @click="toggleTheme">
        {{ theme === 'dark' ? '☾ Dark' : '☀ Light' }} — alternar
      </button>
    </aside>

    <main class="ds-content">
      <header class="ds-hero">
        <h1>Patrium Design System</h1>
        <p>
          Fonte de verdade visual do Patrium. Linguagem corporativa, discreta e tecnológica —
          sem aparência de template SaaS. Todas as telas do produto devem reutilizar estes tokens
          e componentes, sem recriar variações paralelas.
        </p>
      </header>

      <!-- CORES -->
      <section id="cores" class="ds-section">
        <h2>Cores</h2>
        <p class="ds-section__desc">
          Neutros em cinza verdadeiro (sem tingimento azul). Primária em verde institucional
          profundo. Accent em bronze discreto para destaques pontuais. Dark mode é preto real.
        </p>

        <h3>Paletas de marca</h3>
        <div v-for="group in colorGroups" :key="group.name" class="ds-color-group">
          <span class="ds-color-group__label">{{ group.name }}</span>
          <div class="ds-swatch-row">
            <div v-for="v in group.vars" :key="v" class="ds-swatch">
              <div class="ds-swatch__color" :style="{ background: `var(${v})` }"></div>
              <code>{{ v.replace('--color-', '') }}</code>
            </div>
          </div>
        </div>

        <h3>Estados semânticos</h3>
        <div class="ds-swatch-row">
          <div v-for="[label, v] in semanticColors" :key="v" class="ds-swatch ds-swatch--lg">
            <div class="ds-swatch__color" :style="{ background: `var(${v})` }"></div>
            <code>{{ label }}</code>
          </div>
        </div>

        <h3>Superfícies &amp; texto (modo atual: {{ theme }})</h3>
        <div class="ds-swatch-row">
          <div v-for="[label, v] in surfaceColors" :key="v" class="ds-swatch ds-swatch--lg">
            <div class="ds-swatch__color ds-swatch__color--bordered" :style="{ background: `var(${v})` }"></div>
            <code>{{ label }}</code>
          </div>
        </div>
      </section>

      <!-- TIPOGRAFIA -->
      <section id="tipografia" class="ds-section">
        <h2>Tipografia</h2>
        <p class="ds-section__desc">Inter para interface, IBM Plex Mono para números e dados tabulares. Densidade operacional priorizada sobre espaçamento decorativo.</p>
        <div class="ds-type-sample"><span class="ds-type-tag">H1 / 28px / 600</span><h1 style="margin:4px 0">Inventário de Ativos</h1></div>
        <div class="ds-type-sample"><span class="ds-type-tag">H2 / 22px / 600</span><h2 style="margin:4px 0">Transferências em andamento</h2></div>
        <div class="ds-type-sample"><span class="ds-type-tag">H3 / 18px / 600</span><h3 style="margin:4px 0">Detalhes do item</h3></div>
        <div class="ds-type-sample"><span class="ds-type-tag">Body / 13.5px / 400</span><p style="margin:4px 0;font-size:13.5px">Texto padrão de interface para descrições, tabelas e formulários.</p></div>
        <div class="ds-type-sample"><span class="ds-type-tag">Label / 12.5px / 500</span><p style="margin:4px 0;font-size:12.5px;font-weight:500;color:var(--color-text-secondary)">UNIDADE RESPONSÁVEL</p></div>
        <div class="ds-type-sample"><span class="ds-type-tag">Caption / 12px / 400</span><p style="margin:4px 0;font-size:12px;color:var(--color-text-muted)">Atualizado há 3 minutos</p></div>
        <div class="ds-type-sample"><span class="ds-type-tag">Números / mono tabular</span><p style="margin:4px 0;font-family:var(--font-mono);font-size:14px">R$ 12.480,00 · Patrimônio 102394</p></div>
      </section>

      <!-- ESPAÇAMENTO -->
      <section id="espacamento" class="ds-section">
        <h2>Espaçamento</h2>
        <p class="ds-section__desc">Escala base-4px, consistente com Tailwind. Usada para padding, gap e margin em todos os componentes.</p>
        <div class="ds-spacing-row">
          <div v-for="s in spacingScale" :key="s" class="ds-spacing-item">
            <div class="ds-spacing-item__bar" :style="{ width: `${s * 4}px` }"></div>
            <code>{{ s * 4 }}px</code>
          </div>
        </div>
      </section>

      <!-- RADIUS -->
      <section id="bordas" class="ds-section">
        <h2>Bordas e Radius</h2>
        <p class="ds-section__desc">Linguagem discreta — sem arredondamento excessivo. Radius pequenos reforçam o caráter corporativo e técnico.</p>
        <div class="ds-swatch-row">
          <div v-for="[name, val] in radiusScale" :key="name" class="ds-radius-item">
            <div class="ds-radius-item__box" :style="{ borderRadius: val }"></div>
            <code>{{ name }} — {{ val }}</code>
          </div>
        </div>
      </section>

      <!-- SOMBRAS -->
      <section id="sombras" class="ds-section">
        <h2>Sombras</h2>
        <p class="ds-section__desc">Usadas apenas para hierarquia funcional (modais, drawers, menus flutuantes) — nunca decorativas.</p>
        <div class="ds-swatch-row">
          <div class="ds-shadow-item" style="box-shadow: var(--shadow-sm)">sm</div>
          <div class="ds-shadow-item" style="box-shadow: var(--shadow-md)">md</div>
          <div class="ds-shadow-item" style="box-shadow: var(--shadow-lg)">lg</div>
        </div>
      </section>

      <!-- BOTÕES -->
      <section id="botoes" class="ds-section">
        <h2>Button / IconButton</h2>
        <div class="ds-grid">
          <div class="ds-demo-card">
            <span class="ds-demo-card__label">Variants</span>
            <div class="ds-row">
              <PButton variant="primary">Primary</PButton>
              <PButton variant="secondary">Secondary</PButton>
              <PButton variant="ghost">Ghost</PButton>
              <PButton variant="danger">Danger</PButton>
            </div>
          </div>
          <div class="ds-demo-card">
            <span class="ds-demo-card__label">Sizes</span>
            <div class="ds-row">
              <PButton size="sm">Small</PButton>
              <PButton size="md">Medium</PButton>
              <PButton size="lg">Large</PButton>
            </div>
          </div>
          <div class="ds-demo-card">
            <span class="ds-demo-card__label">Estados</span>
            <div class="ds-row">
              <PButton>Default</PButton>
              <PButton loading>Loading</PButton>
              <PButton disabled>Disabled</PButton>
              <PButton block>Block</PButton>
            </div>
          </div>
          <div class="ds-demo-card">
            <span class="ds-demo-card__label">IconButton</span>
            <div class="ds-row">
              <PIconButton label="Editar" variant="ghost">
                <svg width="16" height="16" viewBox="0 0 16 16" fill="none"><path d="M11 2 14 5 5 14H2v-3L11 2Z" stroke="currentColor" stroke-width="1.3" /></svg>
              </PIconButton>
              <PIconButton label="Excluir" variant="secondary">
                <svg width="16" height="16" viewBox="0 0 16 16" fill="none"><path d="M3 4h10M6 4V2.5h4V4M4 4l.7 9.5h6.6L12 4" stroke="currentColor" stroke-width="1.3" /></svg>
              </PIconButton>
              <PIconButton label="Desabilitado" disabled>
                <svg width="16" height="16" viewBox="0 0 16 16" fill="none"><circle cx="8" cy="8" r="5" stroke="currentColor" stroke-width="1.3" /></svg>
              </PIconButton>
            </div>
          </div>
        </div>
      </section>

      <!-- FORMULÁRIOS -->
      <section id="formularios" class="ds-section">
        <h2>Formulários</h2>
        <div class="ds-grid">
          <div class="ds-demo-card">
            <span class="ds-demo-card__label">Input</span>
            <PInput v-model="inputValue" label="Número de patrimônio" placeholder="Ex: 102394" hint="Informe apenas números" />
            <PInput v-model="inputValue" label="Com erro" :error="inputError" />
            <PInput label="Desabilitado" placeholder="—" disabled />
          </div>
          <div class="ds-demo-card">
            <span class="ds-demo-card__label">Select</span>
            <PSelect v-model="selectValue" label="Unidade" placeholder="Selecione" :options="comboOptions" />
          </div>
          <div class="ds-demo-card">
            <span class="ds-demo-card__label">Combobox</span>
            <PCombobox v-model="comboValue" label="Localização" placeholder="Buscar localização..." :options="comboOptions" />
          </div>
          <div class="ds-demo-card">
            <span class="ds-demo-card__label">DatePicker</span>
            <PDatePicker v-model="dateValue" label="Data da transferência" />
          </div>
          <div class="ds-demo-card">
            <span class="ds-demo-card__label">Checkbox / Radio / Switch</span>
            <div class="ds-col">
              <PCheckbox v-model="checkValue" label="Confirmar recebimento" />
              <PCheckbox label="Desabilitado" disabled />
              <PRadio v-model="radioValue" name="demo-radio" value="a" label="Opção A" />
              <PRadio v-model="radioValue" name="demo-radio" value="b" label="Opção B" />
              <PSwitch v-model="switchValue" label="Notificações ativas" />
            </div>
          </div>
        </div>
      </section>

      <!-- FEEDBACK -->
      <section id="feedback" class="ds-section">
        <h2>Badge / Status / Tooltip / Alert / Toast</h2>
        <div class="ds-grid">
          <div class="ds-demo-card">
            <span class="ds-demo-card__label">Badge</span>
            <div class="ds-row">
              <PBadge>Neutral</PBadge>
              <PBadge variant="primary">Primary</PBadge>
              <PBadge variant="success">Ativo</PBadge>
              <PBadge variant="warning">Pendente</PBadge>
              <PBadge variant="error">Baixado</PBadge>
              <PBadge variant="info">Info</PBadge>
            </div>
          </div>
          <div class="ds-demo-card">
            <span class="ds-demo-card__label">Status</span>
            <div class="ds-col">
              <PStatus variant="success" label="Operacional" />
              <PStatus variant="warning" label="Em manutenção" />
              <PStatus variant="error" label="Indisponível" />
              <PStatus variant="info" label="Em transferência" />
            </div>
          </div>
          <div class="ds-demo-card">
            <span class="ds-demo-card__label">Tooltip</span>
            <PTooltip text="Unidade responsável pelo ativo">
              <PButton variant="secondary" size="sm">Passe o mouse</PButton>
            </PTooltip>
          </div>
          <div class="ds-demo-card">
            <span class="ds-demo-card__label">Toast</span>
            <PButton size="sm" @click="pushToast('Item transferido com sucesso.', { variant: 'success', title: 'Transferência concluída' })">Disparar toast</PButton>
          </div>
        </div>
        <div class="ds-col" style="margin-top:12px">
          <PAlert title="Auditoria pendente" variant="warning" closable>Este item não possui auditoria registrada nos últimos 12 meses.</PAlert>
          <PAlert title="Transferência concluída" variant="success">O item foi recebido pela unidade de destino.</PAlert>
          <PAlert title="Erro ao salvar" variant="error">Verifique os campos obrigatórios e tente novamente.</PAlert>
        </div>
      </section>

      <!-- OVERLAYS -->
      <section id="overlays" class="ds-section">
        <h2>Modal / Drawer</h2>
        <div class="ds-row">
          <PButton @click="modalOpen = true">Abrir Modal</PButton>
          <PButton variant="secondary" @click="drawerOpen = true">Abrir Drawer</PButton>
        </div>
        <PModal :open="modalOpen" title="Confirmar transferência" @close="modalOpen = false">
          <p>Deseja transferir o item <strong>102394</strong> para a unidade <strong>STI</strong>?</p>
          <template #footer>
            <PButton variant="secondary" @click="modalOpen = false">Cancelar</PButton>
            <PButton @click="modalOpen = false">Confirmar</PButton>
          </template>
        </PModal>
        <PDrawer :open="drawerOpen" title="Detalhes do Item" @close="drawerOpen = false">
          <p>Patrimônio 102394 — Notebook Dell Latitude 5420.</p>
        </PDrawer>
      </section>

      <!-- NAVEGAÇÃO -->
      <section id="navegacao" class="ds-section">
        <h2>Tabs / Breadcrumb / Dropdown</h2>
        <div class="ds-demo-card">
          <span class="ds-demo-card__label">Breadcrumb</span>
          <PBreadcrumb :items="[{ label: 'Inventário', href: '#' }, { label: 'Equipamentos', href: '#' }, { label: 'Patrimônio 102394' }]" />
        </div>
        <div class="ds-demo-card">
          <span class="ds-demo-card__label">Tabs</span>
          <PTabs v-model="tabValue" :tabs="[{ label: 'Itens', value: 'itens' }, { label: 'Histórico', value: 'historico' }, { label: 'Auditoria', value: 'auditoria' }]" />
        </div>
        <div class="ds-demo-card">
          <span class="ds-demo-card__label">Dropdown</span>
          <PDropdown :items="[{ label: 'Editar', value: 'edit' }, { label: 'Duplicar', value: 'dup' }, { label: 'Excluir', value: 'del', danger: true }]">
            <template #trigger><PButton variant="secondary" size="sm">Ações ▾</PButton></template>
          </PDropdown>
        </div>
      </section>

      <!-- DADOS -->
      <section id="dados" class="ds-section">
        <h2>Table / Pagination / Empty State / Skeleton</h2>
        <PTable :columns="tableColumns" :rows="tableRows">
          <template #cell-status="{ row }">
            <PBadge :variant="row.status === 'Ativo' ? 'success' : row.status === 'Baixado' ? 'error' : 'warning'">{{ row.status }}</PBadge>
          </template>
        </PTable>
        <div class="ds-row" style="margin-top:12px"><PPagination v-model:page="page" :total-pages="5" /></div>

        <div class="ds-grid" style="margin-top:16px">
          <div class="ds-demo-card">
            <span class="ds-demo-card__label">Table loading</span>
            <PTable :columns="tableColumns" :rows="[]" loading />
          </div>
          <div class="ds-demo-card">
            <span class="ds-demo-card__label">Empty State</span>
            <PEmptyState title="Nenhum chamado aberto" description="Este item não possui chamados relacionados.">
              <template #action><PButton size="sm">Abrir chamado</PButton></template>
            </PEmptyState>
          </div>
          <div class="ds-demo-card">
            <span class="ds-demo-card__label">Skeleton</span>
            <div class="ds-col">
              <PSkeleton width="60%" />
              <PSkeleton width="90%" />
              <PSkeleton width="40%" />
              <div class="ds-row"><PSkeleton width="32px" height="32px" rounded /><PSkeleton width="120px" /></div>
            </div>
          </div>
        </div>
      </section>

      <!-- ESTRUTURA -->
      <section id="estrutura" class="ds-section">
        <h2>Timeline / Tree / Search &amp; Filter</h2>
        <div class="ds-grid">
          <div class="ds-demo-card">
            <span class="ds-demo-card__label">Timeline</span>
            <PTimeline :items="timelineItems" />
          </div>
          <div class="ds-demo-card">
            <span class="ds-demo-card__label">Tree</span>
            <PTree :nodes="treeNodes" />
          </div>
        </div>
        <div class="ds-demo-card" style="margin-top:12px">
          <span class="ds-demo-card__label">Search / Filter Bar</span>
          <PSearchFilterBar v-model="searchValue" placeholder="Buscar por patrimônio, descrição...">
            <template #filters>
              <PBadge variant="primary">Unidade: STI</PBadge>
              <PBadge variant="primary">Status: Ativo</PBadge>
            </template>
          </PSearchFilterBar>
        </div>
      </section>

      <!-- RESPONSIVO -->
      <section id="responsivo" class="ds-section">
        <h2>Responsividade</h2>
        <p class="ds-section__desc">
          Breakpoints de referência: <code>desktop ≥ 1024px</code>, <code>tablet 768–1023px</code>,
          <code>smartphone &lt; 768px</code>. Componentes devem reduzir densidade de colunas
          e empilhar verticalmente abaixo de 768px, nunca esconder ações críticas.
        </p>
        <div class="ds-resp-row">
          <div class="ds-resp-frame ds-resp-frame--desktop"><span>Desktop · 1024px+</span><PTable :columns="tableColumns" :rows="tableRows.slice(0, 1)" /></div>
          <div class="ds-resp-frame ds-resp-frame--tablet"><span>Tablet · 768px</span><PTable :columns="tableColumns" :rows="tableRows.slice(0, 1)" /></div>
          <div class="ds-resp-frame ds-resp-frame--mobile"><span>Mobile · 375px</span><PTable :columns="tableColumns" :rows="tableRows.slice(0, 1)" /></div>
        </div>
      </section>
    </main>
  </div>
</template>

<style scoped>
.ds-page { display: flex; min-height: 100vh; }

.ds-sidebar {
  width: 240px;
  flex-shrink: 0;
  position: sticky;
  top: 0;
  height: 100vh;
  display: flex;
  flex-direction: column;
  padding: 20px 16px;
  border-right: 1px solid var(--color-border);
  background: var(--color-surface);
  gap: 20px;
}
.ds-sidebar__brand { display: flex; align-items: center; gap: 10px; }
.ds-sidebar__mark {
  width: 30px; height: 30px; border-radius: var(--radius-sm);
  background: var(--color-primary-600); color: var(--color-text-on-primary);
  display: flex; align-items: center; justify-content: center; font-weight: 700; font-size: 14px;
}
.ds-sidebar__brand strong { font-size: 14px; color: var(--color-text-primary); }
.ds-sidebar__sub { font-size: 11px; color: var(--color-text-muted); }
.ds-sidebar__nav { display: flex; flex-direction: column; gap: 2px; flex: 1; overflow-y: auto; }
.ds-sidebar__nav a { font-size: 13px; color: var(--color-text-secondary); text-decoration: none; padding: 6px 8px; border-radius: var(--radius-xs); }
.ds-sidebar__nav a:hover { background: var(--color-background); color: var(--color-text-primary); }
.ds-theme-toggle {
  font-size: 12.5px; padding: 7px 10px; border-radius: var(--radius-sm);
  border: 1px solid var(--color-border-strong); background: var(--color-surface); color: var(--color-text-primary); cursor: pointer;
}
.ds-theme-toggle:hover { background: var(--color-background); }

.ds-content { flex: 1; padding: 32px 40px 80px; max-width: 1100px; }
.ds-hero h1 { margin: 0 0 8px; }
.ds-hero p { margin: 0; color: var(--color-text-secondary); max-width: 640px; font-size: 13.5px; }

.ds-section { margin-top: 48px; padding-top: 24px; border-top: 1px solid var(--color-border); }
.ds-section h2 { margin: 0 0 6px; }
.ds-section h3 { margin: 24px 0 10px; font-size: 13px; text-transform: uppercase; letter-spacing: 0.04em; color: var(--color-text-muted); }
.ds-section__desc { margin: 0 0 16px; color: var(--color-text-secondary); font-size: 13.5px; max-width: 680px; }

.ds-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(260px, 1fr)); gap: 14px; }
.ds-demo-card { border: 1px solid var(--color-border); border-radius: var(--radius-md); padding: 14px; background: var(--color-surface); display: flex; flex-direction: column; gap: 10px; }
.ds-demo-card__label { font-size: 11.5px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.04em; color: var(--color-text-muted); }
.ds-row { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.ds-col { display: flex; flex-direction: column; gap: 10px; }

.ds-color-group { margin-bottom: 14px; }
.ds-color-group__label { font-size: 12.5px; font-weight: 500; color: var(--color-text-secondary); display: block; margin-bottom: 6px; }
.ds-swatch-row { display: flex; gap: 10px; flex-wrap: wrap; }
.ds-swatch { display: flex; flex-direction: column; align-items: center; gap: 4px; }
.ds-swatch__color { width: 48px; height: 48px; border-radius: var(--radius-sm); }
.ds-swatch__color--bordered { border: 1px solid var(--color-border); }
.ds-swatch--lg .ds-swatch__color { width: 64px; }
.ds-swatch code { font-size: 10.5px; color: var(--color-text-muted); }

.ds-type-sample { padding: 10px 0; border-bottom: 1px dashed var(--color-border); }
.ds-type-tag { font-size: 11px; color: var(--color-text-muted); font-family: var(--font-mono); }

.ds-spacing-row { display: flex; flex-direction: column; gap: 8px; }
.ds-spacing-item { display: flex; align-items: center; gap: 10px; }
.ds-spacing-item__bar { height: 10px; background: var(--color-primary-500); border-radius: 2px; }
.ds-spacing-item code { font-size: 12px; color: var(--color-text-muted); width: 48px; }

.ds-radius-item { display: flex; flex-direction: column; align-items: center; gap: 6px; }
.ds-radius-item__box { width: 56px; height: 56px; background: var(--color-primary-100); border: 1px solid var(--color-primary-300); }
.ds-radius-item code { font-size: 11px; color: var(--color-text-muted); }

.ds-shadow-item {
  width: 120px; height: 72px; display: flex; align-items: center; justify-content: center;
  background: var(--color-surface-elevated); border-radius: var(--radius-md); font-size: 12px; color: var(--color-text-muted);
}

.ds-resp-row { display: flex; gap: 16px; flex-wrap: wrap; align-items: flex-start; }
.ds-resp-frame { display: flex; flex-direction: column; gap: 8px; border: 1px dashed var(--color-border-strong); padding: 10px; border-radius: var(--radius-md); }
.ds-resp-frame span { font-size: 11.5px; color: var(--color-text-muted); }
.ds-resp-frame--desktop { width: 480px; }
.ds-resp-frame--tablet { width: 340px; }
.ds-resp-frame--mobile { width: 220px; }

@media (max-width: 1024px) {
  .ds-sidebar { display: none; }
  .ds-content { padding: 24px; }
}
</style>
