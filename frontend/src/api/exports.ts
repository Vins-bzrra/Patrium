import { api } from '@/api/client'

export interface ExportTable {
  titulo: string
  subtitulo?: string
  colunas: string[]
  linhas: (string | number)[][]
}

/** Gera no backend o arquivo Excel (.xlsx) ou PDF de uma tabela já calculada no frontend. */
export function exportTable(formato: 'xlsx' | 'pdf', arquivo: string, tabela: ExportTable): Promise<Blob> {
  return api.post<Blob>(`/exportacao/${formato}?arquivo=${encodeURIComponent(arquivo)}`, tabela)
}
