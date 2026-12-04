<script setup lang="ts">
import { ref, watch } from 'vue'
import type { AppUser } from '@/store/userActions'
import { loadEntityAudit, entityAuditEntries, type AuditEntry } from '@/store/auditActions'
import PDrawer from '@/components/ui/PDrawer.vue'
import PTimeline from '@/components/ui/PTimeline.vue'
import PEmptyState from '@/components/ui/PEmptyState.vue'

const props = defineProps<{ open: boolean; user: AppUser | null }>()
defineEmits<{ close: [] }>()

const loading = ref(false)

watch(
  () => [props.open, props.user] as const,
  async ([isOpen, user]) => {
    if (!isOpen || !user) return
    loading.value = true
    try {
      await loadEntityAudit('Users', user.apiId)
    } finally {
      loading.value = false
    }
  },
)

function toTimeline(entries: AuditEntry[]) {
  return entries.map((e) => ({
    title: `${e.action} por ${e.actor}`,
    description: e.description,
    timestamp: e.timestamp,
    variant: 'neutral' as const,
  }))
}
</script>

<template>
  <PDrawer :open="open" title="Histórico do usuário" width="380px" @close="$emit('close')">
    <div v-if="user">
      <p class="uh-sub">{{ user.name }} · {{ user.registration }}</p>
      <PTimeline v-if="entityAuditEntries.length" :items="toTimeline(entityAuditEntries)" />
      <PEmptyState v-else title="Nenhum evento registrado" description="Nenhuma alteração de auditoria encontrada para este usuário." />
    </div>
  </PDrawer>
</template>

<style scoped>
.uh-sub { margin: 0 0 16px; font-size: 12.5px; color: var(--color-text-muted); }
</style>
