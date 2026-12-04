<script setup lang="ts">
import { computed, ref, useTemplateRef } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '@/components/icons/AppIcon.vue'
import { authState, clearSession } from '@/store/auth'
import { logout as logoutRequest } from '@/api/users'
import { USER_ROLE_LABELS } from '@/data/enums'

const router = useRouter()
const open = ref(false)
const initials = computed(() =>
  (authState.user?.name ?? '?')
    .split(' ')
    .filter(Boolean)
    .map((p) => p[0])
    .slice(0, 2)
    .join('')
    .toUpperCase(),
)
const rootEl = useTemplateRef<HTMLElement>('rootEl')

function onBlur(e: FocusEvent) {
  if (!rootEl.value?.contains(e.relatedTarget as Node)) open.value = false
}

function go(path: string) {
  open.value = false
  router.push(path)
}

async function onLogout() {
  try {
    await logoutRequest()
  } catch {
    // mesmo se a API falhar em invalidar o token, seguimos limpando a sessão local
  }
  clearSession()
  router.push('/login')
}
</script>

<template>
  <div class="user-menu" ref="rootEl" @focusout="onBlur">
    <button class="user-menu__trigger" @click="open = !open">
      <span class="user-menu__avatar">{{ initials }}</span>
      <span class="user-menu__info">
        <strong>{{ authState.user?.name ?? 'Usuário' }}</strong>
        <span>{{ authState.user?.role ? USER_ROLE_LABELS[authState.user.role] : '—' }}</span>
      </span>
      <AppIcon name="chevronDown" :size="12" />
    </button>
    <div v-if="open" class="user-menu__panel">
      <button class="user-menu__item" @click="go('/perfil')"><AppIcon name="user" :size="14" /> Meu perfil</button>
      <div class="user-menu__divider"></div>
      <button class="user-menu__item user-menu__item--danger" @click="onLogout"><AppIcon name="logout" :size="14" /> Sair</button>
    </div>
  </div>
</template>

<style scoped>
.user-menu { position: relative; }
.user-menu__trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 8px 4px 4px;
  border-radius: var(--radius-sm);
  border: none;
  background: transparent;
  cursor: pointer;
  color: var(--color-text-primary);
}
.user-menu__trigger:hover { background: var(--color-background); }
.user-menu__avatar {
  width: 28px; height: 28px;
  border-radius: 50%;
  background: var(--color-primary-600);
  color: var(--color-text-on-primary);
  font-size: 11px;
  font-weight: 600;
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0;
}
.user-menu__info { display: none; flex-direction: column; line-height: 1.2; text-align: left; }
.user-menu__info strong { font-size: 12.5px; }
.user-menu__info span { font-size: 11px; color: var(--color-text-muted); }

.user-menu__panel {
  position: absolute;
  top: calc(100% + 8px);
  right: 0;
  width: 190px;
  background: var(--color-surface-elevated);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-lg);
  z-index: 40;
  padding: 6px;
}
.user-menu__item {
  display: flex; align-items: center; gap: 8px;
  width: 100%;
  padding: 7px 8px;
  border-radius: var(--radius-xs);
  border: none;
  background: none;
  font-size: 13px;
  color: var(--color-text-primary);
  cursor: pointer;
  text-align: left;
}
.user-menu__item:hover { background: var(--color-background); }
.user-menu__item--danger { color: var(--color-error-500); }
.user-menu__divider { height: 1px; background: var(--color-border); margin: 4px 0; }

@media (min-width: 640px) {
  .user-menu__info { display: flex; }
}
</style>
