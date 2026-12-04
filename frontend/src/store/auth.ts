import { reactive } from 'vue'
import type { UserRole } from '@/data/enums'
import type { ApiModulo, ApiUser } from '@/api/types'

const USER_KEY = 'patrium.user'

export interface AuthUser {
  id: number
  name: string
  registrationNumber: string
  role: UserRole | null
  /** Módulos habilitados (Administração → Permissões). */
  modules?: ApiModulo[]
  /** Unidade do usuário (para o cliente externo, a unidade dos chamados que ele abre). */
  unitId?: number | null
  unitName?: string | null
  firstName?: string
  lastName?: string | null
  email?: string | null
  phone?: string | null
  createdAt?: string | null
}

export function authUserFromApi(me: ApiUser): AuthUser {
  return {
    id: me.id,
    name: me.lastName ? `${me.name} ${me.lastName}` : me.name,
    registrationNumber: me.registrationNumber,
    role: me.userRole,
    modules: me.modulos ?? [],
    unitId: me.unidadeId ?? null,
    unitName: me.unidadeNome ?? null,
    firstName: me.name,
    lastName: me.lastName,
    email: me.email ?? null,
    phone: me.telefone ?? null,
    createdAt: me.createdAt,
  }
}

function readStoredUser(): AuthUser | null {
  try {
    const raw = localStorage.getItem(USER_KEY)
    return raw ? (JSON.parse(raw) as AuthUser) : null
  } catch {
    return null
  }
}

// Não há token aqui: ele vive só no cookie httpOnly "patrium_token" (ver backend
// AuthCookie), nunca acessível a JavaScript — mitiga roubo de sessão via XSS. O que
// fica guardado localmente é só o perfil do usuário (dado de exibição, não segredo),
// para a UI já renderizar algo plausível antes de o backend confirmar a sessão.
export const authState = reactive<{ user: AuthUser | null }>({
  user: readStoredUser(),
})

export function setCurrentUser(user: AuthUser) {
  localStorage.setItem(USER_KEY, JSON.stringify(user))
  authState.user = user
}

/** Limpa a sessão local. O cookie em si só é invalidado pelo backend (ver /users/logout). */
export function clearSession() {
  localStorage.removeItem(USER_KEY)
  authState.user = null
}

export function isAuthenticated(): boolean {
  return !!authState.user
}
