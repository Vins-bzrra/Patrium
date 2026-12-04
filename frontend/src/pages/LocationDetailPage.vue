<script setup lang="ts">
import { computed, onMounted, ref, watch, watchEffect } from 'vue'
import { useRoute } from 'vue-router'
import { ITEM_STATUS_LABELS, TRANSFER_STATUS_LABELS } from '@/data/enums'
import { setBreadcrumb } from '@/composables/useBreadcrumb'
import { itemStatusVariant, transferStatusVariant } from '@/utils/status'
import {
  locations,
  loadUnits,
  loadLocations,
  locationHistory,
  setLocationActive,
  type OrgLocation,
  type LocationHistoryEntry,
} from '@/store/orgActions'
import { useRelated } from '@/composables/useRelated'
import { pushToast } from '@/composables/useToast'
import PBadge from '@/components/ui/PBadge.vue'
import PButton from '@/components/ui/PButton.vue'
import PTabs from '@/components/ui/PTabs.vue'
import PEmptyState from '@/components/ui/PEmptyState.vue'
import AppIcon from '@/components/icons/AppIcon.vue'
import LocationFormDrawer from '@/components/organization/LocationFormDrawer.vue'
import ToggleActiveModal from '@/components/organization/ToggleActiveModal.vue'

const route = useRoute()

const location = computed<OrgLocation | undefined>(() => locations.find((l) => l.id === route.params.id))
// Itens presentes na localização e transferências que os envolvem, filtrados no backend.
const { items, transfers } = useRelated('localizacaoId', () => location.value?.id)
const history = ref<LocationHistoryEntry[]>([])

onMounted(async () => {
  await Promise.all([loadUnits(), loadLocations()])
})

watch(
  () => location.value?.id,
  async (id) => {
    if (!id) return
    history.value = await locationHistory(id)
  },
  { immediate: true },
)

watchEffect(() => {
  if (!location.value) return
  setBreadcrumb([
    { label: 'Organização', to: '/organizacao' },
    { label: location.value.name },
  ])
})

const tab = ref('itens')
const tabs = computed(() => [
  { label: `Itens presentes (${items.value.length})`, value: 'itens' },
  { label: `Transferências (${transfers.value.length})`, value: 'transferencias' },
  { label: 'Histórico', value: 'historico' },
  { label: 'Auditoria', value: 'auditoria' },
])

const formOpen = ref(false)
const toggleOpen = ref(false)

async function toggleActive() {
  if (!location.value) return
  const willActivate = !location.value.active
  await setLocationActive(location.value, willActivate)
  pushToast(`Localização "${location.value.name}" ${willActivate ? 'reativada' : 'inativada'}.`, { variant: 'success' })
  toggleOpen.value = false
}
</script>

