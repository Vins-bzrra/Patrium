import { api } from '@/api/client'
import type { ApiModulo, ApiUserRole } from '@/api/types'

export interface ApiModuloInfo {
  codigo: ApiModulo
  nome: string
  descricao: string
}

export interface ApiPermissaoPapel {
  papel: ApiUserRole
  modulos: Record<ApiModulo, boolean>
  /** Módulos que podem ser alterados para este papel (ADMIN: nenhum; USER: só CHAMADOS). */
  modulosEditaveis: ApiModulo[]
}

export interface ApiMatrizPermissoes {
  modulos: ApiModuloInfo[]
  papeis: ApiPermissaoPapel[]
}

export function getPermissions(): Promise<ApiMatrizPermissoes> {
  return api.get<ApiMatrizPermissoes>('/permissoes')
}

export function updateRolePermissions(papel: ApiUserRole, modulos: Partial<Record<ApiModulo, boolean>>): Promise<ApiMatrizPermissoes> {
  return api.put<ApiMatrizPermissoes>(`/permissoes/${papel}`, modulos)
}

export interface ApiParametros {
  empresaNome: string
  uploadTamanhoMaxMb: number
  uploadMaxImagens: number
  emprestimoPrazoDias: number
}

export function getParameters(): Promise<ApiParametros> {
  return api.get<ApiParametros>('/parametros')
}

export function updateParameters(data: ApiParametros): Promise<ApiParametros> {
  return api.put<ApiParametros>('/parametros', data)
}
