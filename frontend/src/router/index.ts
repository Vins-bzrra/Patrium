import { computed } from 'vue'
import { createRouter, createWebHistory } from 'vue-router'
import AppShell from '@/layouts/AppShell.vue'
import { authState, isAuthenticated, setCurrentUser, authUserFromApi } from '@/store/auth'
import type { ApiModulo } from '@/api/types'
import { getMe } from '@/api/users'

export interface NavModule {
  label: string
  path: string
  icon: string
  adminOnly?: boolean
  /** Visível também para o cliente externo (papel USER). */
  external?: boolean
  /** Visível somente para o cliente externo. */
  externalOnly?: boolean
  /** Exige o módulo habilitado para o papel (Administração → Permissões). */
  module?: ApiModulo
}

export const navModules: NavModule[] = [
  { label: 'Dashboard', path: '/', icon: 'dashboard' },
  { label: 'Inventário', path: '/inventario', icon: 'inventory' },
  { label: 'Transferências', path: '/transferencias', icon: 'transfer' },
  { label: 'Chamados', path: '/chamados', icon: 'ticket', external: true },
  { label: 'Favoritos', path: '/favoritos', icon: 'star', external: true, externalOnly: true },
  { label: 'Organização', path: '/organizacao', icon: 'org' },
  { label: 'Relatórios', path: '/relatorios', icon: 'reports', module: 'RELATORIOS' },
  { label: 'Administração', path: '/administracao', icon: 'admin', adminOnly: true },
  { label: 'Auditoria', path: '/auditoria', icon: 'audit', module: 'AUDITORIA' },
]

export const visibleNavModules = computed(() => {
  const role = authState.user?.role
  if (role === 'USER') return navModules.filter((m) => m.external)
  const modules = authState.user?.modules ?? []
  return navModules.filter((m) => !m.externalOnly && (!m.adminOnly || role === 'ADMIN') && (!m.module || modules.includes(m.module)))
})

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      component: AppShell,
      children: [
        {
          path: '',
          name: 'dashboard',
          component: () => import('@/pages/DashboardPage.vue'),
          meta: { title: 'Dashboard' },
        },
        {
          path: 'inventario',
          name: 'inventory',
          component: () => import('@/pages/InventoryPage.vue'),
          meta: { title: 'Inventário' },
        },
        {
          path: 'inventario/:id',
          name: 'item-detail',
          component: () => import('@/pages/ItemDetailPage.vue'),
          meta: { title: 'Item' },
        },
        {
          path: 'transferencias',
          name: 'transfers',
          component: () => import('@/pages/TransfersPage.vue'),
          meta: { title: 'Transferências' },
        },
        {
          path: 'transferencias/:id',
          name: 'transfer-detail',
          component: () => import('@/pages/TransferDetailPage.vue'),
          meta: { title: 'Transferência' },
        },
        {
          path: 'chamados',
          name: 'tickets',
          component: () => import('@/pages/TicketsPage.vue'),
          meta: { title: 'Chamados', external: true },
        },
        {
          path: 'chamados/:id',
          name: 'ticket-detail',
          component: () => import('@/pages/TicketDetailPage.vue'),
          meta: { title: 'Chamado', external: true },
        },
        {
          path: 'favoritos',
          name: 'favorites',
          component: () => import('@/pages/FavoritesPage.vue'),
          meta: { title: 'Favoritos', external: true, externalOnly: true },
        },
        {
          path: 'organizacao',
          name: 'organization',
          component: () => import('@/pages/OrganizationPage.vue'),
          meta: { title: 'Organização' },
        },
        {
          path: 'organizacao/unidades/:id',
          name: 'unit-detail',
          component: () => import('@/pages/UnitDetailPage.vue'),
          meta: { title: 'Unidade' },
        },
        {
          path: 'organizacao/localizacoes/:id',
          name: 'location-detail',
          component: () => import('@/pages/LocationDetailPage.vue'),
          meta: { title: 'Localização' },
        },
        {
          path: 'organizacao/categorias/:id',
          name: 'category-detail',
          component: () => import('@/pages/CategoryDetailPage.vue'),
          meta: { title: 'Categoria' },
        },
        {
          path: 'relatorios',
          name: 'reports',
          component: () => import('@/pages/ReportsPage.vue'),
          meta: { title: 'Relatórios', module: 'RELATORIOS' },
        },
        {
          path: 'relatorios/:id',
          name: 'report-detail',
          component: () => import('@/pages/ReportDetailPage.vue'),
          meta: { title: 'Relatório', module: 'RELATORIOS' },
        },
        {
          path: 'administracao',
          name: 'admin',
          component: () => import('@/pages/AdminPage.vue'),
          meta: { title: 'Administração', adminOnly: true },
        },
        {
          path: 'perfil',
          name: 'profile',
          component: () => import('@/pages/ProfilePage.vue'),
          meta: { title: 'Meu perfil', external: true },
        },
        {
          path: 'auditoria',
          name: 'audit',
          component: () => import('@/pages/AuditPage.vue'),
          meta: { title: 'Auditoria', module: 'AUDITORIA' },
        },
      ],
    },
    {
      path: '/design-system',
      name: 'design-system',
      component: () => import('@/pages/DesignSystemPage.vue'),
      meta: { title: 'Design System' },
    },
    {
      path: '/login',
      name: 'login',
      component: () => import('@/pages/LoginPage.vue'),
      meta: { title: 'Entrar', public: true },
    },
  ],
  scrollBehavior() {
    return { top: 0 }
  },
})

let sessionChecked = false

router.beforeEach(async (to) => {
  if (to.meta.public) {
    if (to.name === 'login' && isAuthenticated()) return { path: '/' }
    return true
  }
  if (!isAuthenticated()) return { path: '/login', query: { redirect: to.fullPath } }
  // Sessões antigas (só com token) recuperam nome/papel do usuário logado.
  // Uma vez por carregamento da página (e sempre que faltar), revalida o usuário: papel e
  // módulos podem ter mudado em Administração → Permissões.
  if (!authState.user || !sessionChecked) {
    try {
      setCurrentUser(authUserFromApi(await getMe()))
      sessionChecked = true
    } catch {
      return { path: '/login', query: { redirect: to.fullPath } }
    }
  }
  const requiredModule = to.meta.module as ApiModulo | undefined
  if (requiredModule && !(authState.user?.modules ?? []).includes(requiredModule)) return { path: '/' }
  // Cliente externo só navega pelos chamados.
  if (authState.user?.role === 'USER' && !to.meta.external) return { path: '/chamados' }
  if (authState.user?.role !== 'USER' && to.meta.externalOnly) return { path: '/' }
  if (to.meta.adminOnly && authState.user?.role !== 'ADMIN') return { path: '/' }
  return true
})

export default router
