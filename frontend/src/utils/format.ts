/** Converte datas ISO da API ("2026-10-31T14:20:00" ou "2026-10-31") para o formato exibido na interface. */
export function formatDateTime(iso: string | null | undefined): string {
  if (!iso) return '—'
  const [datePart, timePart] = iso.split('T')
  const [y, m, d] = datePart.split('-')
  if (!timePart) return `${d}/${m}/${y}`
  return `${d}/${m}/${y} ${timePart.slice(0, 5)}`
}

export function formatDate(iso: string | null | undefined): string {
  if (!iso) return '—'
  const [y, m, d] = iso.split('T')[0].split('-')
  return `${d}/${m}/${y}`
}

export function formatCurrency(value: number | null | undefined): string {
  if (value == null) return '—'
  return value.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })
}

/** Tempo relativo curto ("há 8 min", "ontem às 17:40") para feeds de atividade. */
export function formatRelative(iso: string): string {
  const date = new Date(iso)
  const diffMin = Math.round((Date.now() - date.getTime()) / 60000)
  if (diffMin < 1) return 'agora'
  if (diffMin < 60) return `há ${diffMin} min`
  const diffH = Math.round(diffMin / 60)
  if (diffH < 24) return `há ${diffH} h`
  const time = date.toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' })
  if (diffH < 48) return `ontem às ${time}`
  return formatDateTime(iso)
}
