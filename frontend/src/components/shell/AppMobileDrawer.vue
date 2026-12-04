<script setup lang="ts">
import { useRoute } from 'vue-router'
import AppIcon from '@/components/icons/AppIcon.vue'
import PDrawer from '@/components/ui/PDrawer.vue'
import { visibleNavModules } from '@/router'
import { theme, toggleTheme } from '@/store/theme'

defineProps<{ open: boolean }>()
const emit = defineEmits<{ close: [] }>()
const route = useRoute()

function isActive(path: string) {
  if (path === '/') return route.path === '/'
  return route.path.startsWith(path)
}
</script>

<template>
  <PDrawer :open="open" title="Patrium" width="280px" @close="emit('close')">
    <nav class="mobile-nav">
      <RouterLink
        v-for="mod in visibleNavModules"
        :key="mod.path"
        :to="mod.path"
        class="mobile-nav__link"
        :class="{ 'mobile-nav__link--active': isActive(mod.path) }"
        @click="emit('close')"
      >
        <AppIcon :name="mod.icon" :size="17" />
        {{ mod.label }}
      </RouterLink>
      <button class="mobile-nav__link mobile-nav__theme" @click="toggleTheme">
        <span class="mobile-nav__theme-icon">{{ theme === 'dark' ? '☀' : '☾' }}</span>
        {{ theme === 'dark' ? 'Modo claro' : 'Modo escuro' }}
      </button>
    </nav>
  </PDrawer>
</template>

<style scoped>
.mobile-nav { display: flex; flex-direction: column; gap: 2px; margin: -16px; padding: 10px; }
.mobile-nav__link {
  display: flex; align-items: center; gap: 12px;
  padding: 11px 12px;
  border-radius: var(--radius-sm);
  font-size: 14.5px;
  color: var(--color-text-secondary);
  text-decoration: none;
}
.mobile-nav__link:hover { background: var(--color-background); }
.mobile-nav__link--active { background: var(--color-primary-50); color: var(--color-primary-700); font-weight: 500; }
:global(.dark) .mobile-nav__link--active { background: var(--color-primary-900); color: var(--color-primary-200); }
.mobile-nav__theme { width: 100%; border: none; background: none; cursor: pointer; font-family: var(--font-sans); margin-top: 8px; border-top: 1px solid var(--color-border); border-radius: 0; padding-top: 16px; }
.mobile-nav__theme-icon { font-size: 15px; width: 17px; text-align: center; }
</style>
