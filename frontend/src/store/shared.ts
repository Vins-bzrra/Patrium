import { authState } from '@/store/auth'

export function currentUserLabel(): string {
  return authState.user?.registrationNumber ?? 'Usuário'
}

export function nowLabel(): string {
  const d = new Date()
  const date = d.toLocaleDateString('pt-BR')
  const time = d.toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' })
  return `${date} ${time}`
}
