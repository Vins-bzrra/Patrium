<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { setBreadcrumb } from '@/composables/useBreadcrumb'
import {
  units,
  locations,
  categories,
  type OrgUnit,
  type OrgLocation,
  type ItemCategory,
  loadUnits,
  loadLocations,
  loadCategories,
  loadOrgCounts,
  unitItemCount,
  unitTransferCount,
  unitTicketCount,
  categoryItemCount,
  setUnitActive,
  setLocationActive,
  setCategoryActive,
} from '@/store/orgActions'
import { pushToast } from '@/composables/useToast'
import PPageHeader from '@/components/ui/PPageHeader.vue'
import PTabs from '@/components/ui/PTabs.vue'
import PTree, { type PTreeNode } from '@/components/ui/PTree.vue'
import PButton from '@/components/ui/PButton.vue'
import PBadge from '@/components/ui/PBadge.vue'
import PEmptyState from '@/components/ui/PEmptyState.vue'
import AppIcon from '@/components/icons/AppIcon.vue'
import UnitFormDrawer from '@/components/organization/UnitFormDrawer.vue'
import LocationFormDrawer from '@/components/organization/LocationFormDrawer.vue'
import CategoryFormDrawer from '@/components/organization/CategoryFormDrawer.vue'
import ToggleActiveModal from '@/components/organization/ToggleActiveModal.vue'

onMounted(async () => {
  setBreadcrumb([{ label: 'Organização' }])
  await Promise.all([loadUnits(), loadLocations(), loadCategories(), loadOrgCounts()])
  if (!selectedUnitId.value && units.length) selectedUnitId.value = units[0].id
  if (!selectedCategoryId.value && categories.length) selectedCategoryId.value = categories[0].id
})

const route = useRoute()
const router = useRouter()

const section = ref((route.query.secao as string) || 'unidades')
const sectionTabs = [
  { label: 'Unidades', value: 'unidades' },
  { label: 'Localizações', value: 'localizacoes' },
  { label: 'Categorias', value: 'categorias' },
]

// ---------- Unidades ----------
function buildUnitTree(parentId?: string): PTreeNode[] {
  return units
    .filter((u) => u.parent === parentId)
    .map((u) => ({ label: u.name, value: u.id, inactive: !u.active, meta: unitItemCount(u.id) || undefined, children: buildUnitTree(u.id) }))
}
const unitTree = computed(() => buildUnitTree(undefined))
const selectedUnitId = ref((route.query.unidade as string) || '')
const selectedUnit = computed<OrgUnit | undefined>(() => units.find((u) => u.id === selectedUnitId.value) ?? units[0])

function selectUnit(value: string) {
  selectedUnitId.value = value
  router.replace({ query: { ...route.query, secao: 'unidades', unidade: value } })
}

const unitFormOpen = ref(false)
const unitFormTarget = ref<OrgUnit | null>(null)
const unitFormParent = ref<string | undefined>(undefined)
function openNewUnit(parent?: string) {
  unitFormTarget.value = null
  unitFormParent.value = parent
  unitFormOpen.value = true
}
function openEditUnit(u: OrgUnit) {
  unitFormTarget.value = u
  unitFormOpen.value = true
}

const unitToggle = reactive({ open: false })
async function toggleUnit() {
  if (!selectedUnit.value) return
  const willActivate = !selectedUnit.value.active
  await setUnitActive(selectedUnit.value, willActivate)
  pushToast(`Unidade "${selectedUnit.value.name}" ${willActivate ? 'reativada' : 'inativada'}.`, { variant: 'success' })
  unitToggle.open = false
}

// ---------- Localizações ----------
const selectedLocationId = ref(locations[0]?.id)
const selectedLocation = computed<OrgLocation | undefined>(() => locations.find((l) => l.id === selectedLocationId.value))
const locationFormOpen = ref(false)
const locationFormTarget = ref<OrgLocation | null>(null)
function openNewLocation() {
  locationFormTarget.value = null
  locationFormOpen.value = true
}
function openEditLocation(l: OrgLocation) {
  locationFormTarget.value = l
  locationFormOpen.value = true
}
const locationToggle = reactive({ open: false })
async function toggleLocation() {
  if (!selectedLocation.value) return
  const willActivate = !selectedLocation.value.active
  await setLocationActive(selectedLocation.value, willActivate)
  pushToast(`Localização "${selectedLocation.value.name}" ${willActivate ? 'reativada' : 'inativada'}.`, { variant: 'success' })
  locationToggle.open = false
}

