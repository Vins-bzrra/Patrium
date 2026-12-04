import { reactive } from 'vue'
import * as itemsApi from '@/api/items'
import type { ApiItem, ApiAlteracaoItem, ApiMovimentacao } from '@/api/types'
import type { ItemStatus, ItemCondition, MotivoBaixa } from '@/data/enums'
import { units, locations, categories, isCategoryUnder } from '@/store/orgCache'
import { formatCurrency, formatDate, formatDateTime } from '@/utils/format'

export interface InventoryItem {
  id: string // patrimônio (chave de negócio, usada nas rotas)
  apiId: number // id numérico (PK) usado para chamar a API
  description: string
  brand: string
  model: string
  serialNumber: string
  category: string
  unit: string
  location: string
  status: ItemStatus
  condition: ItemCondition
  assignedTo: string | null
  acquisitionDate: string
  supplier: string
  value: string
  writeOffReason: MotivoBaixa | null
  writeOffDate: string | null
  /** Empréstimo em aberto (null quando o item foi atribuído ou está na unidade). */
  loanedAt: string | null
  loanDueDate: string | null
  loanOverdue: boolean
}

export interface ItemChangeEntry {
  field: string
  from: string
  to: string
  actor: string
  timestamp: string
}

export interface ItemMovementEntry {
  type: string
  from: string
  to: string
  actor: string
  timestamp: string
}

export function mapItem(it: ApiItem): InventoryItem {
  return {
    id: it.patrimonio,
    apiId: it.id,
    description: it.descricao || `${it.marca} ${it.modelo}`,
    brand: it.marca,
    model: it.modelo,
    serialNumber: it.numeroSerie ?? '',
    category: it.categoriaNome ?? '—',
    unit: it.unidadeResponsavelNome ?? '—',
    location: it.localizacaoNome ?? 'Não definida',
    status: it.status,
    condition: it.condicao,
    assignedTo: it.responsavelAtual,
    acquisitionDate: formatDate(it.dataAquisicao),
    supplier: it.fornecedor,
    value: formatCurrency(it.valorAquisicao),
    writeOffReason: it.motivoBaixa,
    writeOffDate: it.dataBaixa ? formatDateTime(it.dataBaixa) : null,
    loanedAt: it.emprestadoEm ? formatDateTime(it.emprestadoEm) : null,
    loanDueDate: it.devolucaoPrevista ? formatDate(it.devolucaoPrevista) : null,
    loanOverdue: it.emprestimoVencido,
  }
}

function mapChange(c: ApiAlteracaoItem): ItemChangeEntry {
  return { field: c.atributo, from: c.valorAnterior, to: c.valorNovo, actor: c.usuarioNome, timestamp: formatDateTime(c.dataHora) }
}

function mapMovement(m: ApiMovimentacao): ItemMovementEntry {
  const from = [m.origem, m.localizacaoOrigem].filter(Boolean).join(' · ')
  const to = [m.destino, m.localizacaoDestino].filter(Boolean).join(' · ')
  return { type: m.tipo, from, to, actor: m.usuarioNome, timestamp: formatDateTime(m.dataHora) }
}

export const items: InventoryItem[] = reactive([])
/** Alterações de campo por patrimônio (carregadas sob demanda). */
export const itemChanges: Record<string, ItemChangeEntry[]> = reactive({})
/** Movimentações físicas por patrimônio (carregadas junto com o detalhe do item). */
export const itemMovements: Record<string, ItemMovementEntry[]> = reactive({})

function upsert(mapped: InventoryItem) {
  const idx = items.findIndex((i) => i.apiId === mapped.apiId)
  if (idx === -1) items.push(mapped)
  else items[idx] = mapped
}

export async function loadItems() {
  const data = await itemsApi.listAllItems()
  items.splice(0, items.length, ...data.map(mapItem))
}

export async function loadItemByPatrimonio(patrimonio: string): Promise<InventoryItem | undefined> {
  const detail = await itemsApi.getItemByPatrimonio(patrimonio)
  const mapped = mapItem(detail.item)
  upsert(mapped)
  itemMovements[mapped.id] = detail.history.map(mapMovement)
  return mapped
}

export async function loadItemChanges(item: InventoryItem) {
  const data = await itemsApi.getItemChanges(item.apiId)
  itemChanges[item.id] = data.map(mapChange)
}

/** Carrega o histórico de alterações de todos os itens (usado pelos relatórios). */
async function refresh(item: InventoryItem) {
  const detail = await itemsApi.getItem(item.apiId)
  Object.assign(item, mapItem(detail.item))
  itemMovements[item.id] = detail.history.map(mapMovement)
}