<template>
  <div v-if="location" class="lod">
    <header class="lod__header">
      <div class="lod__text">
        <div class="lod__title-row">
          <h1>{{ location.name }}</h1>
          <PBadge :variant="location.active ? 'success' : 'neutral'">{{ location.active ? 'Ativa' : 'Inativa' }}</PBadge>
        </div>
        <p class="lod__sub">{{ location.description ?? 'Sem descrição cadastrada.' }}</p>
      </div>
      <div class="lod__actions">
        <PButton variant="secondary" size="sm" @click="formOpen = true">Editar</PButton>
        <PButton :variant="location.active ? 'danger' : 'primary'" size="sm" @click="toggleOpen = true">{{ location.active ? 'Inativar' : 'Reativar' }}</PButton>
      </div>
    </header>

    <p class="lod__note">
      <AppIcon name="link" :size="13" />
      Localização física — independente da unidade responsável por cada item. Dois itens na mesma sala podem pertencer a unidades diferentes.
    </p>

    <div class="lod__relations">
      <button class="lod__relation" @click="tab = 'itens'">
        <AppIcon name="inventory" :size="15" />
        <div><span>Itens presentes</span><strong>{{ items.length }}</strong></div>
      </button>
      <button class="lod__relation" @click="tab = 'transferencias'">
        <AppIcon name="transfer" :size="15" />
        <div><span>Transferências</span><strong>{{ transfers.length }}</strong></div>
      </button>
      <RouterLink :to="`/auditoria?entidade=Localizacao&id=${location.id}`" class="lod__relation">
        <AppIcon name="audit" :size="15" />
        <div><span>Auditoria</span><strong>Ver trilha</strong></div>
      </RouterLink>
    </div>

    <div class="lod__tabs-wrap">
      <PTabs v-model="tab" :tabs="tabs" class="lod__tabs" />
    </div>

    <section v-if="tab === 'itens'" class="lod__panel">
      <ul v-if="items.length" class="lod__list">
        <li v-for="i in items" :key="i.id">
          <RouterLink :to="`/inventario/${i.id}`" class="lod__list-row">
            <div><strong>{{ i.description }}</strong><span>Patrimônio {{ i.id }} · Unidade: {{ i.unit }}</span></div>
            <PBadge :variant="itemStatusVariant(i.status)">{{ ITEM_STATUS_LABELS[i.status] }}</PBadge>
          </RouterLink>
        </li>
      </ul>
      <PEmptyState v-else title="Nenhum item nesta localização" />
    </section>

    <section v-else-if="tab === 'transferencias'" class="lod__panel">
      <ul v-if="transfers.length" class="lod__list">
        <li v-for="t in transfers" :key="t.id">
          <RouterLink :to="`/transferencias/${t.id}`" class="lod__list-row">
            <div><strong>{{ t.id }}</strong><span>{{ t.items.length }} {{ t.items.length === 1 ? 'item' : 'itens' }} → {{ t.destination }}</span></div>
            <PBadge :variant="transferStatusVariant(t.status)">{{ TRANSFER_STATUS_LABELS[t.status] }}</PBadge>
          </RouterLink>
        </li>
      </ul>
      <PEmptyState v-else title="Nenhuma transferência envolvendo itens desta localização" />
    </section>

    <section v-else-if="tab === 'historico'" class="lod__panel">
      <ul v-if="history.length" class="lod__list">
        <li v-for="(h, i) in history" :key="i">
          <RouterLink :to="`/inventario/${h.itemId}`" class="lod__list-row">
            <div><strong>{{ h.itemDescription }}</strong><span>{{ h.actor }} · {{ h.timestamp }}</span></div>
          </RouterLink>
        </li>
      </ul>
      <PEmptyState v-else title="Nenhuma movimentação registrada" description="Entradas e saídas de itens nesta localização aparecem aqui." />
    </section>

    <section v-else-if="tab === 'auditoria'" class="lod__panel lod__panel--empty">
      <p>Os eventos de auditoria relacionados a esta localização aparecem na trilha geral.</p>
      <RouterLink :to="`/auditoria?entidade=Localizacao&id=${location.id}`">Ver na auditoria completa →</RouterLink>
    </section>

    <LocationFormDrawer :open="formOpen" :location="location" @close="formOpen = false" />
    <ToggleActiveModal
      :open="toggleOpen"
      :active="location.active"
      :name="location.name"
      impact="Itens já registrados nesta localização continuam visíveis, mas ela deixa de aparecer como opção para novos itens enquanto inativa."
      @close="toggleOpen = false"
      @confirm="toggleActive"
    />
  </div>
</template>

<style scoped>
.lod { display: flex; flex-direction: column; gap: 18px; }

.lod__header { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; flex-wrap: wrap; }
.lod__title-row { display: flex; align-items: center; gap: 8px; }
.lod__title-row h1 { margin: 0; }
.lod__sub { margin: 4px 0 0; font-size: 13px; color: var(--color-text-secondary); }
.lod__actions { display: flex; gap: 8px; flex-shrink: 0; }

.lod__note {
  display: flex; align-items: center; gap: 8px;
  margin: 0; padding: 10px 12px;
  background: var(--color-info-bg); border: 1px solid var(--color-info-border);
  border-radius: var(--radius-sm); color: var(--color-info-600); font-size: 12.5px;
}

.lod__relations { display: grid; grid-template-columns: repeat(auto-fit, minmax(160px, 1fr)); gap: 10px; }
.lod__relation {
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
.lod__relation:hover { border-color: var(--color-primary-400); }
.lod__relation svg { color: var(--color-text-muted); flex-shrink: 0; }
.lod__relation div { display: flex; flex-direction: column; min-width: 0; }
.lod__relation span { font-size: 11px; color: var(--color-text-muted); }
.lod__relation strong { font-size: 13px; color: var(--color-text-primary); }

.lod__tabs-wrap { overflow-x: auto; }
.lod__tabs { min-width: max-content; }

.lod__panel { background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-md); padding: 18px; }
.lod__panel--empty { display: flex; flex-direction: column; gap: 8px; font-size: 13px; color: var(--color-text-secondary); }
.lod__panel--empty a { color: var(--color-primary-600); text-decoration: none; align-self: flex-start; }
.lod__panel--empty a:hover { text-decoration: underline; }

.lod__list { list-style: none; margin: 0; padding: 0; }
.lod__list-row {
  display: flex; align-items: center; justify-content: space-between; gap: 10px;
  padding: 10px 4px;
  border-bottom: 1px solid var(--color-border);
  text-decoration: none;
}
.lod__list li:last-child .lod__list-row { border-bottom: none; }
.lod__list-row:hover { background: var(--color-background); }
.lod__list-row div { display: flex; flex-direction: column; }
.lod__list-row strong { font-size: 13px; color: var(--color-text-primary); }
.lod__list-row span { font-size: 11.5px; color: var(--color-text-muted); }

@media (max-width: 767px) {
  .lod__header { flex-direction: column; align-items: stretch; }
  .lod__actions { width: 100%; }
  .lod__actions .p-btn { flex: 1; }
}
</style>