// ---------- Categorias ----------
function buildCategoryTree(parentId?: string): PTreeNode[] {
  return categories
    .filter((c) => c.parent === parentId)
    .map((c) => ({ label: c.name, value: c.id, inactive: !c.active, meta: categoryItemCount(c.id) || undefined, children: buildCategoryTree(c.id) }))
}
const categoryTree = computed(() => buildCategoryTree(undefined))
const selectedCategoryId = ref('')
const selectedCategory = computed<ItemCategory | undefined>(() => categories.find((c) => c.id === selectedCategoryId.value) ?? categories[0])
function selectCategory(value: string) {
  selectedCategoryId.value = value
}
const categoryFormOpen = ref(false)
const categoryFormTarget = ref<ItemCategory | null>(null)
const categoryFormParent = ref<string | undefined>(undefined)
function openNewCategory(parent?: string) {
  categoryFormTarget.value = null
  categoryFormParent.value = parent
  categoryFormOpen.value = true
}
function openEditCategory(c: ItemCategory) {
  categoryFormTarget.value = c
  categoryFormOpen.value = true
}
const categoryToggle = reactive({ open: false })
async function toggleCategory() {
  if (!selectedCategory.value) return
  const willActivate = !selectedCategory.value.active
  await setCategoryActive(selectedCategory.value, willActivate)
  pushToast(`Categoria "${selectedCategory.value.name}" ${willActivate ? 'reativada' : 'inativada'}.`, { variant: 'success' })
  categoryToggle.open = false
}
</script>

