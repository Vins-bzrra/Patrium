<script setup lang="ts">
import { computed } from 'vue'
import { isFavorite, toggleFavorite } from '@/store/favorites'

const props = withDefaults(defineProps<{ ticketApiId: number; size?: number }>(), { size: 16 })
const active = computed(() => isFavorite(props.ticketApiId))
</script>

<template>
  <button
    type="button"
    class="fav-toggle"
    :class="{ 'fav-toggle--active': active }"
    :aria-pressed="active"
    :aria-label="active ? 'Remover dos favoritos' : 'Adicionar aos favoritos'"
    :title="active ? 'Remover dos favoritos' : 'Adicionar aos favoritos'"
    @click.stop="toggleFavorite(ticketApiId)"
  >
    <svg :width="size" :height="size" viewBox="0 0 16 16">
      <path
        d="M8 2l1.8 3.7 4 .6-2.9 2.8.7 4L8 11.2 4.4 13.1l.7-4L2.2 6.3l4-.6L8 2Z"
        :fill="active ? 'currentColor' : 'none'"
        stroke="currentColor"
        stroke-width="1.3"
        stroke-linejoin="round"
      />
    </svg>
  </button>
</template>

<style scoped>
.fav-toggle {
  display: inline-flex; align-items: center; justify-content: center;
  padding: 4px; border: none; background: none; cursor: pointer;
  color: var(--color-text-muted); border-radius: var(--radius-sm);
}
.fav-toggle:hover { color: var(--color-warning-500, #d4a017); background: var(--color-background); }
.fav-toggle--active { color: var(--color-warning-500, #d4a017); }
</style>
