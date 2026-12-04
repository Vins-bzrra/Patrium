<script setup lang="ts">
import { computed, onMounted, ref, watchEffect } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { setBreadcrumb } from '@/composables/useBreadcrumb'
import { UNIT_TYPE_LABELS, ITEM_STATUS_LABELS, TRANSFER_STATUS_LABELS, TICKET_STATUS_LABELS } from '@/data/enums'
import { itemStatusVariant, transferStatusVariant, ticketStatusVariant } from '@/utils/status'
import { units, loadUnits, loadLocations, loadCategories, unitChildren, setUnitActive, type OrgUnit } from '@/store/orgActions'
import { useRelated } from '@/composables/useRelated'
import { pushToast } from '@/composables/useToast'
import PBadge from '@/components/ui/PBadge.vue'
import PButton from '@/components/ui/PButton.vue'
import PTabs from '@/components/ui/PTabs.vue'
import PEmptyState from '@/components/ui/PEmptyState.vue'
import AppIcon from '@/components/icons/AppIcon.vue'
import UnitFormDrawer from '@/components/organization/UnitFormDrawer.vue'
import ToggleActiveModal from '@/components/organization/ToggleActiveModal.vue'

const route = useRoute()
const router = useRouter()

const unit = computed<OrgUnit | undefined>(() => units.find((u) => u.id === route.params.id))
const parentUnit = computed(() => units.find((u) => u.id === unit.value?.parent))
const children = computed(() => (unit.value ? unitChildren(unit.value.id) : []))
// Itens, transferências e chamados da unidade (com subunidades), filtrados no backend.
const { items, transfers, tickets } = useRelated('unidadeId', () => unit.value?.id)

onMounted(async () => {
  await Promise.all([loadUnits(), loadLocations(), loadCategories()])
})

watchEffect(() => {
  if (!unit.value) return
  setBreadcrumb([
    { label: 'Organização', to: '/organizacao' },
    { label: unit.value.name },
  ])
})

const tab = ref('visao-geral')
const tabs = computed(() => [
  { label: 'Visão geral', value: 'visao-geral' },
  { label: `Subunidades (${children.value.length})`, value: 'subunidades' },
  { label: `Itens (${items.value.length})`, value: 'itens' },
  { label: `Transferências (${transfers.value.length})`, value: 'transferencias' },
  { label: `Chamados (${tickets.value.length})`, value: 'chamados' },
  { label: 'Auditoria', value: 'auditoria' },
])

const formOpen = ref(false)
const subFormOpen = ref(false)
const toggleOpen = ref(false)

async function toggleActive() {
  if (!unit.value) return
  const willActivate = !unit.value.active
  await setUnitActive(unit.value, willActivate)
  pushToast(`Unidade "${unit.value.name}" ${willActivate ? 'reativada' : 'inativada'}.`, { variant: 'success' })
  toggleOpen.value = false
}
</script>

