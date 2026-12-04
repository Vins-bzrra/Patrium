<script setup lang="ts">
import { useRoute } from 'vue-router'
import { computed } from 'vue'
import AppIcon from '@/components/icons/AppIcon.vue'
import { isExternal } from '@/store/permissions'

const emit = defineEmits<{ 'open-more': [] }>()
const route = useRoute()

const allPrimary = [
  { label: 'Início', path: '/', icon: 'dashboard' },
  { label: 'Inventário', path: '/inventario', icon: 'inventory' },
  { label: 'Transfer.', path: '/transferencias', icon: 'transfer' },
  { label: 'Chamados', path: '/chamados', icon: 'ticket' },
]

const externalPrimary = [
  { label: 'Chamados', path: '/chamados', icon: 'ticket' },
  { label: 'Favoritos', path: '/favoritos', icon: 'star' },
]

const primary = computed(() => (isExternal.value ? externalPrimary : allPrimary))

function isActive(path: string) {
  if (path === '/') return route.path === '/'
  return route.path.startsWith(path)
}
</script>

<template>
  <nav class="bottom-nav">
    <RouterLink
      v-for="item in primary"
      :key="item.path"
      :to="item.path"
      class="bottom-nav__item"
      :class="{ 'bottom-nav__item--active': isActive(item.path) }"
    >
      <AppIcon :name="item.icon" :size="19" />
      <span>{{ item.label }}</span>
    </RouterLink>
    <button class="bottom-nav__item" @click="emit('open-more')">
      <AppIcon name="menu" :size="19" />
      <span>Mais</span>
    </button>
  </nav>
</template>

<style scoped>
.bottom-nav {
  display: none;
  position: fixed;
  bottom: 0; left: 0; right: 0;
  z-index: 30;
  background: var(--color-surface);
  border-top: 1px solid var(--color-border);
  padding: 6px 4px calc(6px + env(safe-area-inset-bottom));
}
.bottom-nav__item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 3px;
  padding: 4px 2px;
  border: none;
  background: none;
  color: var(--color-text-muted);
  font-size: 10.5px;
  text-decoration: none;
  cursor: pointer;
}
.bottom-nav__item--active { color: var(--color-primary-600); }

@media (max-width: 767px) {
  .bottom-nav { display: flex; }
}
</style>
