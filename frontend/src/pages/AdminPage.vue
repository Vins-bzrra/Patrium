<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { setBreadcrumb } from '@/composables/useBreadcrumb'
import type { UserRole } from '@/data/enums'
import { appUsers, loadUsers, type AppUser } from '@/store/userActions'
import { can } from '@/store/permissions'
import PPageHeader from '@/components/ui/PPageHeader.vue'
import PTabs from '@/components/ui/PTabs.vue'
import PBadge from '@/components/ui/PBadge.vue'
import PButton from '@/components/ui/PButton.vue'
import PSearchFilterBar from '@/components/ui/PSearchFilterBar.vue'
import PDropdown from '@/components/ui/PDropdown.vue'
import UserFormDrawer from '@/components/admin/UserFormDrawer.vue'
import UserToggleActiveDrawer from '@/components/admin/UserToggleActiveDrawer.vue'
import ResetPasswordModal from '@/components/admin/ResetPasswordModal.vue'
import UserHistoryDrawer from '@/components/admin/UserHistoryDrawer.vue'
import PermissionsPanel from '@/components/admin/PermissionsPanel.vue'
import ParametersPanel from '@/components/admin/ParametersPanel.vue'
import UserUnitModal from '@/components/admin/UserUnitModal.vue'
import { USER_ROLE_LABELS } from '@/data/enums'

onMounted(() => {
  setBreadcrumb([{ label: 'Administração' }])
  loadUsers()
})

const tab = ref('usuarios')
const tabs = [
  { label: 'Usuários', value: 'usuarios' },
  { label: 'Permissões', value: 'permissoes' },
  { label: 'Parâmetros', value: 'parametros' },
]

const roleVariant = (role: UserRole) => (role === 'ADMIN' ? 'primary' : role === 'OPERATOR' ? 'info' : 'neutral')

const search = ref('')
const filteredUsers = computed(() =>
  appUsers.filter((u) => `${u.name} ${u.registration}`.toLowerCase().includes(search.value.toLowerCase())),
)

const formOpen = ref(false)
const toggleOpen = ref(false)
const toggleTarget = ref<AppUser | null>(null)
const resetOpen = ref(false)
const resetTarget = ref<AppUser | null>(null)
const historyOpen = ref(false)
const historyTarget = ref<AppUser | null>(null)

function openToggle(u: AppUser) {
  toggleTarget.value = u
  toggleOpen.value = true
}
function openReset(u: AppUser) {
  resetTarget.value = u
  resetOpen.value = true
}
const unitOpen = ref(false)
const unitTarget = ref<AppUser | null>(null)
function openUnit(u: AppUser) {
  unitTarget.value = u
  unitOpen.value = true
}

function onUserAction(value: string, u: AppUser) {
  if (value === 'historico') openHistory(u)
  else if (value === 'reset') openReset(u)
  else if (value === 'unidade') openUnit(u)
  else openToggle(u)
}

function openHistory(u: AppUser) {
  historyTarget.value = u
  historyOpen.value = true
}
</script>

