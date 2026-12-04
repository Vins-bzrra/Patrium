import { api } from '@/api/client'
import type { ApiChamado, ApiComentarioChamado, ApiItem, ApiPagina } from '@/api/types'

export interface CreateTicketInput {
  titulo: string
  descricao: string
  prioridade: string
  categoria: string
  itemId?: number | null
  unidadeId: number | null
}

export function createTicket(data: CreateTicketInput): Promise<ApiChamado> {
  return api.post<ApiChamado>('/chamado', data)
}

/**
 * Itens que podem ser relacionados a um novo chamado (exceto baixados). Para o cliente externo,
 * o backend restringe à unidade dele; para a equipe interna, `unidadeId` é um filtro opcional.
 */
export function listTicketItems(q: string, unidadeId?: number | null): Promise<ApiItem[]> {
  const params = new URLSearchParams()
  if (q.trim()) params.set('q', q.trim())
  if (unidadeId) params.set('unidadeId', String(unidadeId))
  return api.get<ApiItem[]>(`/chamado/itens?${params}`)
}

export function getTicket(id: number): Promise<ApiChamado> {
  return api.get<ApiChamado>(`/chamado/${id}`)
}

/**
 * Chamados visíveis ao usuário, paginados e filtrados no backend (status, priority, category,
 * responsible = id, from/to = yyyy-MM-dd, favoritos = 'true').
 */
export function listTicketsPage(filters: Record<string, string>, page: number, size: number): Promise<ApiPagina<ApiChamado>> {
  const params = new URLSearchParams({ page: String(page), size: String(size) })
  Object.entries(filters).forEach(([k, v]) => v && params.set(k, v))
  return api.get<ApiPagina<ApiChamado>>(`/chamado/pagina?${params}`)
}

export function listTicketComments(id: number): Promise<ApiComentarioChamado[]> {
  return api.get<ApiComentarioChamado[]>(`/chamado/${id}/comentarios`)
}

export function assignTicket(id: number, responsavelId: number): Promise<ApiChamado> {
  return api.patch<ApiChamado>(`/chamado/${id}/atribuir/${responsavelId}`)
}

export function startTicket(id: number): Promise<ApiChamado> {
  return api.post<ApiChamado>(`/chamado/${id}/iniciar`)
}

export function holdTicket(id: number): Promise<ApiChamado> {
  return api.post<ApiChamado>(`/chamado/${id}/aguardar`)
}

export function resolveTicket(id: number, texto: string): Promise<ApiChamado> {
  return api.post<ApiChamado>(`/chamado/${id}/resolver`, { texto })
}

export function closeTicket(id: number, texto: string): Promise<ApiChamado> {
  return api.post<ApiChamado>(`/chamado/${id}/fechar`, { texto })
}

export function reopenTicket(id: number, texto: string): Promise<ApiChamado> {
  return api.post<ApiChamado>(`/chamado/${id}/reabrir`, { texto })
}

export function cancelTicket(id: number, texto: string): Promise<ApiChamado> {
  return api.post<ApiChamado>(`/chamado/${id}/cancelar`, { texto })
}

export function commentTicket(id: number, texto: string): Promise<ApiChamado> {
  return api.post<ApiChamado>(`/chamado/${id}/comentarios`, { texto })
}

/** Ids dos chamados favoritos do usuário logado, mais recentes primeiro. */
export function listFavoriteTickets(): Promise<number[]> {
  return api.get<number[]>('/chamado/favoritos')
}

export function favoriteTicket(id: number): Promise<void> {
  return api.put<void>(`/chamado/${id}/favorito`)
}

export function unfavoriteTicket(id: number): Promise<void> {
  return api.delete<void>(`/chamado/${id}/favorito`)
}
