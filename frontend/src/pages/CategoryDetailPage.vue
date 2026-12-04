<script setup lang="ts">
import { computed, onMounted, ref, watchEffect } from 'vue'
import { useRoute } from 'vue-router'
import { ITEM_STATUS_LABELS } from '@/data/enums'
import { setBreadcrumb } from '@/composables/useBreadcrumb'
import { itemStatusVariant } from '@/utils/status'
import { categories, loadCategories, loadOrgCounts, categoryChildren, categoryItemCount, setCategoryActive, type ItemCategory } from '@/store/orgActions'
import { useRelated } from '@/composables/useRelated'
import { pushToast } from '@/composables/useToast'
import PBadge from '@/components/ui/PBadge.vue'
import PButton from '@/components/ui/PButton.vue'
import PTabs from '@/components/ui/PTabs.vue'
import PEmptyState from '@/components/ui/PEmptyState.vue'
import AppIcon from '@/components/icons/AppIcon.vue'
import CategoryFormDrawer from '@/components/organization/CategoryFormDrawer.vue'
import ToggleActiveModal from '@/components/organization/ToggleActiveModal.vue'

const route = useRoute()

onMounted(() => Promise.all([loadCategories(), loadOrgCounts()]))

const category = computed<ItemCategory | undefined>(() => categories.find((c) => c.id === route.params.id))
const parentCategory = computed(() => categories.find((c) => c.id === category.value?.parent))
const children = computed(() => (category.value ? categoryChildren(category.value.id) : []))
// Itens da categoria (com subcategorias), filtrados no backend.
const { items } = useRelated('categoriaId', () => category.value?.id)

watchEffect(() => {
  if (!category.value) return
  setBreadcrumb([
    { label: 'Organização', to: '/organizacao' },
    { label: category.value.name },
  ])
})

const tab = ref('subcategorias')
const tabs = computed(() => [
  { label: `Subcategorias (${children.value.length})`, value: 'subcategorias' },
  { label: `Itens (${items.value.length})`, value: 'itens' },
])

const formOpen = ref(false)
const subFormOpen = ref(false)
const toggleOpen = ref(false)

async function toggleActive() {
  if (!category.value) return
  const willActivate = !category.value.active
  await setCategoryActive(category.value, willActivate)
  pushToast(`Categoria "${category.value.name}" ${willActivate ? 'reativada' : 'inativada'}.`, { variant: 'success' })
  toggleOpen.value = false
}
</script>

