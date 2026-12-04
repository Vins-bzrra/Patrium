import { api } from '@/api/client'
import type { ApiAlteracaoItem, ApiItem, ApiItemDetail, ApiPagina } from '@/api/types'

export interface ItemSearchFilter {
  marca?: string
  modelo?: string
  patrimonio?: string
  numeroSerie?: string
  categoriaId?: number
  unidadeResponsavelId?: number
  localizacaoId?: number
  status?: string
  condicao?: string
}

export function searchItems(filter: ItemSearchFilter = {}): Promise<ApiItem[]> {
  return api.post<ApiItem[]>('/item/search', filter)
}

/** Inventário completo, incluindo itens baixados (o frontend filtra/exibe por status). */
export function listAllItems(): Promise<ApiItem[]> {
  return api.get<ApiItem[]>('/item?incluirBaixados=true')
}

export function getItem(id: number): Promise<ApiItemDetail> {
  return api.get<ApiItemDetail>(`/item/id/${id}`)
}

export function getItemByPatrimonio(patrimonio: string): Promise<ApiItemDetail> {
  return api.get<ApiItemDetail>(`/item/patrimonio/${encodeURIComponent(patrimonio)}`)
}

export function getItemChanges(id: number): Promise<ApiAlteracaoItem[]> {
  return api.get<ApiAlteracaoItem[]>(`/item/${id}/alteracoes`)
}

export interface CreateItemInput {
  marca: string
  modelo: string
  patrimonio: string
  dataAquisicao: string
  fornecedor: string
  valorAquisicao: number
  unidadeResponsavelId: number
  localizacaoId: number | null
  status: string
  condicao: string
  categoriaId: number
  numeroSerie?: string
  descricao?: string
}

export function createItem(data: CreateItemInput): Promise<void> {
  return api.post<void>('/item/register', data)
}

export function updateItem(data: Partial<CreateItemInput> & { id: number }): Promise<void> {
  return api.post<void>('/item/update', data)
}

export interface BaixaItemInput {
  motivo: string
  observacao?: string
}

export function baixarItem(id: number, data: BaixaItemInput): Promise<void> {
  return api.post<void>(`/item/${id}/baixar`, data)
}

export type ItemCustodyOperation = 'ATRIBUICAO' | 'EMPRESTIMO' | 'DEVOLUCAO'

/** Define (ou remove, com null/vazio) quem está com o item — atribuição, empréstimo ou devolução. */
export function setItemResponsible(id: number, responsavel: string | null, tipo: ItemCustodyOperation): Promise<ApiItem> {
  return api.patch<ApiItem>(`/item/${id}/responsavel`, { texto: responsavel ?? '', tipo })
}

/** Inventário paginado e filtrado no backend (filtros com os mesmos nomes da tela). */
export function listItemsPage(filters: Record<string, string>, page: number, size: number): Promise<ApiPagina<ApiItem>> {
  const params = new URLSearchParams({ page: String(page), size: String(size) })
  for (const [k, v] of Object.entries(filters)) if (v) params.set(k, v)
  return api.get<ApiPagina<ApiItem>>(`/item/pagina?${params}`)
}

export interface ApiOpcoesFiltroInventario {
  brand: string[]
  category: string[]
  status: string[]
  unit: string[]
  location: string[]
}

export function getItemFilterOptions(): Promise<ApiOpcoesFiltroInventario> {
  return api.get<ApiOpcoesFiltroInventario>('/item/opcoes-filtro')
}

/** Cadastro em lote numa única transação: se uma linha falhar, nenhuma é gravada. */
export function createItemsBatch(data: CreateItemInput[]): Promise<{ cadastrados: number }> {
  return api.post<{ cadastrados: number }>('/item/register/lote', data)
}
