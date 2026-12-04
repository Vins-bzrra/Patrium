<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import type { AppUser } from '@/store/userActions'
import { setUserUnit } from '@/store/userActions'
import { units, loadUnits } from '@/store/orgCache'
import { pushToast } from '@/composables/useToast'
import PModal from '@/components/ui/PModal.vue'
import PSelect from '@/components/ui/PSelect.vue'
import PButton from '@/components/ui/PButton.vue'

const props = defineProps<{ open: boolean; user: AppUser | null }>()
const emit = defineEmits<{ close: [] }>()

const unitId = ref('')
const saving = ref(false)
const error = ref('')
const required = computed(() => props.user?.role === 'USER')
const unitOptions = computed(() => [
  ...(required.value ? [] : [{ label: 'Sem unidade', value: '' }]),
  ...units.filter((u) => u.active || String(props.user?.unitId) === u.id).map((u) => ({ label: u.name, value: u.id })),
])

watch(
  () => props.open,
  (isOpen) => {
    if (!isOpen) return
    unitId.value = props.user?.unitId ? String(props.user.unitId) : ''
    error.value = ''
    loadUnits().catch(() => {})
  },
)

async function save() {
  if (!props.user) return
  if (required.value && !unitId.value) {
    error.value = 'Usuário externo precisa de uma unidade.'
    return
  }
  saving.value = true
  try {
    await setUserUnit(props.user, unitId.value ? Number(unitId.value) : null)
    pushToast(`Unidade de ${props.user.name} atualizada.`, { variant: 'success' })
    emit('close')
  } catch (e) {
    pushToast(e instanceof Error ? e.message : 'Falha ao salvar.', { variant: 'error' })
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <PModal :open="open" title="Alterar unidade" size="sm" @close="emit('close')">
    <p class="uu__text">
      <template v-if="required">Os chamados abertos por <strong>{{ user?.name }}</strong> passam a ser desta unidade, e ele só poderá relacionar itens dela.</template>
      <template v-else>Unidade de referência de <strong>{{ user?.name }}</strong>.</template>
    </p>
    <PSelect label="Unidade" placeholder="Selecione" :options="unitOptions" v-model="unitId" :error="error" />
    <template #footer>
      <PButton variant="secondary" size="sm" @click="emit('close')">Cancelar</PButton>
      <PButton size="sm" :loading="saving" @click="save">Salvar</PButton>
    </template>
  </PModal>
</template>

<style scoped>
.uu__text { margin: 0 0 14px; font-size: 13px; color: var(--color-text-secondary); line-height: 1.5; }
</style>
