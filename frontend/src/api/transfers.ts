import { api } from '@/api/client'
import type { ApiPagina, ApiParteTermo, ApiTipoTransferencia, ApiTransferencia } from '@/api/types'

/** Um par de substituição: o item que entra no setor e o que sai, com o destino do que sai. */
export interface ParSubstituicaoInput {
  entraItemId: number
  saiItemId: number
  saiUnidadeDestinoId: number | null
  saiLocalizacaoDestinoId: number | null
  saiStatusFinal?: string | null
}

export interface CreateTransferInput {
  tipo?: ApiTipoTransferencia
  itemIds?: number[]
  substituicoes?: ParSubstituicaoInput[]
  unidadeDestinoId: number | null
  localizacaoDestinoId: number | null
  motivo?: string
  observacao?: string
  chamadoId?: number | null
}

export function createTransfer(data: CreateTransferInput): Promise<ApiTransferencia> {
  return api.post<ApiTransferencia>('/transferencia', data)
}

/** Transferências paginadas no backend, mais recentes primeiro (página começa em 1). */
export function listTransfersPage(page: number, size: number, tipo?: ApiTipoTransferencia | ''): Promise<ApiPagina<ApiTransferencia>> {
  const filtro = tipo ? `&tipo=${tipo}` : ''
  return api.get<ApiPagina<ApiTransferencia>>(`/transferencia/pagina?page=${page}&size=${size}${filtro}`)
}

export function getTransfer(id: number): Promise<ApiTransferencia> {
  return api.get<ApiTransferencia>(`/transferencia/${id}`)
}

export function approveTransfer(id: number): Promise<ApiTransferencia> {
  return api.post<ApiTransferencia>(`/transferencia/${id}/aprovar`)
}

export function rejectTransfer(id: number, motivo: string): Promise<ApiTransferencia> {
  return api.post<ApiTransferencia>(`/transferencia/${id}/recusar`, { motivo })
}

export function sendTransfer(id: number): Promise<ApiTransferencia> {
  return api.post<ApiTransferencia>(`/transferencia/${id}/enviar`)
}

export function receiveTransfer(id: number): Promise<ApiTransferencia> {
  return api.post<ApiTransferencia>(`/transferencia/${id}/receber`)
}

export function cancelTransfer(id: number, motivo: string): Promise<ApiTransferencia> {
  return api.post<ApiTransferencia>(`/transferencia/${id}/cancelar`, { motivo })
}

export function generateTransferDocument(id: number): Promise<ApiTransferencia> {
  return api.post<ApiTransferencia>(`/transferencia/${id}/documento/gerar`)
}

/** Um único PDF ou uma ou mais imagens JPG/JPEG do termo já assinado. */
export function uploadTransferDocument(id: number, files: File[], parte: ApiParteTermo = 'RECEBEDOR_ENTREGA'): Promise<ApiTransferencia> {
  const form = new FormData()
  files.forEach((f) => form.append('arquivos', f))
  return api.postForm<ApiTransferencia>(`/transferencia/${id}/documento/upload?parte=${parte}`, form)
}

export interface SignTransferInput {
  /**
   * Matrícula e senha de quem está fisicamente recebendo os itens (reautenticadas no backend).
   * Deixe vazio quando quem está logado é o próprio cliente externo assinando por si mesmo.
   */
  matricula?: string
  senha?: string
}

/** Assina o termo em nome de quem recebeu, não necessariamente de quem está logado operando a tela. */
export function signTransferDocument(id: number, data: SignTransferInput = {}, parte: ApiParteTermo = 'RECEBEDOR_ENTREGA'): Promise<ApiTransferencia> {
  return api.post<ApiTransferencia>(`/transferencia/${id}/documento/assinar?parte=${parte}`, data)
}

export function getTransferDocument(id: number, parte: ApiParteTermo = 'RECEBEDOR_ENTREGA'): Promise<Blob> {
  return api.get<Blob>(`/transferencia/${id}/documento?parte=${parte}`)
}
