<script setup lang="ts">
import { breadcrumbTrail } from '@/composables/useBreadcrumb'
import { theme, toggleTheme } from '@/store/theme'
import AppIcon from '@/components/icons/AppIcon.vue'
import PBreadcrumb from '@/components/ui/PBreadcrumb.vue'
import NotificationsMenu from '@/components/shell/NotificationsMenu.vue'
import UserMenu from '@/components/shell/UserMenu.vue'
import GlobalSearch from '@/components/shell/GlobalSearch.vue'
import { isExternal } from '@/store/permissions'
import { onBeforeUnmount, onMounted, ref } from 'vue'

defineEmits<{ 'open-menu': [] }>()

const searchOpen = ref(false)

// Atalho "/" abre a busca, exceto quando o foco já está em um campo de texto.
function onKeydown(e: KeyboardEvent) {
  if (e.key !== '/' || searchOpen.value) return
  const el = e.target as HTMLElement | null
  if (el && (el.isContentEditable || ['INPUT', 'TEXTAREA', 'SELECT'].includes(el.tagName))) return
  e.preventDefault()
  searchOpen.value = true
}
onMounted(() => window.addEventListener('keydown', onKeydown))
onBeforeUnmount(() => window.removeEventListener('keydown', onKeydown))
</script>

<template>
  <header class="shell-header">
    <button class="shell-header__menu-btn" aria-label="Abrir menu" @click="$emit('open-menu')">
      <AppIcon name="menu" :size="18" />
    </button>

    <PBreadcrumb v-if="breadcrumbTrail.length" class="shell-header__breadcrumb" :items="breadcrumbTrail" />

    <button class="shell-header__search" type="button" @click="searchOpen = true">
      <AppIcon name="search" :size="14" />
      <span>{{ isExternal ? 'Buscar nos meus chamados...' : 'Buscar item, transferência, chamado...' }}</span>
      <kbd>/</kbd>
    </button>

    <div class="shell-header__spacer"></div>

    <div class="shell-header__actions">
      <button class="shell-header__icon-btn shell-header__search-btn" aria-label="Buscar" @click="searchOpen = true">
        <AppIcon name="search" :size="16" />
      </button>
      <button class="shell-header__icon-btn shell-header__theme-btn" :aria-label="theme === 'dark' ? 'Ativar modo claro' : 'Ativar modo escuro'" @click="toggleTheme">
        <span v-if="theme === 'dark'">☀</span>
        <span v-else>☾</span>
      </button>
      <NotificationsMenu />
      <UserMenu />
    </div>
    <GlobalSearch :open="searchOpen" @close="searchOpen = false" />
  </header>
</template>

<style scoped>
.shell-header {
  position: sticky;
  top: 0;
  z-index: 30;
  display: flex;
  align-items: center;
  gap: 14px;
  height: 56px;
  padding: 0 16px;
  background: var(--color-surface);
  border-bottom: 1px solid var(--color-border);
}

.shell-header__menu-btn {
  display: none;
  width: 32px; height: 32px;
  align-items: center; justify-content: center;
  border: none; background: none;
  border-radius: var(--radius-sm);
  color: var(--color-text-secondary);
  cursor: pointer;
  flex-shrink: 0;
}
.shell-header__menu-btn:hover { background: var(--color-background); }

.shell-header__breadcrumb { flex-shrink: 1; min-width: 0; }

.shell-header__search {
  display: none;
  align-items: center;
  gap: 8px;
  padding: 6px 10px;
  border-radius: var(--radius-sm);
  border: 1px solid var(--color-border);
  background: var(--color-background);
  color: var(--color-text-muted);
  font-size: 12.5px;
  width: 280px;
  cursor: pointer;
  font-family: var(--font-sans);
  text-align: left;
}
.shell-header__search span { flex: 1; }
.shell-header__search kbd {
  margin-left: auto;
  font-family: var(--font-mono);
  font-size: 10.5px;
  border: 1px solid var(--color-border-strong);
  border-radius: 3px;
  padding: 1px 5px;
  color: var(--color-text-muted);
}

.shell-header__spacer { flex: 1; }

.shell-header__actions { display: flex; align-items: center; gap: 6px; flex-shrink: 0; }
.shell-header__icon-btn {
  width: 32px; height: 32px;
  display: inline-flex; align-items: center; justify-content: center;
  border: none; background: none;
  border-radius: var(--radius-sm);
  color: var(--color-text-secondary);
  font-size: 15px;
  cursor: pointer;
}
.shell-header__icon-btn:hover { background: var(--color-background); color: var(--color-text-primary); }

@media (max-width: 767px) {
  .shell-header__menu-btn { display: inline-flex; }
}
@media (min-width: 900px) {
  .shell-header__search { display: flex; }
  .shell-header__search-btn { display: none; }
}
/* Telas muito estreitas: tema e ações rápidas saem do header (seguem no drawer mobile
   e nos botões de cada página) para dar espaço real ao breadcrumb — "onde estou" importa
   mais que atalhos secundários quando o espaço é escasso. */
@media (max-width: 599px) {
  .shell-header__theme-btn { display: none; }
}
</style>