<template>
  <div v-if="unit" class="und">
    <header class="und__header">
      <div class="und__text">
        <div class="und__title-row">
          <h1>{{ unit.name }}</h1>
          <PBadge variant="neutral">{{ UNIT_TYPE_LABELS[unit.type] }}</PBadge>
          <PBadge :variant="unit.active ? 'success' : 'neutral'">{{ unit.active ? 'Ativa' : 'Inativa' }}</PBadge>
        </div>
        <p v-if="parentUnit" class="und__sub">Subordinada a <RouterLink :to="`/organizacao/unidades/${parentUnit.id}`">{{ parentUnit.name }}</RouterLink></p>
      </div>
      <div class="und__actions">
        <PButton variant="secondary" size="sm" @click="subFormOpen = true">Nova subunidade</PButton>
        <PButton variant="secondary" size="sm" @click="formOpen = true">Editar</PButton>
        <PButton :variant="unit.active ? 'danger' : 'primary'" size="sm" @click="toggleOpen = true">{{ unit.active ? 'Inativar' : 'Reativar' }}</PButton>
      </div>
    </header>

    <!-- Relações contextuais -->
    <div class="und__relations">
      <RouterLink v-if="parentUnit" :to="`/organizacao/unidades/${parentUnit.id}`" class="und__relation">
        <AppIcon name="building" :size="15" />
        <div><span>Unidade superior</span><strong>{{ parentUnit.name }}</strong></div>
      </RouterLink>
      <button class="und__relation" @click="tab = 'subunidades'">
        <AppIcon name="org" :size="15" />
        <div><span>Subunidades</span><strong>{{ children.length }}</strong></div>
      </button>
      <button class="und__relation" @click="tab = 'itens'">
        <AppIcon name="inventory" :size="15" />
        <div><span>Itens</span><strong>{{ items.length }}</strong></div>
      </button>
      <button class="und__relation" @click="tab = 'transferencias'">
        <AppIcon name="transfer" :size="15" />
        <div><span>Transferências</span><strong>{{ transfers.length }}</strong></div>
      </button>
      <button class="und__relation" @click="tab = 'chamados'">
        <AppIcon name="ticket" :size="15" />
        <div><span>Chamados</span><strong>{{ tickets.length }}</strong></div>
      </button>
      <RouterLink :to="`/auditoria?entidade=UnidadeOrganizacional&id=${unit.id}`" class="und__relation">
        <AppIcon name="audit" :size="15" />
        <div><span>Auditoria</span><strong>Ver trilha</strong></div>
      </RouterLink>
    </div>

    <div class="und__tabs-wrap">
      <PTabs v-model="tab" :tabs="tabs" class="und__tabs" />
    </div>

    <section v-if="tab === 'visao-geral'" class="und__panel">
      <div class="und__data-grid">
        <div class="und__data"><span>Unidade superior</span><strong>{{ parentUnit?.name ?? '— Raiz da estrutura' }}</strong></div>
        <div class="und__data"><span>Subunidades diretas</span><strong>{{ children.length }}</strong></div>
      </div>
      <PButton size="sm" variant="secondary" class="und__new-sub" @click="router.push({ path: '/organizacao', query: { secao: 'unidades' } })">
        Ir para a árvore de unidades
      </PButton>
    </section>

    <section v-else-if="tab === 'subunidades'" class="und__panel">
      <ul v-if="children.length" class="und__list">
        <li v-for="c in children" :key="c.id">
          <RouterLink :to="`/organizacao/unidades/${c.id}`" class="und__list-row">
            <div><strong>{{ c.name }}</strong><span>{{ UNIT_TYPE_LABELS[c.type] }}</span></div>
            <PBadge :variant="c.active ? 'success' : 'neutral'">{{ c.active ? 'Ativa' : 'Inativa' }}</PBadge>
          </RouterLink>
        </li>
      </ul>
      <PEmptyState v-else title="Nenhuma subunidade" description="Esta unidade ainda não possui subunidades cadastradas." />
    </section>

    <section v-else-if="tab === 'itens'" class="und__panel">
      <ul v-if="items.length" class="und__list">
        <li v-for="i in items" :key="i.id">
          <RouterLink :to="`/inventario/${i.id}`" class="und__list-row">
            <div><strong>{{ i.description }}</strong><span>Patrimônio {{ i.id }} · {{ i.location }}</span></div>
            <PBadge :variant="itemStatusVariant(i.status)">{{ ITEM_STATUS_LABELS[i.status] }}</PBadge>
          </RouterLink>
        </li>
      </ul>
      <PEmptyState v-else title="Nenhum item nesta unidade" />
    </section>

    <section v-else-if="tab === 'transferencias'" class="und__panel">
      <ul v-if="transfers.length" class="und__list">
        <li v-for="t in transfers" :key="t.id">
          <RouterLink :to="`/transferencias/${t.id}`" class="und__list-row">
            <div><strong>{{ t.id }}</strong><span>{{ t.items.length }} {{ t.items.length === 1 ? 'item' : 'itens' }} → {{ t.destination }}</span></div>
            <PBadge :variant="transferStatusVariant(t.status)">{{ TRANSFER_STATUS_LABELS[t.status] }}</PBadge>
          </RouterLink>
        </li>
      </ul>
      <PEmptyState v-else title="Nenhuma transferência envolvendo esta unidade" />
    </section>

    <section v-else-if="tab === 'chamados'" class="und__panel">
      <ul v-if="tickets.length" class="und__list">
        <li v-for="t in tickets" :key="t.id">
          <RouterLink :to="`/chamados/${t.id}`" class="und__list-row">
            <div><strong>#{{ t.id }} — {{ t.title }}</strong><span>{{ t.requester }}</span></div>
            <PBadge :variant="ticketStatusVariant(t.status)">{{ TICKET_STATUS_LABELS[t.status] }}</PBadge>
          </RouterLink>
        </li>
      </ul>
      <PEmptyState v-else title="Nenhum chamado nesta unidade" />
    </section>

    <section v-else-if="tab === 'auditoria'" class="und__panel und__panel--empty">
      <p>Os eventos de auditoria relacionados a esta unidade aparecem na trilha geral.</p>
      <RouterLink :to="`/auditoria?entidade=UnidadeOrganizacional&id=${unit.id}`">Ver na auditoria completa →</RouterLink>
    </section>

    <UnitFormDrawer :open="formOpen" :unit="unit" @close="formOpen = false" />
    <UnitFormDrawer :open="subFormOpen" :default-parent="unit.id" @close="subFormOpen = false" />
    <ToggleActiveModal
      :open="toggleOpen"
      :active="unit.active"
      :name="unit.name"
      impact="Itens, transferências e chamados desta unidade continuam visíveis, mas ela deixa de aparecer para novos cadastros e transferências enquanto inativa."
      @close="toggleOpen = false"
      @confirm="toggleActive"
    />
  </div>