<template>
  <div>
    <PPageHeader title="Organização" description="Unidades organizacionais, localizações físicas e categorias de ativos." />

    <PTabs v-model="section" :tabs="sectionTabs" class="org-section-tabs" />

    <!-- UNIDADES -->
    <div v-if="section === 'unidades'" class="org-layout">
      <aside class="org-tree">
        <div class="org-tree__header">
          <h3>Hierarquia</h3>
          <PButton size="sm" variant="secondary" @click="openNewUnit()">Nova unidade</PButton>
        </div>
        <PTree :nodes="unitTree" :selected="selectedUnit?.id" @select="selectUnit" />
      </aside>

      <section v-if="selectedUnit" class="org-detail">
        <header class="org-detail__header">
          <div>
            <div class="org-detail__title-row">
              <h2>{{ selectedUnit.name }}</h2>
              <PBadge variant="neutral">{{ selectedUnit.type }}</PBadge>
              <PBadge :variant="selectedUnit.active ? 'success' : 'neutral'">{{ selectedUnit.active ? 'Ativa' : 'Inativa' }}</PBadge>
            </div>
            <p v-if="selectedUnit.parent">Subordinada a {{ units.find((u) => u.id === selectedUnit?.parent)?.name }}</p>
          </div>
          <div class="org-detail__actions">
            <PButton size="sm" variant="secondary" @click="openEditUnit(selectedUnit)">Editar</PButton>
            <PButton size="sm" :variant="selectedUnit.active ? 'danger' : 'primary'" @click="unitToggle.open = true">{{ selectedUnit.active ? 'Inativar' : 'Reativar' }}</PButton>
          </div>
        </header>

        <div class="org-relations">
          <span class="org-relation">
            <AppIcon name="inventory" :size="16" />
            <div><strong>{{ unitItemCount(selectedUnit.id) }}</strong><span>Itens</span></div>
          </span>
          <span class="org-relation">
            <AppIcon name="transfer" :size="16" />
            <div><strong>{{ unitTransferCount(selectedUnit.id) }}</strong><span>Transferências</span></div>
          </span>
          <span class="org-relation">
            <AppIcon name="ticket" :size="16" />
            <div><strong>{{ unitTicketCount(selectedUnit.id) }}</strong><span>Chamados</span></div>
          </span>
        </div>

        <div class="org-footer-actions">
          <PButton size="sm" variant="secondary" @click="openNewUnit(selectedUnit.id)">Nova subunidade</PButton>
          <PButton size="sm" @click="router.push(`/organizacao/unidades/${selectedUnit.id}`)">Ver detalhes completos →</PButton>
        </div>
      </section>
    </div>

    <!-- LOCALIZAÇÕES -->
    <div v-else-if="section === 'localizacoes'" class="org-layout">
      <aside class="org-tree">
        <div class="org-tree__header">
          <h3>Localizações</h3>
          <PButton size="sm" variant="secondary" @click="openNewLocation()">Nova</PButton>
        </div>
        <ul class="org-location-list">
          <li v-for="l in locations" :key="l.id">
            <button class="org-location-item" :class="{ 'org-location-item--active': l.id === selectedLocationId }" @click="selectedLocationId = l.id">
              <AppIcon name="mapPin" :size="14" />
              <span>{{ l.name }}</span>
              <span v-if="!l.active" class="org-location-item__inactive">inativa</span>
            </button>
          </li>
        </ul>
      </aside>

      <section v-if="selectedLocation" class="org-detail">
        <header class="org-detail__header">
          <div>
            <div class="org-detail__title-row">
              <h2>{{ selectedLocation.name }}</h2>
              <PBadge :variant="selectedLocation.active ? 'success' : 'neutral'">{{ selectedLocation.active ? 'Ativa' : 'Inativa' }}</PBadge>
            </div>
            <p v-if="selectedLocation.description">{{ selectedLocation.description }}</p>
          </div>
          <div class="org-detail__actions">
            <PButton size="sm" variant="secondary" @click="openEditLocation(selectedLocation)">Editar</PButton>
            <PButton size="sm" :variant="selectedLocation.active ? 'danger' : 'primary'" @click="locationToggle.open = true">{{ selectedLocation.active ? 'Inativar' : 'Reativar' }}</PButton>
          </div>
        </header>

        <div class="org-footer-actions">
          <PButton size="sm" @click="router.push(`/organizacao/localizacoes/${selectedLocation.id}`)">Ver detalhes completos →</PButton>
        </div>
      </section>
      <PEmptyState v-else title="Nenhuma localização cadastrada" />
    </div>

    <!-- CATEGORIAS -->
    <div v-else class="org-layout">
      <aside class="org-tree">
        <div class="org-tree__header">
          <h3>Hierarquia</h3>
          <PButton size="sm" variant="secondary" @click="openNewCategory()">Nova categoria</PButton>
        </div>
        <PTree :nodes="categoryTree" :selected="selectedCategory?.id" @select="selectCategory" />
      </aside>

      <section v-if="selectedCategory" class="org-detail">
        <header class="org-detail__header">
          <div>
            <div class="org-detail__title-row">
              <h2>{{ selectedCategory.name }}</h2>
              <PBadge :variant="selectedCategory.active ? 'success' : 'neutral'">{{ selectedCategory.active ? 'Ativa' : 'Inativa' }}</PBadge>
            </div>
            <p v-if="selectedCategory.parent">Subcategoria de {{ categories.find((c) => c.id === selectedCategory?.parent)?.name }}</p>
          </div>
          <div class="org-detail__actions">
            <PButton size="sm" variant="secondary" @click="openEditCategory(selectedCategory)">Editar</PButton>
            <PButton size="sm" :variant="selectedCategory.active ? 'danger' : 'primary'" @click="categoryToggle.open = true">{{ selectedCategory.active ? 'Inativar' : 'Reativar' }}</PButton>
          </div>
        </header>

        <div class="org-relations">
          <span class="org-relation">
            <AppIcon name="inventory" :size="16" />
            <div><strong>{{ categoryItemCount(selectedCategory.id) }}</strong><span>Itens nesta categoria</span></div>
          </span>
        </div>

        <div class="org-footer-actions">
          <PButton size="sm" variant="secondary" @click="openNewCategory(selectedCategory.id)">Nova subcategoria</PButton>
          <PButton size="sm" @click="router.push(`/organizacao/categorias/${selectedCategory.id}`)">Ver detalhes completos →</PButton>
        </div>
      </section>
    </div>

    <UnitFormDrawer :open="unitFormOpen" :unit="unitFormTarget" :default-parent="unitFormParent" @close="unitFormOpen = false" @saved="selectUnit" />
    <LocationFormDrawer :open="locationFormOpen" :location="locationFormTarget" @close="locationFormOpen = false" @saved="(id) => (selectedLocationId = id)" />
    <CategoryFormDrawer :open="categoryFormOpen" :category="categoryFormTarget" :default-parent="categoryFormParent" @close="categoryFormOpen = false" @saved="selectCategory" />

    <ToggleActiveModal :open="unitToggle.open" :active="!!selectedUnit?.active" :name="selectedUnit?.name ?? ''" impact="Itens, transferências e chamados desta unidade continuam visíveis, mas ela deixa de aparecer para novos cadastros e transferências enquanto inativa." @close="unitToggle.open = false" @confirm="toggleUnit" />
    <ToggleActiveModal v-if="selectedLocation" :open="locationToggle.open" :active="selectedLocation.active" :name="selectedLocation.name" impact="Itens já registrados nesta localização continuam visíveis, mas ela deixa de aparecer como opção para novos itens enquanto inativa." @close="locationToggle.open = false" @confirm="toggleLocation" />
    <ToggleActiveModal :open="categoryToggle.open" :active="!!selectedCategory?.active" :name="selectedCategory?.name ?? ''" impact="Itens já classificados nesta categoria continuam visíveis, mas ela deixa de aparecer como opção para novos itens enquanto inativa." @close="categoryToggle.open = false" @confirm="toggleCategory" />
  </div>
