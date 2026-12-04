import { reactive } from 'vue'
import * as transfersApi from '@/api/transfers'
import type {
  ApiDocumentoTransferencia,
  ApiPapelItemTransferencia,
  ApiParteTermo,
  ApiTipoTransferencia,
  ApiTransferencia,
} from '@/api/types'
import type { TransferStatus } from '@/data/enums'
import { units, locations } from '@/store/orgCache'
import { authState } from '@/store/auth'
import { formatDate, formatDateTime } from '@/utils/format'

/** Termos que cada tipo exige antes do recebimento. Transferência interna não exige termo por padrão. */
export function exigidasPorTipo(tipo: ApiTipoTransferencia): ApiParteTermo[] {
  if (tipo === 'INTERNA') return []
  return tipo === 'SUBSTITUICAO' ? ['RECEBEDOR_ENTREGA', 'RECEBEDOR_RECOLHIMENTO'] : ['RECEBEDOR_ENTREGA']
}

export interface TransferItemRef {
  itemId: string // patrimônio
  itemDescription: string
  /** Marca + modelo, usado para identificar o item (a descrição livre não serve para isso). */
  itemLabel: string
  origin: string
  /** Papel do item na transferência. */
  papel?: ApiPapelItemTransferencia
  /** Destino próprio do item, quando diferente do destino geral. */
  destination?: string | null
  /** Em substituição: o item (ENTREGUE) que este item substitui. */
  substitutes?: string | null
  /** Em substituição: o item (ENTREGUE) que substitui este (RECOLHIDO). */
  replacedBy?: string | null
}

export interface TransferDocument {
  /** Parte que recebe e assina este termo. */
  part: ApiParteTermo
  origin: 'GERADO' | 'UPLOAD'
  fileName: string
  createdAt: string
  createdBy: string
  signed: boolean
  signedBy: string | null
  signedAt: string | null
  /** Upload (termo físico já assinado) ou gerado e assinado por quem recebe. */
  ready: boolean
  /** Hash SHA-256 (hex) do PDF no momento da assinatura — selo de integridade, não um certificado. */
  hashSha256: string | null
  /** true quando quem assinou é da equipe interna (ADMIN/OPERATOR). */
  signedByInternal: boolean
}

export function mapDocument(d: ApiDocumentoTransferencia | null): TransferDocument | null {
  if (!d) return null
  return {
    part: d.parte,
    origin: d.origem,
    fileName: d.nomeArquivo,
    createdAt: formatDateTime(d.criadoEm),
    createdBy: d.enviadoPorNome,
    signed: d.assinado,
    signedBy: d.assinadoPorNome,
    signedAt: d.dataAssinatura ? formatDateTime(d.dataAssinatura) : null,
    ready: d.aptoParaRecebimento,
    hashSha256: d.hashSha256,
    signedByInternal: d.assinadoPorInterno,
  }
}

export interface TransferRecord {
  id: string
  apiId: number
  tipo: ApiTipoTransferencia
  items: TransferItemRef[]
  destination: string
  destinationLocation: string | null
  requester: string
  requesterApiId: number | null
  status: TransferStatus
  responsible: string
  date: string
  updatedAt: string
  reason?: string
  /** Motivo da recusa/cancelamento. */
  haltReason?: string
  /** Termo de recebimento (compatibilidade com telas de um termo só). */
  document: TransferDocument | null
  /** Todos os termos, um por parte exigida pelo tipo. */
  documents: TransferDocument[]
  ticketApiId: number | null
}