</template>

<style scoped>
.und { display: flex; flex-direction: column; gap: 18px; }

.und__header { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; flex-wrap: wrap; }
.und__title-row { display: flex; align-items: center; gap: 8px; }
.und__title-row h1 { margin: 0; }
.und__sub { margin: 4px 0 0; font-size: 13px; color: var(--color-text-secondary); }
.und__sub a { color: var(--color-primary-600); text-decoration: none; }
.und__sub a:hover { text-decoration: underline; }
.und__actions { display: flex; gap: 8px; flex-shrink: 0; }

.und__relations { display: grid; grid-template-columns: repeat(auto-fit, minmax(160px, 1fr)); gap: 10px; }
.und__relation {
  display: flex; align-items: center; gap: 10px;
  padding: 10px 12px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  text-decoration: none;
  cursor: pointer;
  text-align: left;
  font-family: var(--font-sans);
}
.und__relation:hover { border-color: var(--color-primary-400); }
.und__relation svg { color: var(--color-text-muted); flex-shrink: 0; }
.und__relation div { display: flex; flex-direction: column; min-width: 0; }
.und__relation span { font-size: 11px; color: var(--color-text-muted); }
.und__relation strong { font-size: 13px; color: var(--color-text-primary); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.und__tabs-wrap { overflow-x: auto; }
.und__tabs { min-width: max-content; }

.und__panel { background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-md); padding: 18px; }
.und__panel--empty { display: flex; flex-direction: column; gap: 8px; font-size: 13px; color: var(--color-text-secondary); }
.und__panel--empty a { color: var(--color-primary-600); text-decoration: none; align-self: flex-start; }
.und__panel--empty a:hover { text-decoration: underline; }

.und__data-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 16px; margin-bottom: 16px; }
.und__data { display: flex; flex-direction: column; gap: 4px; }
.und__data span { font-size: 11.5px; color: var(--color-text-muted); text-transform: uppercase; letter-spacing: 0.03em; }
.und__data strong { font-size: 13.5px; color: var(--color-text-primary); }

.und__list { list-style: none; margin: 0; padding: 0; }
.und__list-row {
  display: flex; align-items: center; justify-content: space-between; gap: 10px;
  padding: 10px 4px;
  border-bottom: 1px solid var(--color-border);
  text-decoration: none;
}
.und__list li:last-child .und__list-row { border-bottom: none; }
.und__list-row:hover { background: var(--color-background); }
.und__list-row div { display: flex; flex-direction: column; }
.und__list-row strong { font-size: 13px; color: var(--color-text-primary); }
.und__list-row span { font-size: 11.5px; color: var(--color-text-muted); }

@media (max-width: 767px) {
  .und__header { flex-direction: column; align-items: stretch; }
  .und__actions { width: 100%; }
  .und__actions .p-btn { flex: 1; }
}
</style>