</template>

<style scoped>
.org-section-tabs { margin-bottom: 18px; }

.org-layout { display: grid; grid-template-columns: 260px 1fr; gap: 16px; align-items: start; }
.org-tree { background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-md); padding: 12px 10px 10px; }
.org-tree__header { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin: 0 2px 10px 4px; padding-bottom: 10px; border-bottom: 1px solid var(--color-border); }
.org-tree__header h3 { margin: 0; font-size: 12px; text-transform: uppercase; letter-spacing: 0.04em; color: var(--color-text-muted); }

.org-location-list { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 2px; }
.org-location-item {
  display: flex; align-items: center; gap: 8px; width: 100%; text-align: left;
  padding: 7px 8px; border-radius: var(--radius-xs); border: none; background: none;
  font-size: 13px; color: var(--color-text-primary); cursor: pointer;
}
.org-location-item:hover { background: var(--color-background); }
.org-location-item--active { background: var(--color-primary-50); color: var(--color-primary-700); font-weight: 500; }
:global(.dark) .org-location-item--active { background: var(--color-primary-900); color: var(--color-primary-200); }
.org-location-item svg { color: var(--color-text-muted); flex-shrink: 0; }
.org-location-item__inactive { margin-left: auto; font-size: 10.5px; color: var(--color-text-muted); }

.org-detail { background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-md); padding: 20px; display: flex; flex-direction: column; gap: 18px; }
.org-detail__header { display: flex; align-items: flex-start; justify-content: space-between; gap: 12px; flex-wrap: wrap; }
.org-detail__title-row { display: flex; align-items: center; gap: 8px; margin-bottom: 2px; }
.org-detail__header h2 { margin: 0; }
.org-detail__header p { margin: 4px 0 0; font-size: 12.5px; color: var(--color-text-muted); }
.org-detail__actions { display: flex; gap: 8px; flex-shrink: 0; }

.org-relations { display: grid; grid-template-columns: repeat(auto-fit, minmax(140px, 1fr)); gap: 10px; }
.org-relation {
  display: flex; align-items: center; gap: 10px;
  padding: 12px; border: 1px solid var(--color-border); border-radius: var(--radius-sm);
  color: var(--color-text-secondary);
}
.org-relation div { display: flex; flex-direction: column; }
.org-relation strong { font-size: 16px; color: var(--color-text-primary); }
.org-relation span { font-size: 11.5px; color: var(--color-text-muted); }

.org-footer-actions { display: flex; gap: 8px; justify-content: flex-end; border-top: 1px solid var(--color-border); padding-top: 14px; }

@media (max-width: 767px) {
  .org-layout { grid-template-columns: 1fr; }
  .org-detail__header { flex-direction: column; }
  .org-footer-actions { flex-direction: column-reverse; }
  .org-footer-actions .p-btn { width: 100%; }
}
</style>