<template>
  <div v-if="category" class="catd">
    <header class="catd__header">
      <div class="catd__text">
        <div class="catd__title-row">
          <h1>{{ category.name }}</h1>
          <PBadge :variant="category.active ? 'success' : 'neutral'">{{ category.active ? 'Ativa' : 'Inativa' }}</PBadge>
        </div>
        <p v-if="parentCategory" class="catd__sub">Subcategoria de <RouterLink :to="`/organizacao/categorias/${parentCategory.id}`">{{ parentCategory.name }}</RouterLink></p>
      </div>
      <div class="catd__actions">
        <PButton variant="secondary" size="sm" @click="subFormOpen = true">Nova subcategoria</PButton>
        <PButton variant="secondary" size="sm" @click="formOpen = true">Editar</PButton>
        <PButton :variant="category.active ? 'danger' : 'primary'" size="sm" @click="toggleOpen = true">{{ category.active ? 'Inativar' : 'Reativar' }}</PButton>
      </div>
    </header>

    <div class="catd__relations">
      <RouterLink v-if="parentCategory" :to="`/organizacao/categorias/${parentCategory.id}`" class="catd__relation">
        <AppIcon name="category" :size="15" />
        <div><span>Categoria superior</span><strong>{{ parentCategory.name }}</strong></div>
      </RouterLink>
      <button class="catd__relation" @click="tab = 'subcategorias'">
        <AppIcon name="category" :size="15" />
        <div><span>Subcategorias</span><strong>{{ children.length }}</strong></div>
      </button>
      <button class="catd__relation" @click="tab = 'itens'">
        <AppIcon name="inventory" :size="15" />
        <div><span>Itens (com subcategorias)</span><strong>{{ items.length }}</strong></div>
      </button>
    </div>

    <div class="catd__tabs-wrap">
      <PTabs v-model="tab" :tabs="tabs" class="catd__tabs" />
    </div>

    <section v-if="tab === 'subcategorias'" class="catd__panel">
      <ul v-if="children.length" class="catd__list">
        <li v-for="c in children" :key="c.id">
          <RouterLink :to="`/organizacao/categorias/${c.id}`" class="catd__list-row">
            <div><strong>{{ c.name }}</strong><span>{{ categoryItemCount(c.id) }} {{ categoryItemCount(c.id) === 1 ? 'item' : 'itens' }}</span></div>
            <PBadge :variant="c.active ? 'success' : 'neutral'">{{ c.active ? 'Ativa' : 'Inativa' }}</PBadge>
          </RouterLink>
        </li>
      </ul>
      <PEmptyState v-else title="Nenhuma subcategoria" description="Esta categoria ainda não possui subcategorias.">
        <template #action><PButton size="sm" @click="subFormOpen = true">Criar subcategoria</PButton></template>
      </PEmptyState>
    </section>

    <section v-else-if="tab === 'itens'" class="catd__panel">
      <ul v-if="items.length" class="catd__list">
        <li v-for="i in items" :key="i.id">
          <RouterLink :to="`/inventario/${i.id}`" class="catd__list-row">
            <div><strong>{{ i.description }}</strong><span>Patrimônio {{ i.id }} · {{ i.category }}</span></div>
            <PBadge :variant="itemStatusVariant(i.status)">{{ ITEM_STATUS_LABELS[i.status] }}</PBadge>
          </RouterLink>
        </li>
      </ul>
      <PEmptyState v-else title="Nenhum item nesta categoria" />
    </section>

    <CategoryFormDrawer :open="formOpen" :category="category" @close="formOpen = false" />
    <CategoryFormDrawer :open="subFormOpen" :default-parent="category.id" @close="subFormOpen = false" />
    <ToggleActiveModal
      :open="toggleOpen"
      :active="category.active"
      :name="category.name"
      impact="Itens já classificados nesta categoria continuam visíveis, mas ela deixa de aparecer como opção para novos itens enquanto inativa."
      @close="toggleOpen = false"
      @confirm="toggleActive"
    />
  </div>
</template>

<style scoped>
.catd { display: flex; flex-direction: column; gap: 18px; }

.catd__header { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; flex-wrap: wrap; }
.catd__title-row { display: flex; align-items: center; gap: 8px; }
.catd__title-row h1 { margin: 0; }
.catd__sub { margin: 4px 0 0; font-size: 13px; color: var(--color-text-secondary); }
.catd__sub a { color: var(--color-primary-600); text-decoration: none; }
.catd__sub a:hover { text-decoration: underline; }
.catd__actions { display: flex; gap: 8px; flex-shrink: 0; }

.catd__relations { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 10px; }
.catd__relation {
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
.catd__relation:hover { border-color: var(--color-primary-400); }
.catd__relation svg { color: var(--color-text-muted); flex-shrink: 0; }
.catd__relation div { display: flex; flex-direction: column; min-width: 0; }
.catd__relation span { font-size: 11px; color: var(--color-text-muted); }
.catd__relation strong { font-size: 13px; color: var(--color-text-primary); }

.catd__tabs-wrap { overflow-x: auto; }
.catd__tabs { min-width: max-content; }

.catd__panel { background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-md); padding: 18px; }

.catd__list { list-style: none; margin: 0; padding: 0; }
.catd__list-row {
  display: flex; align-items: center; justify-content: space-between; gap: 10px;
  padding: 10px 4px;
  border-bottom: 1px solid var(--color-border);
  text-decoration: none;
}
.catd__list li:last-child .catd__list-row { border-bottom: none; }
.catd__list-row:hover { background: var(--color-background); }
.catd__list-row div { display: flex; flex-direction: column; }
.catd__list-row strong { font-size: 13px; color: var(--color-text-primary); }
.catd__list-row span { font-size: 11.5px; color: var(--color-text-muted); }

@media (max-width: 767px) {
  .catd__header { flex-direction: column; align-items: stretch; }
  .catd__actions { width: 100%; }
  .catd__actions .p-btn { flex: 1; }
}
</style>