export function mapTransfer(t: ApiTransferencia): TransferRecord {
  const entregues = t.itens.filter((i) => i.papel === 'ENTREGUE')
  return {
    id: String(t.id),
    apiId: t.id,
    tipo: t.tipo,
    items: t.itens.map((i) => ({
      itemId: i.patrimonio,
      itemDescription: i.descricao,
      itemLabel: [i.marca, i.modelo].filter(Boolean).join(' ') || i.descricao,
      origin: i.unidadeOrigemNome ?? '—',
      papel: i.papel,
      destination: i.unidadeDestinoNome,
      substitutes: i.papel === 'ENTREGUE' ? i.substituiPatrimonio : null,
      replacedBy: i.papel === 'RECOLHIDO' ? (entregues.find((e) => e.substituiPatrimonio === i.patrimonio)?.patrimonio ?? null) : null,
    })),
    destination: t.unidadeDestinoNome ?? '—',
    destinationLocation: t.localizacaoDestinoNome,
    requester: t.solicitanteNome ?? '—',
    requesterApiId: t.solicitanteId,
    status: t.status,
    responsible: t.responsavelNome ?? '—',
    date: formatDate(t.criadoEm),
    updatedAt: formatDateTime(t.atualizadoEm),
    reason: t.motivo ?? undefined,
    haltReason: t.motivoCancelamento ?? undefined,
    document: mapDocument(t.documento),
    documents: (t.termos ?? []).map((d) => mapDocument(d)).filter((d): d is TransferDocument => d !== null),
    ticketApiId: t.chamadoId,
  }
}

export const transfers: TransferRecord[] = reactive([])

export interface TransferPage {
  records: TransferRecord[]
  total: number
  totalPages: number
}

/** Uma página de transferências, mais recentes primeiro (paginação feita no backend). */
export async function loadTransfersPage(page: number, size: number, tipo?: ApiTipoTransferencia | ''): Promise<TransferPage> {
  const result = await transfersApi.listTransfersPage(page, size, tipo)
  return { records: result.conteudo.map(mapTransfer), total: result.total, totalPages: result.totalPaginas }
}

export async function loadTransfer(apiId: number): Promise<TransferRecord> {
  const mapped = mapTransfer(await transfersApi.getTransfer(apiId))
  const idx = transfers.findIndex((t) => t.apiId === apiId)
  if (idx === -1) transfers.push(mapped)
  else transfers[idx] = mapped
  return mapped
}

export const TRANSFER_STAGES: TransferStatus[] = ['SOLICITADA', 'APROVADA', 'EM_TRANSITO', 'RECEBIDA']

export function stageIndex(status: TransferStatus): number {
  return TRANSFER_STAGES.indexOf(status)
}

export function isHalted(t: TransferRecord): boolean {
  return t.status === 'CANCELADA' || t.status === 'RECUSADA'
}

export interface NextAction {
  label: string
  responsible: string
}

export interface TransferAction {
  label: string
  value: 'aprovar' | 'recusar' | 'enviar' | 'receber' | 'cancelar'
  danger?: boolean
  primary?: boolean
}

/** Recebimento só é confirmado com todos os termos exigidos pelo tipo prontos (assinados ou digitalizados). */
export function todosTermosProntos(t: TransferRecord): boolean {
  return exigidasPorTipo(t.tipo).every((parte) => t.documents.some((d) => d.part === parte && d.ready))
}

export function getAvailableActions(t: TransferRecord): TransferAction[] {
  switch (t.status) {
    case 'SOLICITADA':
      return [
        // Quem solicitou não aprova a própria transferência (o backend também barra).
        ...(t.requesterApiId !== null && t.requesterApiId === authState.user?.id
          ? []
          : [{ label: 'Aprovar transferência', value: 'aprovar' as const, primary: true }]),
        { label: 'Recusar transferência', value: 'recusar', danger: true },
        { label: 'Cancelar transferência', value: 'cancelar', danger: true },
      ]
    case 'APROVADA':
      return [
        { label: 'Enviar itens', value: 'enviar', primary: true },
        { label: 'Cancelar transferência', value: 'cancelar', danger: true },
      ]
    case 'EM_TRANSITO':
      return [
        ...(todosTermosProntos(t) ? [{ label: 'Confirmar recebimento', value: 'receber' as const, primary: true }] : []),
        { label: 'Cancelar transferência', value: 'cancelar', danger: true },
      ]
    default:
      return []
  }
}

