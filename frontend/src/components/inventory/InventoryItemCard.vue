<script setup lang="ts">
import { useRouter } from 'vue-router'
import type { InventoryItem } from '@/store/inventoryActions'
import { ITEM_STATUS_LABELS, ITEM_CONDITION_LABELS } from '@/data/enums'
import { itemStatusVariant, conditionVariant } from '@/utils/status'
import PBadge from '@/components/ui/PBadge.vue'
import PDropdown from '@/components/ui/PDropdown.vue'
import AppIcon from '@/components/icons/AppIcon.vue'

const props = defineProps<{ item: InventoryItem }>()
const emit = defineEmits<{ action: [value: string, item: InventoryItem] }>()
const router = useRouter()

function open() {
  router.push(`/inventario/${props.item.id}`)
}

function onAction(value: string) {
  if (value === 'ver') return open()
  emit('action', value, props.item)
}
</script>

<template>
  <div class="inv-card" @click="open">
    <div class="inv-card__main">
      <div class="inv-card__title">
        <strong>{{ item.brand }} {{ item.model }}</strong>
        <span class="inv-card__code">Patrimônio {{ item.id }}</span>
      </div>
      <div class="inv-card__badges">
        <PBadge :variant="itemStatusVariant(item.status)">{{ ITEM_STATUS_LABELS[item.status] }}</PBadge>
        <PBadge :variant="conditionVariant(item.condition)">{{ ITEM_CONDITION_LABELS[item.condition] }}</PBadge>
      </div>
      <div class="inv-card__meta">
        <span><AppIcon name="building" :size="13" />{{ item.unit }}</span>
        <span><AppIcon name="mapPin" :size="13" />{{ item.location }}</span>
      </div>
    </div>

    <div class="inv-card__side" @click.stop>
      <PDropdown
        :items="[
          { label: 'Ver detalhes', value: 'ver' },
          { label: 'Transferir', value: 'transferir' },
          { label: 'Atribuir responsável', value: 'atribuir' },
          { label: 'Colocar em manutenção', value: 'manutencao' },
        ]"
        @select="onAction"
      >
        <template #trigger>
          <span class="inv-card__more" aria-label="Mais ações">
            <AppIcon name="menu" :size="16" />
          </span>
        </template>
      </PDropdown>
    </div>
  </div>
</template>

<style scoped>
.inv-card {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
  padding: 14px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  cursor: pointer;
}
.inv-card:active { background: var(--color-background); }

.inv-card__main { display: flex; flex-direction: column; gap: 8px; min-width: 0; flex: 1; }
.inv-card__title { display: flex; flex-direction: column; }
.inv-card__title strong { font-size: 14px; color: var(--color-text-primary); }
.inv-card__code { font-size: 12px; font-family: var(--font-mono); color: var(--color-text-muted); }

.inv-card__badges { display: flex; gap: 6px; flex-wrap: wrap; }

.inv-card__meta { display: flex; flex-direction: column; gap: 3px; }
.inv-card__meta span { display: flex; align-items: center; gap: 6px; font-size: 12px; color: var(--color-text-secondary); }
.inv-card__meta svg { color: var(--color-text-muted); flex-shrink: 0; }

.inv-card__side { flex-shrink: 0; }
.inv-card__more {
  width: 36px; height: 36px;
  display: flex; align-items: center; justify-content: center;
  border-radius: var(--radius-sm);
  color: var(--color-text-muted);
}
.inv-card__more:hover { background: var(--color-background); color: var(--color-text-primary); }
</style>
