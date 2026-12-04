<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import type { TransferRecord } from '@/store/transferActions'
import { TRANSFER_TYPE_LABELS, TRANSFER_STATUS_LABELS } from '@/data/enums'
import { transferStatusVariant } from '@/utils/status'
import { getAvailableActions, getNextAction } from '@/store/transferActions'
import PBadge from '@/components/ui/PBadge.vue'
import PButton from '@/components/ui/PButton.vue'
import PDropdown from '@/components/ui/PDropdown.vue'
import AppIcon from '@/components/icons/AppIcon.vue'

const props = defineProps<{ transfer: TransferRecord }>()
const emit = defineEmits<{ action: [value: string, transfer: TransferRecord] }>()
const router = useRouter()

const origins = computed(() => [...new Set(props.transfer.items.map((i) => i.origin))])
const actions = computed(() => getAvailableActions(props.transfer))
const primaryAction = computed(() => actions.value.find((a) => a.primary))
const secondaryActions = computed(() => actions.value.filter((a) => !a.primary))
const nextAction = computed(() => getNextAction(props.transfer))

function open() {
  router.push(`/transferencias/${props.transfer.id}`)
}
</script>

<template>
  <div class="tr-card" @click="open">
    <div class="tr-card__header">
      <span class="tr-card__code">{{ transfer.id }}</span>
      <PBadge :variant="transferStatusVariant(transfer.status)">{{ TRANSFER_STATUS_LABELS[transfer.status] }}</PBadge>
    </div>

    <div class="tr-card__route">
      <span>{{ origins.length > 1 ? `${origins.length} origens` : origins[0] }}</span>
      <AppIcon name="transfer" :size="13" />
      <span>{{ TRANSFER_TYPE_LABELS[transfer.tipo] }}</span>
      <span>·</span>
      <span>{{ transfer.destination }}</span>
    </div>

    <div class="tr-card__meta">
      <span>{{ transfer.items.length }} {{ transfer.items.length === 1 ? 'item' : 'itens' }}</span>
      <span>·</span>
      <span>{{ transfer.requester }}</span>
      <span>·</span>
      <span>{{ transfer.date }}</span>
    </div>

    <p v-if="nextAction" class="tr-card__next">
      Próxima ação: <strong>{{ nextAction.label }}</strong> — {{ nextAction.responsible }}
    </p>
    <p v-else-if="transfer.haltReason" class="tr-card__next tr-card__next--reason">{{ transfer.haltReason }}</p>

    <div v-if="actions.length" class="tr-card__actions" @click.stop>
      <PButton v-if="primaryAction" size="sm" @click="emit('action', primaryAction.value, transfer)">{{ primaryAction.label }}</PButton>
      <PDropdown v-if="secondaryActions.length" :items="secondaryActions" @select="(v) => emit('action', v, transfer)">
        <template #trigger>
          <span class="tr-card__more" aria-label="Mais ações"><AppIcon name="menu" :size="15" /></span>
        </template>
      </PDropdown>
    </div>
  </div>
</template>

<style scoped>
.tr-card {
  display: flex; flex-direction: column; gap: 8px;
  padding: 14px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  cursor: pointer;
}
.tr-card:active { background: var(--color-background); }

.tr-card__header { display: flex; align-items: center; justify-content: space-between; }
.tr-card__code { font-family: var(--font-mono); font-size: 13px; color: var(--color-text-primary); font-weight: 600; }

.tr-card__route { display: flex; align-items: center; gap: 6px; font-size: 13px; color: var(--color-text-primary); }
.tr-card__route svg { color: var(--color-text-muted); flex-shrink: 0; }

.tr-card__meta { display: flex; align-items: center; gap: 6px; font-size: 12px; color: var(--color-text-muted); flex-wrap: wrap; }

.tr-card__next { margin: 0; font-size: 12.5px; color: var(--color-text-secondary); }
.tr-card__next strong { color: var(--color-text-primary); }
.tr-card__next--reason { color: var(--color-error-600); }

.tr-card__actions { display: flex; align-items: center; gap: 8px; margin-top: 4px; }
.tr-card__actions .p-btn { flex: 1; }
.tr-card__more {
  width: 36px; height: 36px; flex-shrink: 0;
  display: flex; align-items: center; justify-content: center;
  border-radius: var(--radius-sm);
  border: 1px solid var(--color-border-strong);
  color: var(--color-text-muted);
}
.tr-card__more:hover { background: var(--color-background); color: var(--color-text-primary); }
</style>
