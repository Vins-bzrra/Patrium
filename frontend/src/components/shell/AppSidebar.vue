<script setup lang="ts">
import { useRoute } from 'vue-router'
import AppIcon from '@/components/icons/AppIcon.vue'
import { visibleNavModules } from '@/router'

defineProps<{ collapsed?: boolean }>()
defineEmits<{ 'toggle-collapse': [] }>()

const route = useRoute()

function isActive(path: string) {
  if (path === '/') return route.path === '/'
  return route.path.startsWith(path)
}
</script>

<template>
  <aside class="shell-sidebar" :class="{ 'shell-sidebar--collapsed': collapsed }">
    <div class="shell-sidebar__brand">
      <span class="shell-sidebar__mark">P</span>
      <div v-if="!collapsed" class="shell-sidebar__brand-text">
        <strong>Patrium</strong>
        <span>Gestão Patrimonial</span>
      </div>
    </div>

    <nav class="shell-sidebar__nav">
      <RouterLink
        v-for="mod in visibleNavModules"
        :key="mod.path"
        :to="mod.path"
        class="shell-sidebar__link"
        :class="{ 'shell-sidebar__link--active': isActive(mod.path) }"
        :title="collapsed ? mod.label : undefined"
      >
        <AppIcon :name="mod.icon" :size="17" />
        <span v-if="!collapsed">{{ mod.label }}</span>
      </RouterLink>
    </nav>

    <button class="shell-sidebar__collapse" @click="$emit('toggle-collapse')">
      <AppIcon :name="collapsed ? 'menu' : 'chevronDown'" :size="14" />
      <span v-if="!collapsed">Recolher</span>
    </button>
  </aside>
</template>

<style scoped>
.shell-sidebar {
  width: 232px;
  flex-shrink: 0;
  height: 100vh;
  position: sticky;
  top: 0;
  display: flex;
  flex-direction: column;
  background: var(--color-surface);
  border-right: 1px solid var(--color-border);
  transition: width 0.15s ease;
}
.shell-sidebar--collapsed { width: 60px; }

.shell-sidebar__brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 16px;
  border-bottom: 1px solid var(--color-border);
  height: 56px;
  box-sizing: border-box;
}
.shell-sidebar__mark {
  width: 28px;
  height: 28px;
  flex-shrink: 0;
  border-radius: var(--radius-sm);
  background: var(--color-primary-600);
  color: var(--color-text-on-primary);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 13px;
}
.shell-sidebar__brand-text { display: flex; flex-direction: column; line-height: 1.2; overflow: hidden; white-space: nowrap; }
.shell-sidebar__brand-text strong { font-size: 13.5px; color: var(--color-text-primary); }
.shell-sidebar__brand-text span { font-size: 11px; color: var(--color-text-muted); }

.shell-sidebar__nav { flex: 1; overflow-y: auto; padding: 10px 10px; display: flex; flex-direction: column; gap: 2px; }
.shell-sidebar__link {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border-radius: var(--radius-sm);
  font-size: 13.5px;
  color: var(--color-text-secondary);
  text-decoration: none;
  white-space: nowrap;
  overflow: hidden;
}
.shell-sidebar__link:hover { background: var(--color-background); color: var(--color-text-primary); }
.shell-sidebar__link--active {
  background: var(--color-primary-50);
  color: var(--color-primary-700);
  font-weight: 500;
}
:global(.dark) .shell-sidebar__link--active { background: var(--color-primary-900); color: var(--color-primary-200); }

.shell-sidebar__collapse {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 10px;
  padding: 7px 10px;
  border-radius: var(--radius-sm);
  border: 1px solid var(--color-border);
  background: var(--color-surface);
  color: var(--color-text-muted);
  font-size: 12px;
  cursor: pointer;
}
.shell-sidebar__collapse:hover { background: var(--color-background); color: var(--color-text-primary); }

/* Tablet: sidebar vira trilho de ícones, sem esconder navegação */
@media (max-width: 1024px) and (min-width: 768px) {
  .shell-sidebar { width: 60px; }
  .shell-sidebar__brand-text,
  .shell-sidebar__link span,
  .shell-sidebar__collapse span { display: none; }
  .shell-sidebar__collapse { display: none; }
}

/* Mobile: sidebar some, substituída por drawer + bottom nav */
@media (max-width: 767px) {
  .shell-sidebar { display: none; }
}
</style>