export function isSerialRequired(category: string): boolean {
  return isCategoryUnder(category, 'Informática')
}

export function isDuplicatePatrimonio(id: string, excludeId?: string): boolean {
  return items.some((i) => i.id === id.trim() && i.id !== excludeId)
}

export function isDuplicateSerial(serial: string, excludeId?: string): boolean {
  if (!serial.trim()) return false
  return items.some((i) => i.serialNumber.toLowerCase() === serial.trim().toLowerCase() && i.id !== excludeId)
}

export interface NewItemInput {
  brand: string
  model: string
  id: string
  serialNumber: string
  category: string
  unit: string
  location: string
  status: ItemStatus
  condition: ItemCondition
  acquisitionDate: string
  supplier: string
  value: string
}

function idByName(list: { id: string; name: string }[], name: string): number | null {
  const found = list.find((x) => x.name === name)
  return found ? Number(found.id) : null
}

function parseCurrency(value: string): number {
  const digits = value.replace(/[^\d,.-]/g, '').replace(/\./g, '').replace(',', '.')
  return Number(digits) || 0
}

function parseBRDate(value: string): string {
  const [day, month, year] = value.split('/')
  return `${year}-${month}-${day}`
}

function toCreateInput(data: NewItemInput): itemsApi.CreateItemInput {
  const categoriaId = idByName(categories, data.category)
  const unidadeResponsavelId = idByName(units, data.unit)
  if (categoriaId == null) throw new Error(`Categoria "${data.category}" não encontrada.`)
  if (unidadeResponsavelId == null) throw new Error(`Unidade "${data.unit}" não encontrada.`)
  return {
    marca: data.brand,
    modelo: data.model,
    patrimonio: data.id,
    dataAquisicao: parseBRDate(data.acquisitionDate),
    fornecedor: data.supplier,
    valorAquisicao: parseCurrency(data.value),
    unidadeResponsavelId,
    localizacaoId: idByName(locations, data.location),
    status: data.status,
    condicao: data.condition,
    categoriaId,
    numeroSerie: data.serialNumber || undefined,
    descricao: `${data.brand} ${data.model}`,
  }
}

/** Quem exibe listas (ex.: Inventário paginado) recarrega a própria página depois do cadastro. */
export async function createItem(data: NewItemInput): Promise<void> {
  await itemsApi.createItem(toCreateInput(data))
}

/** Lote numa única requisição/transação: se uma linha falhar, nenhuma é gravada. */
export async function createItems(list: NewItemInput[]): Promise<number> {
  const { cadastrados } = await itemsApi.createItemsBatch(list.map(toCreateInput))
  return cadastrados
}

export async function changeUnit(item: InventoryItem, unit: string) {
  const unidadeResponsavelId = idByName(units, unit)
  if (unidadeResponsavelId == null) throw new Error(`Unidade "${unit}" não encontrada.`)
  await itemsApi.updateItem({ id: item.apiId, unidadeResponsavelId })
  await refresh(item)
}

export async function changeLocation(item: InventoryItem, location: string) {
  const localizacaoId = idByName(locations, location)
  if (localizacaoId == null) throw new Error(`Localização "${location}" não encontrada.`)
  await itemsApi.updateItem({ id: item.apiId, localizacaoId })
  await refresh(item)
}

export async function startMaintenance(item: InventoryItem) {
  await itemsApi.updateItem({ id: item.apiId, status: 'MANUTENCAO' })
  await refresh(item)
}

export async function endMaintenance(item: InventoryItem) {
  await itemsApi.updateItem({ id: item.apiId, status: 'ATIVO' })
  await refresh(item)
}

export async function returnItem(item: InventoryItem) {
  await itemsApi.setItemResponsible(item.apiId, null, 'DEVOLUCAO')
  await refresh(item)
}

export async function registerLoan(item: InventoryItem, assignee: string) {
  await itemsApi.setItemResponsible(item.apiId, assignee, 'EMPRESTIMO')
  await refresh(item)
}

export async function assignResponsible(item: InventoryItem, assignee: string) {
  await itemsApi.setItemResponsible(item.apiId, assignee, 'ATRIBUICAO')
  await refresh(item)
}

export const WRITE_OFF_REASONS = ['DESCARTADO', 'VENDIDO', 'DOADO', 'PERDIDO', 'FURTADO', 'DANIFICADO', 'OBSOLETO', 'DEVOLVIDO', 'OUTRO'] as const

export async function writeOffItem(item: InventoryItem, reason: string, note: string) {
  await itemsApi.baixarItem(item.apiId, { motivo: reason, observacao: note || undefined })
  await refresh(item)
}
