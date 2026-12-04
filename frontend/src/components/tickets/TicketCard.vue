<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import type { TicketRecord } from '@/store/ticketActions'
import { TICKET_STATUS_LABELS, TICKET_PRIORITY_LABELS, TICKET_CATEGORY_LABELS } from '@/data/enums'
import { ticketStatusVariant, priorityVariant } from '@/utils/status'
import { getAvailableActions } from '@/store/ticketActions'
import PBadge from '@/components/ui/PBadge.vue'
import PButton from '@/components/ui/PButton.vue'
import PDropdown from '@/components/ui/PDropdown.vue'
import AppIcon from '@/components/icons/AppIcon.vue'
import FavoriteToggle from '@/components/tickets/FavoriteToggle.vue'
import { isExternal } from '@/store/permissions'

const props = defineProps<{ ticket: TicketRecord }>()
const emit = defineEmits<{ action: [value: string, ticket: TicketRecord] }>()
const router = useRouter()

const actions = computed(() => getAvailableActions(props.ticket))
const primaryAction = computed(() => actions.value.find((a) => a.primary))
const secondaryActions = computed(() => actions.value.filter((a) => !a.primary))

function open() {
  router.push(`/chamados/${props.ticket.id}`)
}
</script>

<template>
  <div class="tk-card" @click="open">
    <div class="tk-card__header">
      <span class="tk-card__code">#{{ ticket.id }}</span>
      <div class="tk-card__badges">
        <FavoriteToggle v-if="isExternal" :ticket-api-id="ticket.apiId" :size="15" />
        <PBadge :variant="priorityVariant(ticket.priority)">{{ TICKET_PRIORITY_LABELS[ticket.priority] }}</PBadge>
        <PBadge :variant="ticketStatusVariant(ticket.status)">{{ TICKET_STATUS_LABELS[ticket.status] }}</PBadge>
      </div>
    </div>

    <strong class="tk-card__title">{{ ticket.title }}</strong>

    <div class="tk-card__meta">
      <span>{{ TICKET_CATEGORY_LABELS[ticket.category] }}</span>
      <span>·</span>
      <span>{{ ticket.unit }}</span>
      <span v-if="ticket.itemLabel">·</span>
      <span v-if="ticket.itemLabel" class="tk-card__item"><AppIcon name="inventory" :size="12" />{{ ticket.itemLabel }}</span>
    </div>

    <div class="tk-card__footer">
      <span>{{ ticket.responsible ?? 'Sem responsável' }}</span>
      <span>{{ ticket.openedAt.split(' ')[0] }}</span>
    </div>

    <div v-if="actions.length" class="tk-card__actions" @click.stop>
      <PButton v-if="primaryAction" size="sm" @click="emit('action', primaryAction.value, ticket)">{{ primaryAction.label }}</PButton>
      <PDropdown v-if="secondaryActions.length" :items="secondaryActions" @select="(v) => emit('action', v, ticket)">
        <template #trigger>
          <span class="tk-card__more" aria-label="Mais ações"><AppIcon name="menu" :size="15" /></span>
        </template>
      </PDropdown>
    </div>
  </div>
</template>

<style scoped>
.tk-card {
  display: flex; flex-direction: column; gap: 8px;
  padding: 14px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  cursor: pointer;
}
.tk-card:active { background: var(--color-background); }

.tk-card__header { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.tk-card__code { font-family: var(--font-mono); font-size: 12.5px; color: var(--color-text-muted); }
.tk-card__badges { display: flex; align-items: center; gap: 6px; }

.tk-card__title { font-size: 14px; color: var(--color-text-primary); }

.tk-card__meta { display: flex; align-items: center; gap: 6px; font-size: 12px; color: var(--color-text-muted); flex-wrap: wrap; }
.tk-card__item { display: inline-flex; align-items: center; gap: 4px; }
.tk-card__item svg { color: var(--color-text-muted); }

.tk-card__footer { display: flex; align-items: center; justify-content: space-between; font-size: 12px; color: var(--color-text-secondary); }

.tk-card__actions { display: flex; align-items: center; gap: 8px; margin-top: 4px; }
.tk-card__actions .p-btn { flex: 1; }
.tk-card__more {
  width: 36px; height: 36px; flex-shrink: 0;
  display: flex; align-items: center; justify-content: center;
  border-radius: var(--radius-sm);
  border: 1px solid var(--color-border-strong);
  color: var(--color-text-muted);
}
.tk-card__more:hover { background: var(--color-background); color: var(--color-text-primary); }
</style>
