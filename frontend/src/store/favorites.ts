import { computed, reactive, watch } from 'vue'
import { authState } from '@/store/auth'
import * as ticketsApi from '@/api/tickets'
import { pushToast } from '@/composables/useToast'

// Favoritos ficam no servidor (por usuário). Esta é só a cópia em memória da sessão.
const state = reactive<{ ids: number[] }>({ ids: [] })

/** Chave da versão antiga (favoritos só no navegador), migrada para o servidor no primeiro acesso. */
function legacyKey(userId: number) {
  return `patrium.favoritos.${userId}`
}

async function migrateLegacy(userId: number) {
  let legacy: number[] = []
  try {
    const parsed = JSON.parse(localStorage.getItem(legacyKey(userId)) ?? '[]')
    legacy = Array.isArray(parsed) ? parsed.filter((v): v is number => typeof v === 'number') : []
  } catch {
    return
  }
  if (!legacy.length) return
  // Mantém a ordem original: o mais antigo é enviado primeiro.
  for (const id of legacy) {
    await ticketsApi.favoriteTicket(id).catch(() => {})
  }
  try {
    localStorage.removeItem(legacyKey(userId))
  } catch {
    // Armazenamento indisponível: a migração apenas se repetirá, sem efeito colateral.
  }
}

async function load(userId: number | undefined) {
  state.ids = []
  // Só o cliente externo usa favoritos na interface.
  if (!userId || authState.user?.role !== 'USER') return
  try {
    await migrateLegacy(userId)
    state.ids = await ticketsApi.listFavoriteTickets()
  } catch {
    state.ids = []
  }
}

watch(() => authState.user?.id, (id) => load(id), { immediate: true })

/** Ids dos favoritos, mais recentes primeiro. */
export const favoriteTicketIds = computed(() => state.ids)

export function isFavorite(ticketApiId: number): boolean {
  return state.ids.includes(ticketApiId)
}

export async function toggleFavorite(ticketApiId: number) {
  const wasFavorite = isFavorite(ticketApiId)
  const previous = state.ids
  state.ids = wasFavorite ? state.ids.filter((id) => id !== ticketApiId) : [ticketApiId, ...state.ids]
  try {
    if (wasFavorite) await ticketsApi.unfavoriteTicket(ticketApiId)
    else await ticketsApi.favoriteTicket(ticketApiId)
  } catch {
    state.ids = previous
    pushToast('Não foi possível atualizar os favoritos.', { variant: 'error' })
  }
}
