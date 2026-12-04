import { reactive } from 'vue'
import * as ticketsApi from '@/api/tickets'
import type { ApiChamado, ApiComentarioChamado } from '@/api/types'
import type { TicketStatus, TicketPriority, TicketCategory, TransferStatus } from '@/data/enums'
import { formatDateTime } from '@/utils/format'
import { isExternal } from '@/store/permissions'
import { mapDocument, type TransferDocument } from '@/store/transferActions'

export interface TicketRecord {
  id: string
  apiId: number
  title: string
  description: string
  category: TicketCategory
  priority: TicketPriority
  status: TicketStatus
  itemId: string | null // patrimônio
  itemDescription: string | null
  /** Marca + modelo do item, para exibir junto ao patrimônio (a descrição livre não identifica o item). */
  itemLabel: string | null
  unit: string
  requester: string
  responsible: string | null
  responsibleId: number | null
  solution: string | null
  closingReason: string | null
  openedAt: string
  updatedAt: string
  /** Transferências abertas a partir deste chamado (termo presente só após o recebimento). */
  transfers: { apiId: number; status: TransferStatus; document: TransferDocument | null }[]
}

export interface TicketEvent {
  id: string
  type: 'comentario' | 'status'
  text: string
  actor: string
  timestamp: string
}

export function mapTicket(t: ApiChamado): TicketRecord {
  return {
    id: String(t.id),
    apiId: t.id,
    title: t.titulo,
    description: t.descricao,
    category: t.categoria,
    priority: t.prioridade,
    status: t.status,
    itemId: t.itemPatrimonio,
    itemDescription: t.itemDescricao,
    itemLabel: t.itemMarca || t.itemModelo ? [t.itemMarca, t.itemModelo].filter(Boolean).join(' ') : null,
    unit: t.unidadeNome ?? '—',
    requester: t.solicitanteNome ?? '—',
    responsible: t.responsavelNome,
    responsibleId: t.responsavelId,
    solution: t.solucao,
    closingReason: t.motivoEncerramento,
    openedAt: formatDateTime(t.criadoEm),
    updatedAt: formatDateTime(t.atualizadoEm),
    transfers: t.transferencias.map((tr) => ({ apiId: tr.id, status: tr.status, document: mapDocument(tr.documento) })),
  }
}

function mapEvent(c: ApiComentarioChamado): TicketEvent {
  return {
    id: String(c.id),
    type: c.tipo === 'COMENTARIO' ? 'comentario' : 'status',
    text: c.texto,
    actor: c.autorNome ?? '—',
    timestamp: formatDateTime(c.dataHora),
  }
}

export const tickets: TicketRecord[] = reactive([])
/** Linha do tempo (comentários + mudanças de status) por id de chamado. */
export const ticketEvents: Record<string, TicketEvent[]> = reactive({})

export interface TicketPage {
  records: TicketRecord[]
  total: number
  totalGeral: number
  totalPages: number
}

/** Uma página de chamados visíveis ao usuário, filtrada e paginada no backend. */
export async function loadTicketsPage(filters: Record<string, string>, page: number, size: number): Promise<TicketPage> {
  const result = await ticketsApi.listTicketsPage(filters, page, size)
  return { records: result.conteudo.map(mapTicket), total: result.total, totalGeral: result.totalGeral, totalPages: result.totalPaginas }
}

export async function loadTicket(apiId: number): Promise<TicketRecord> {
  const mapped = mapTicket(await ticketsApi.getTicket(apiId))
  const idx = tickets.findIndex((t) => t.apiId === apiId)
  if (idx === -1) tickets.push(mapped)
  else tickets[idx] = mapped
  return mapped
}

export async function loadTicketEvents(t: TicketRecord) {
  const data = await ticketsApi.listTicketComments(t.apiId)
  ticketEvents[t.id] = data.map(mapEvent).reverse()
}

export interface TicketAction {
  label: string
  value: 'atribuir' | 'iniciar' | 'aguardar' | 'resolver' | 'fechar' | 'reabrir' | 'cancelar'
  primary?: boolean
  danger?: boolean
}

const ACTIVE_STATUSES = new Set<TicketStatus>(['ABERTO', 'EM_ANDAMENTO', 'AGUARDANDO', 'REABERTO'])