export function getNextAction(t: TransferRecord): NextAction | null {
  const origins = [...new Set(t.items.map((i) => i.origin))]
  switch (t.status) {
    case 'SOLICITADA':
      return { label: 'Aprovar ou recusar a transferência', responsible: 'Gestor de patrimônio' }
    case 'APROVADA':
      return { label: 'Enviar os itens', responsible: origins.length === 1 ? origins[0] : 'Unidades de origem' }
    case 'EM_TRANSITO':
      if (!t.documents.length && exigidasPorTipo(t.tipo).length) return { label: 'Gerar ou anexar os termos de transferência', responsible: t.destination }
      if (!todosTermosProntos(t)) return { label: 'Assinar os termos de transferência', responsible: t.destination }
      return { label: 'Confirmar recebimento', responsible: t.destination }
    default:
      return null
  }
}

/** Um par de substituição, com os destinos já escolhidos por nome na tela. */
export interface SubstitutionPairInput {
  entraItemApiId: number
  saiItemApiId: number
  saiUnitName: string
  saiLocationName?: string
}

export interface CreateTransferInput {
  tipo?: ApiTipoTransferencia
  itemApiIds: number[]
  substitutions?: SubstitutionPairInput[]
  destinationUnitName: string
  destinationLocationName?: string
  reason?: string
  ticketApiId?: number | null
}

function unitId(name: string | undefined): number | null {
  return name ? Number(units.find((u) => u.name === name)?.id) || null : null
}

function locationId(name: string | undefined): number | null {
  return name ? Number(locations.find((l) => l.name === name)?.id) || null : null
}

export async function createTransfer(data: CreateTransferInput): Promise<string> {
  const created = await transfersApi.createTransfer({
    tipo: data.tipo,
    itemIds: data.itemApiIds,
    substituicoes: data.substitutions?.map((p) => ({
      entraItemId: p.entraItemApiId,
      saiItemId: p.saiItemApiId,
      saiUnidadeDestinoId: unitId(p.saiUnitName),
      saiLocalizacaoDestinoId: locationId(p.saiLocationName),
    })),
    unidadeDestinoId: unitId(data.destinationUnitName),
    localizacaoDestinoId: locationId(data.destinationLocationName),
    motivo: data.reason,
    chamadoId: data.ticketApiId ?? null,
  })
  transfers.unshift(mapTransfer(created))
  return String(created.id)
}

export async function approveTransfer(t: TransferRecord) {
  Object.assign(t, mapTransfer(await transfersApi.approveTransfer(t.apiId)))
}

export async function rejectTransfer(t: TransferRecord, reason: string) {
  Object.assign(t, mapTransfer(await transfersApi.rejectTransfer(t.apiId, reason)))
}

export async function sendTransfer(t: TransferRecord) {
  Object.assign(t, mapTransfer(await transfersApi.sendTransfer(t.apiId)))
}

export async function receiveTransfer(t: TransferRecord) {
  Object.assign(t, mapTransfer(await transfersApi.receiveTransfer(t.apiId)))
}

export async function cancelTransfer(t: TransferRecord, reason: string) {
  Object.assign(t, mapTransfer(await transfersApi.cancelTransfer(t.apiId, reason)))
}

export async function generateDocument(t: TransferRecord) {
  Object.assign(t, mapTransfer(await transfersApi.generateTransferDocument(t.apiId)))
}

export async function uploadDocument(t: TransferRecord, files: File[], parte: ApiParteTermo = 'RECEBEDOR_ENTREGA') {
  Object.assign(t, mapTransfer(await transfersApi.uploadTransferDocument(t.apiId, files, parte)))
}

export async function signDocument(t: TransferRecord, data: transfersApi.SignTransferInput = {}, parte: ApiParteTermo = 'RECEBEDOR_ENTREGA') {
  Object.assign(t, mapTransfer(await transfersApi.signTransferDocument(t.apiId, data, parte)))
}

/** Abre o PDF do termo em nova aba (o download precisa do token, por isso via blob). */
export async function openTransferDocument(transferApiId: number, parte: ApiParteTermo = 'RECEBEDOR_ENTREGA') {
  const win = window.open('', '_blank')
  const blob = await transfersApi.getTransferDocument(transferApiId, parte)
  const url = URL.createObjectURL(blob)
  if (win) win.location.href = url
  else window.location.href = url
  setTimeout(() => URL.revokeObjectURL(url), 60_000)
}
