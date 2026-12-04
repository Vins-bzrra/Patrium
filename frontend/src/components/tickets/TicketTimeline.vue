<script setup lang="ts">
import { ref } from 'vue'
import type { TicketEvent } from '@/store/ticketActions'
import AppIcon from '@/components/icons/AppIcon.vue'
import PButton from '@/components/ui/PButton.vue'
import PInput from '@/components/ui/PInput.vue'

defineProps<{ events: TicketEvent[]; canComment: boolean }>()
const emit = defineEmits<{ comment: [text: string] }>()

const draft = ref('')

function submitComment() {
  if (!draft.value.trim()) return
  emit('comment', draft.value.trim())
  draft.value = ''
}
</script>

<template>
  <div class="tl">
    <div v-if="canComment" class="tl__composer">
      <PInput placeholder="Adicionar um comentário..." v-model="draft" @keydown.enter="submitComment" />
      <PButton size="sm" :disabled="!draft.trim()" @click="submitComment">Comentar</PButton>
    </div>

    <ol class="tl__list">
      <li v-for="e in events" :key="e.id" class="tl__item">
        <span class="tl__icon" :class="e.type === 'comentario' ? 'tl__icon--neutral' : 'tl__icon--info'">
          <AppIcon :name="e.type === 'comentario' ? 'comment' : 'history'" :size="13" />
        </span>
        <div class="tl__content">
          <div class="tl__row">
            <strong class="tl__label">{{ e.type === 'comentario' ? 'Comentário' : e.text }}</strong>
            <time class="tl__time">{{ e.timestamp }}</time>
          </div>
          <p class="tl__actor">{{ e.actor }}</p>
          <p v-if="e.type === 'comentario'" class="tl__detail">{{ e.text }}</p>
        </div>
      </li>
    </ol>
  </div>
</template>

<style scoped>
.tl { display: flex; flex-direction: column; gap: 18px; }

.tl__composer { display: flex; gap: 8px; align-items: flex-end; }
.tl__composer :deep(.p-field) { flex: 1; }

.tl__list { list-style: none; margin: 0; padding: 0; }
.tl__item { position: relative; display: flex; gap: 12px; padding-bottom: 20px; }
.tl__item:not(:last-child)::before {
  content: '';
  position: absolute;
  left: 11px;
  top: 26px;
  bottom: 0;
  width: 1px;
  background: var(--color-border);
}
.tl__icon {
  width: 24px; height: 24px; border-radius: 50%; flex-shrink: 0;
  display: flex; align-items: center; justify-content: center;
  background: var(--color-background);
  color: var(--color-text-muted);
  border: 1px solid var(--color-border);
}
.tl__icon--neutral { background: var(--color-background); color: var(--color-text-muted); border-color: var(--color-border); }
.tl__icon--info { background: var(--color-info-bg); color: var(--color-info-600); border-color: var(--color-info-border); }

.tl__content { flex: 1; min-width: 0; padding-top: 2px; }
.tl__row { display: flex; justify-content: space-between; gap: 10px; }
.tl__label { font-size: 13.5px; color: var(--color-text-primary); }
.tl__time { font-size: 11.5px; color: var(--color-text-muted); white-space: nowrap; font-variant-numeric: tabular-nums; }
.tl__actor { margin: 1px 0 0; font-size: 12px; color: var(--color-text-muted); }
.tl__detail { margin: 6px 0 0; font-size: 12.5px; color: var(--color-text-secondary); background: var(--color-background); border-radius: var(--radius-sm); padding: 8px 10px; line-height: 1.45; }

@media (max-width: 767px) {
  .tl__composer { flex-direction: column; align-items: stretch; }
}
</style>
