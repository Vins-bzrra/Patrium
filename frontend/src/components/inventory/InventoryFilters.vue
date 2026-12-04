<script setup lang="ts">
import { ref } from 'vue'
import PSelect from '@/components/ui/PSelect.vue'
import PInput from '@/components/ui/PInput.vue'
import PDrawer from '@/components/ui/PDrawer.vue'
import PButton from '@/components/ui/PButton.vue'
import AppIcon from '@/components/icons/AppIcon.vue'

export interface InventoryFilterState {
  brand: string
  model: string
  patrimonio: string
  serialNumber: string
  category: string
  status: string
  unit: string
  location: string
}

const props = defineProps<{
  modelValue: InventoryFilterState
  brandOptions: string[]
  categoryOptions: string[]
  statusOptions: string[]
  unitOptions: string[]
  locationOptions: string[]
  activeCount: number
}>()
const emit = defineEmits<{ 'update:modelValue': [value: InventoryFilterState]; clear: [] }>()

const drawerOpen = ref(false)

function update<K extends keyof InventoryFilterState>(key: K, value: string) {
  emit('update:modelValue', { ...props.modelValue, [key]: value })
}

function clearOne(key: keyof InventoryFilterState) {
  update(key, '')
}

const fieldLabels: Record<keyof InventoryFilterState, string> = {
  brand: 'Marca',
  model: 'Modelo',
  patrimonio: 'Patrimônio',
  serialNumber: 'Nº de série',
  category: 'Categoria',
  status: 'Status',
  unit: 'Unidade',
  location: 'Localização',
}

const activeEntries = () =>
  (Object.keys(props.modelValue) as (keyof InventoryFilterState)[]).filter((k) => props.modelValue[k])
</script>

<template>
  <div class="inv-filters">
    <div class="inv-filters__bar">
      <PSelect
        class="inv-filters__quick"
        placeholder="Status"
        :model-value="modelValue.status"
        :options="statusOptions.map((s) => ({ label: s, value: s }))"
        @update:model-value="(v) => update('status', v)"
      />
      <PSelect
        class="inv-filters__quick"
        placeholder="Categoria"
        :model-value="modelValue.category"
        :options="categoryOptions.map((s) => ({ label: s, value: s }))"
        @update:model-value="(v) => update('category', v)"
      />
      <PSelect
        class="inv-filters__quick"
        placeholder="Unidade"
        :model-value="modelValue.unit"
        :options="unitOptions.map((s) => ({ label: s, value: s }))"
        @update:model-value="(v) => update('unit', v)"
      />
      <PButton variant="secondary" size="sm" @click="drawerOpen = true">
        <template #icon-left><AppIcon name="menu" :size="14" /></template>
        Filtros{{ activeCount ? ` (${activeCount})` : '' }}
      </PButton>
    </div>

    <div v-if="activeCount" class="inv-filters__chips">
      <button v-for="key in activeEntries()" :key="key" class="inv-filters__chip" @click="clearOne(key)">
        {{ fieldLabels[key] }}: {{ modelValue[key] }}
        <AppIcon name="close" :size="10" />
      </button>
      <button class="inv-filters__clear" @click="emit('clear')">Limpar tudo</button>
    </div>

    <PDrawer :open="drawerOpen" title="Filtrar inventário" width="340px" @close="drawerOpen = false">
      <div class="inv-filters__form">
        <PSelect label="Marca" placeholder="Todas" :model-value="modelValue.brand" :options="brandOptions.map((s) => ({ label: s, value: s }))" @update:model-value="(v) => update('brand', v)" />
        <PInput label="Modelo" placeholder="Ex: Latitude 5420" :model-value="modelValue.model" @update:model-value="(v) => update('model', v)" />
        <PInput label="Patrimônio" placeholder="Ex: 102394" :model-value="modelValue.patrimonio" @update:model-value="(v) => update('patrimonio', v)" />
        <PInput label="Número de série" placeholder="Ex: SN-7F2A91" :model-value="modelValue.serialNumber" @update:model-value="(v) => update('serialNumber', v)" />
        <PSelect label="Categoria" placeholder="Todas" :model-value="modelValue.category" :options="categoryOptions.map((s) => ({ label: s, value: s }))" @update:model-value="(v) => update('category', v)" />
        <PSelect label="Status" placeholder="Todos" :model-value="modelValue.status" :options="statusOptions.map((s) => ({ label: s, value: s }))" @update:model-value="(v) => update('status', v)" />
        <PSelect label="Unidade" placeholder="Todas" :model-value="modelValue.unit" :options="unitOptions.map((s) => ({ label: s, value: s }))" @update:model-value="(v) => update('unit', v)" />
        <PSelect label="Localização" placeholder="Todas" :model-value="modelValue.location" :options="locationOptions.map((s) => ({ label: s, value: s }))" @update:model-value="(v) => update('location', v)" />
      </div>
      <template #footer>
        <PButton variant="secondary" size="sm" @click="emit('clear')">Limpar</PButton>
        <PButton size="sm" @click="drawerOpen = false">Aplicar</PButton>
      </template>
    </PDrawer>
  </div>
</template>

<style scoped>
.inv-filters__bar { display: flex; align-items: flex-end; gap: 8px; flex-wrap: wrap; margin-bottom: 10px; }
.inv-filters__quick { width: 160px; }

.inv-filters__chips { display: flex; flex-wrap: wrap; gap: 6px; align-items: center; margin-bottom: 14px; }
.inv-filters__chip {
  display: inline-flex; align-items: center; gap: 5px;
  padding: 4px 8px;
  border-radius: var(--radius-sm);
  border: 1px solid var(--color-primary-200);
  background: var(--color-primary-50);
  color: var(--color-primary-700);
  font-size: 12px;
  cursor: pointer;
}
:global(.dark) .inv-filters__chip { background: var(--color-primary-900); color: var(--color-primary-200); border-color: var(--color-primary-700); }
.inv-filters__clear { background: none; border: none; color: var(--color-text-muted); font-size: 12px; cursor: pointer; text-decoration: underline; }

.inv-filters__form { display: flex; flex-direction: column; gap: 14px; }

@media (max-width: 767px) {
  .inv-filters__quick { display: none; }
}
</style>
