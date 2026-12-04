import { api } from '@/api/client'

export interface ApiResultadoBusca {
  id: string
  titulo: string
  subtitulo: string
  status: string
  link: string
}

export interface ApiBusca {
  itens: ApiResultadoBusca[]
  transferencias: ApiResultadoBusca[]
  chamados: ApiResultadoBusca[]
}

export function globalSearch(q: string): Promise<ApiBusca> {
  return api.get<ApiBusca>(`/busca?q=${encodeURIComponent(q)}`)
}
