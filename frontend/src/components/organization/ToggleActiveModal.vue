<script setup lang="ts">
import PModal from '@/components/ui/PModal.vue'
import PButton from '@/components/ui/PButton.vue'
import PAlert from '@/components/ui/PAlert.vue'

const props = defineProps<{ open: boolean; active: boolean; name: string; impact: string }>()
const emit = defineEmits<{ close: []; confirm: [] }>()
</script>

<template>
  <PModal :open="open" :title="props.active ? 'Inativar' : 'Reativar'" size="sm" @close="emit('close')">
    <PAlert :variant="props.active ? 'warning' : 'info'">
      {{ impact }}
    </PAlert>
    <p class="toggle-desc"><strong>{{ name }}</strong> será {{ props.active ? 'inativada' : 'reativada' }}.</p>
    <template #footer>
      <PButton variant="secondary" size="sm" @click="emit('close')">Cancelar</PButton>
      <PButton size="sm" :variant="props.active ? 'danger' : 'primary'" @click="emit('confirm')">
        {{ props.active ? 'Inativar' : 'Reativar' }}
      </PButton>
    </template>
  </PModal>
</template>

<style scoped>
.toggle-desc { margin: 12px 0 0; font-size: 13px; color: var(--color-text-secondary); }
</style>
