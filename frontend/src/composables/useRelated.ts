import { ref, watch, type Ref } from 'vue'
import { getRelated } from '@/api/related'
import { mapItem, type InventoryItem } from '@/store/inventoryActions'
import { mapTransfer, type TransferRecord } from '@/store/transferActions'
import { mapTicket, type TicketRecord } from '@/store/ticketActions'

type RelatedKey = 'unidadeId' | 'localizacaoId' | 'categoriaId' | 'itemId'

/**
 * Itens, transferências e chamados relacionados a uma entidade, filtrados no backend
 * (GET /relacionados). Recarrega quando o id muda; `reload()` força a atualização.
 */
export function useRelated(key: RelatedKey, id: () => string | number | null | undefined) {
  const items: Ref<InventoryItem[]> = ref([])
  const transfers: Ref<TransferRecord[]> = ref([])
  const tickets: Ref<TicketRecord[]> = ref([])
  const loading = ref(false)
  let seq = 0

  async function reload() {
    const value = id()
    if (value == null || value === '') return
    const mine = ++seq
    loading.value = true
    try {
      const data = await getRelated({ [key]: Number(value) })
      if (mine !== seq) return
      items.value = data.itens.map(mapItem)
      transfers.value = data.transferencias.map(mapTransfer)
      tickets.value = data.chamados.map(mapTicket)
    } finally {
      if (mine === seq) loading.value = false
    }
  }

  watch(id, reload, { immediate: true })
  return { items, transfers, tickets, loading, reload }
}