<template>
  <div>
    <PPageHeader title="Administração" description="Usuários, permissões e parâmetros operacionais do sistema." />

    <PTabs v-model="tab" :tabs="tabs" class="admin-tabs" />

    <!-- USUÁRIOS -->
    <section v-if="tab === 'usuarios'" class="admin-panel">
      <header class="admin-panel__header">
        <PSearchFilterBar v-model="search" placeholder="Buscar por nome ou matrícula..." class="admin-search" />
        <PButton v-if="can('users.manage')" size="sm" @click="formOpen = true">Novo usuário</PButton>
      </header>

      <div class="admin-table-wrap">
        <table class="admin-table">
          <thead>
            <tr>
              <th>Nome</th>
              <th>Matrícula</th>
              <th>Papel</th>
              <th>Unidade</th>
              <th>Status</th>
              <th>Criado em</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="u in filteredUsers" :key="u.id">
              <td>
                <div class="admin-table__user">
                  <span class="admin-table__avatar">{{ u.name.split(' ').map((n) => n[0]).slice(0, 2).join('') }}</span>
                  <strong>{{ u.name }}</strong>
                </div>
              </td>
              <td><span class="admin-mono">{{ u.registration }}</span></td>
              <td><PBadge :variant="roleVariant(u.role)">{{ USER_ROLE_LABELS[u.role] }}</PBadge></td>
              <td>
                <span v-if="u.unitName">{{ u.unitName }}</span>
                <PBadge v-else-if="u.role === 'USER'" variant="warning">Sem unidade</PBadge>
                <span v-else class="admin-muted">—</span>
              </td>
              <td><PBadge :variant="u.active ? 'success' : 'neutral'">{{ u.active ? 'Ativo' : 'Inativo' }}</PBadge></td>
              <td class="admin-muted">{{ u.createdAt }}</td>
              <td>
                <PDropdown
                  :items="[
                    { label: 'Ver histórico', value: 'historico' },
                    ...(can('users.manage') ? [{ label: 'Alterar unidade', value: 'unidade' }] : []),
                    ...(can('users.reset-password') ? [{ label: 'Resetar senha', value: 'reset' }] : []),
                    ...(can('users.manage') ? [{ label: u.active ? 'Inativar' : 'Reativar', value: 'toggle', danger: u.active }] : []),
                  ]"
                  @select="(v) => onUserAction(v, u)"
                >
                  <template #trigger>
                    <span class="admin-table__more" aria-label="Ações">⋯</span>
                  </template>
                </PDropdown>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- PERMISSÕES -->
    <section v-else-if="tab === 'permissoes'" class="admin-panel">
      <h3>Permissões por papel</h3>
      <p class="admin-panel__desc">Defina quais módulos cada papel pode usar. O Administrador tem sempre acesso total.</p>
      <PermissionsPanel />
    </section>

    <!-- PARÂMETROS -->
    <section v-else class="admin-panel">
      <h3>Parâmetros operacionais</h3>
      <p class="admin-panel__desc">Configurações usadas pelo termo de transferência, pelos envios de arquivos e pelos empréstimos.</p>
      <ParametersPanel />
    </section>

    <UserFormDrawer :open="formOpen" @close="formOpen = false" @created="loadUsers" />
    <UserToggleActiveDrawer :open="toggleOpen" :user="toggleTarget" @close="toggleOpen = false" />
    <ResetPasswordModal :open="resetOpen" :user="resetTarget" @close="resetOpen = false" />
    <UserUnitModal :open="unitOpen" :user="unitTarget" @close="unitOpen = false" />
    <UserHistoryDrawer :open="historyOpen" :user="historyTarget" @close="historyOpen = false" />
  </div>
</template>

<style scoped>
.admin-tabs { margin-bottom: 16px; }
.admin-panel { background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-md); padding: 18px; }
.admin-panel h3 { margin: 0 0 4px; font-size: 14px; }
.admin-panel__desc { margin: 0 0 14px; font-size: 13px; color: var(--color-text-secondary); }

.admin-role-switch { margin-bottom: 16px; }
.admin-role-switch__row { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.admin-role-switch :deep(.p-select) { width: 140px; }

.admin-panel__header { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 14px; flex-wrap: wrap; }
.admin-search { max-width: 320px; flex: 1; }

.admin-table-wrap { overflow-x: auto; border: 1px solid var(--color-border); border-radius: var(--radius-md); }
.admin-table { width: 100%; border-collapse: collapse; font-size: 13px; white-space: nowrap; }
.admin-table thead th {
  text-align: left; font-size: 11.5px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.04em;
  color: var(--color-text-muted); padding: 9px 12px; background: var(--color-background);
  border-bottom: 1px solid var(--color-border);
}
.admin-table tbody td { padding: 9px 12px; border-bottom: 1px solid var(--color-border); color: var(--color-text-primary); }
.admin-table tbody tr:last-child td { border-bottom: none; }
.admin-mono { font-family: var(--font-mono); font-size: 12.5px; color: var(--color-text-secondary); }
.admin-muted { color: var(--color-text-muted); font-size: 12px; }

.admin-table__user { display: flex; align-items: center; gap: 8px; }
.admin-table__avatar {
  width: 26px; height: 26px; border-radius: 50%;
  background: var(--color-secondary-200); color: var(--color-secondary-800);
  display: flex; align-items: center; justify-content: center; font-size: 10.5px; font-weight: 600; flex-shrink: 0;
}
.admin-table__more {
  display: inline-flex; align-items: center; justify-content: center;
  width: 32px; height: 32px; border-radius: var(--radius-sm); color: var(--color-text-muted); cursor: pointer; font-size: 16px; line-height: 1;
}
.admin-table__more:hover { background: var(--color-surface); color: var(--color-text-primary); }

</style>
