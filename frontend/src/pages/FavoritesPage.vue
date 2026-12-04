<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { setBreadcrumb } from '@/composables/useBreadcrumb'
import { loadTicketsPage, type TicketRecord } from '@/store/ticketActions'
import { favoriteTicketIds } from '@/store/favorites'
import PPageHeader from '@/components/ui/PPageHeader.vue'
import PEmptyState from '@/components/ui/PEmptyState.vue'
import PButton from '@/components/ui/PButton.vue'
import TicketCard from '@/components/tickets/TicketCard.vue'

const tickets = ref<TicketRecord[]>([])

onMounted(async () => {
  setBreadcrumb([{ label: 'Favoritos' }])
  tickets.value = (await loadTicketsPage({ favoritos: 'true' }, 1, 200)).records
})

// A API já devolve os favoritos dos mais recentes para os mais antigos.
const favorites = computed(() =>
  favoriteTicketIds.value
    .map((id) => tickets.value.find((t) => t.apiId === id))
    .filter((t): t is NonNullable<typeof t> => !!t),
)
</script>

<template>
  <div class="favs">
    <PPageHeader title="Favoritos" description="Chamados que você marcou com a estrela para acompanhar de perto." />

    <PEmptyState
      v-if="!favorites.length"
      title="Nenhum chamado favoritado"
      description="Use a estrela na lista de chamados ou no detalhe de um chamado para trazê-lo para cá."
    >
      <template #action>
        <RouterLink to="/chamados"><PButton size="sm" variant="secondary">Ver meus chamados</PButton></RouterLink>
      </template>
    </PEmptyState>

    <div v-else class="favs__grid">
      <TicketCard v-for="t in favorites" :key="t.id" :ticket="t" />
    </div>
  </div>
</template>

<style scoped>
.favs { display: flex; flex-direction: column; gap: 16px; }
.favs__grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 12px; }
</style>
