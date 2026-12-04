<script setup lang="ts">
import { ref } from 'vue'
import PSelect from '@/components/ui/PSelect.vue'
import PDatePicker from '@/components/ui/PDatePicker.vue'
import PDrawer from '@/components/ui/PDrawer.vue'
import PButton from '@/components/ui/PButton.vue'
import AppIcon from '@/components/icons/AppIcon.vue'

export interface TicketFilterState {
  status: string
  priority: string
  category: string
  responsible: string
  from: string
  to: string
}

const props = defineProps<{
  modelValue: TicketFilterState
  statusOptions: string[]
  priorityOptions: string[]
  categoryOptions: string[]
  /** value = id do responsável. */
  responsibleOptions: { label: string; value: string }[]
  activeCount: number
}>()
const emit = defineEmits<{ 'update:modelValue': [value: TicketFilterState]; clear: [] }>()

const drawerOpen = ref(false)

function update<K extends keyof TicketFilterState>(key: K, value: string) {
  emit('update:modelValue', { ...props.modelValue, [key]: value })
}

const fieldLabels: Record<keyof TicketFilterState, string> = {
  status: 'Status',
  priority: 'Prioridade',
  category: 'Categoria',
  responsible: 'Responsável',
  from: 'De',
  to: 'Até',
}

const activeEntries = () =>
  (Object.keys(props.modelValue) as (keyof TicketFilterState)[]).filter((k) => props.modelValue[k])

function clearOne(key: keyof TicketFilterState) {
  update(key, '')
}
</script>

<template>
  <div class="t-filters">
    <div class="t-filters__bar">
      <PSelect class="t-filters__quick" placeholder="Status" :model-value="modelValue.status" :options="statusOptions.map((s) => ({ label: s, value: s }))" @update:model-value="(v) => update('status', v)" />
      <PSelect class="t-filters__quick" placeholder="Prioridade" :model-value="modelValue.priority" :options="priorityOptions.map((s) => ({ label: s, value: s }))" @update:model-value="(v) => update('priority', v)" />
      <PSelect class="t-filters__quick" placeholder="Categoria" :model-value="modelValue.category" :options="categoryOptions.map((s) => ({ label: s, value: s }))" @update:model-value="(v) => update('category', v)" />
      <PButton variant="secondary" size="sm" @click="drawerOpen = true">
        <template #icon-left><AppIcon name="menu" :size="14" /></template>
        Filtros{{ activeCount ? ` (${activeCount})` : '' }}
      </PButton>
    </div>

    <div v-if="activeCount" class="t-filters__chips">
      <button v-for="key in activeEntries()" :key="key" class="t-filters__chip" @click="clearOne(key)">
        {{ fieldLabels[key] }}: {{ key === 'responsible' ? (responsibleOptions.find((o) => o.value === modelValue[key])?.label ?? modelValue[key]) : modelValue[key] }}
        <AppIcon name="close" :size="10" />
      </button>
      <button class="t-filters__clear" @click="emit('clear')">Limpar tudo</button>
    </div>

    <PDrawer :open="drawerOpen" title="Filtrar chamados" width="340px" @close="drawerOpen = false">
      <div class="t-filters__form">
        <PSelect label="Status" placeholder="Todos" :options="statusOptions.map((s) => ({ label: s, value: s }))" :model-value="modelValue.status" @update:model-value="(v) => update('status', v)" />
        <PSelect label="Prioridade" placeholder="Todas" :options="priorityOptions.map((s) => ({ label: s, value: s }))" :model-value="modelValue.priority" @update:model-value="(v) => update('priority', v)" />
        <PSelect label="Categoria" placeholder="Todas" :options="categoryOptions.map((s) => ({ label: s, value: s }))" :model-value="modelValue.category" @update:model-value="(v) => update('category', v)" />
        <PSelect label="Responsável" placeholder="Todos" :options="responsibleOptions" :model-value="modelValue.responsible" @update:model-value="(v) => update('responsible', v)" />
        <div class="t-filters__period">
          <PDatePicker label="Aberto de" :model-value="modelValue.from" @update:model-value="(v) => update('from', v)" />
          <PDatePicker label="Até" :model-value="modelValue.to" @update:model-value="(v) => update('to', v)" />
        </div>
      </div>
      <template #footer>
        <PButton variant="secondary" size="sm" @click="emit('clear')">Limpar</PButton>
        <PButton size="sm" @click="drawerOpen = false">Fechar</PButton>
      </template>
    </PDrawer>
  </div>
</template>

<style scoped>
.t-filters__bar { display: flex; align-items: flex-end; gap: 8px; flex-wrap: wrap; margin-bottom: 10px; }
.t-filters__quick { width: 150px; }

.t-filters__chips { display: flex; flex-wrap: wrap; gap: 6px; align-items: center; margin-bottom: 14px; }
.t-filters__chip {
  display: inline-flex; align-items: center; gap: 5px;
  padding: 4px 8px;
  border-radius: var(--radius-sm);
  border: 1px solid var(--color-primary-200);
  background: var(--color-primary-50);
  color: var(--color-primary-700);
  font-size: 12px;
  cursor: pointer;
}
:global(.dark) .t-filters__chip { background: var(--color-primary-900); color: var(--color-primary-200); border-color: var(--color-primary-700); }
.t-filters__clear { background: none; border: none; color: var(--color-text-muted); font-size: 12px; cursor: pointer; text-decoration: underline; }

.t-filters__form { display: flex; flex-direction: column; gap: 14px; }
.t-filters__period { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
/* Itens de grid têm min-width:auto por padrão, então o <input type="date"> nativo
   (que tem uma largura mínima própria) força a coluna a crescer e estourar o drawer
   em telas estreitas. min-width: 0 permite que a coluna encolha de verdade. */
.t-filters__period > * { min-width: 0; }

@media (max-width: 767px) {
  .t-filters__quick { display: none; }
}
</style>