/** Ações disponíveis, espelhando as transições válidas do backend (ChamadoService.TRANSICOES_VALIDAS). */
export function getAvailableActions(t: TicketRecord): TicketAction[] {
  // O cliente só confirma/reabre o que foi resolvido ou cancela o que ninguém começou a atender.
  if (isExternal.value) {
    if (t.status === 'RESOLVIDO') {
      return [
        { label: 'Confirmar solução', value: 'fechar', primary: true },
        { label: 'Não resolveu, reabrir', value: 'reabrir' },
      ]
    }
    return t.status === 'ABERTO' ? [{ label: 'Cancelar chamado', value: 'cancelar', danger: true }] : []
  }
  const assign: TicketAction = { label: t.responsible ? 'Reatribuir responsável' : 'Atribuir responsável', value: 'atribuir', primary: !t.responsible }
  switch (t.status) {
    case 'ABERTO':
      return [
        assign,
        ...(t.responsible ? [{ label: 'Iniciar atendimento', value: 'iniciar' as const, primary: true }] : []),
        { label: 'Cancelar chamado', value: 'cancelar', danger: true },
      ]
    case 'REABERTO':
      return [assign, { label: 'Retomar atendimento', value: 'iniciar', primary: !!t.responsible }]
    case 'EM_ANDAMENTO':
      return [
        { label: 'Resolver chamado', value: 'resolver', primary: true },
        { label: 'Aguardar', value: 'aguardar' },
        { label: 'Reatribuir responsável', value: 'atribuir' },
        { label: 'Cancelar chamado', value: 'cancelar', danger: true },
      ]
    case 'AGUARDANDO':
      return [
        { label: 'Retomar atendimento', value: 'iniciar', primary: true },
        { label: 'Resolver chamado', value: 'resolver' },
        { label: 'Cancelar chamado', value: 'cancelar', danger: true },
      ]
    case 'RESOLVIDO':
      return [
        { label: 'Fechar chamado', value: 'fechar', primary: true },
        { label: 'Retomar atendimento', value: 'iniciar' },
      ]
    case 'FECHADO':
      return [{ label: 'Reabrir chamado', value: 'reabrir' }]
    case 'CANCELADO':
      return []
  }
}

export function isTicketActive(t: TicketRecord): boolean {
  return ACTIVE_STATUSES.has(t.status)
}

export interface CreateTicketInput {
  title: string
  description: string
  category: TicketCategory
  priority: TicketPriority
  itemApiId?: number | null
  /** Ignorada para o cliente externo: o backend usa a unidade do usuário. */
  unitApiId?: number | null
}

export async function createTicket(data: CreateTicketInput): Promise<string> {
  const created = await ticketsApi.createTicket({
    titulo: data.title,
    descricao: data.description,
    categoria: data.category,
    prioridade: data.priority,
    itemId: data.itemApiId ?? undefined,
    unidadeId: data.unitApiId ?? null,
  })
  tickets.unshift(mapTicket(created))
  return String(created.id)
}

async function apply(t: TicketRecord, call: Promise<ApiChamado>) {
  Object.assign(t, mapTicket(await call))
  await loadTicketEvents(t)
}

export const assignTicket = (t: TicketRecord, responsibleApiId: number) => apply(t, ticketsApi.assignTicket(t.apiId, responsibleApiId))
export const startTicket = (t: TicketRecord) => apply(t, ticketsApi.startTicket(t.apiId))
export const holdTicket = (t: TicketRecord) => apply(t, ticketsApi.holdTicket(t.apiId))
export const resolveTicket = (t: TicketRecord, note: string) => apply(t, ticketsApi.resolveTicket(t.apiId, note))
export const closeTicket = (t: TicketRecord, note = '') => apply(t, ticketsApi.closeTicket(t.apiId, note))
export const reopenTicket = (t: TicketRecord, reason: string) => apply(t, ticketsApi.reopenTicket(t.apiId, reason))
export const cancelTicket = (t: TicketRecord, reason: string) => apply(t, ticketsApi.cancelTicket(t.apiId, reason))
export const addComment = (t: TicketRecord, text: string) => apply(t, ticketsApi.commentTicket(t.apiId, text))
