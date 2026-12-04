<script setup lang="ts">
defineProps<{ items: { label: string; href?: string }[] }>()
</script>

<template>
  <nav class="p-breadcrumb" aria-label="breadcrumb">
    <template v-for="(item, i) in items" :key="i">
      <template v-if="i !== items.length - 1">
        <a v-if="item.href" class="p-breadcrumb__link p-breadcrumb__ancestor" :href="item.href">{{ item.label }}</a>
        <span v-else class="p-breadcrumb__ancestor">{{ item.label }}</span>
        <svg class="p-breadcrumb__sep p-breadcrumb__ancestor" viewBox="0 0 8 8" fill="none">
          <path d="M2.5 1.5 5.5 4 2.5 6.5" stroke="currentColor" stroke-width="1.2" stroke-linecap="round" stroke-linejoin="round" />
        </svg>
      </template>
      <span v-else class="p-breadcrumb__current">{{ item.label }}</span>
    </template>
  </nav>
</template>

<style scoped>
.p-breadcrumb { display: flex; align-items: center; gap: 6px; font-size: 12.5px; min-width: 0; overflow: hidden; }
.p-breadcrumb__link { color: var(--color-text-muted); text-decoration: none; white-space: nowrap; }
.p-breadcrumb__link:hover { color: var(--color-primary-600); text-decoration: underline; }
.p-breadcrumb__current {
  color: var(--color-text-primary);
  font-weight: 500;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.p-breadcrumb__sep { width: 8px; height: 8px; color: var(--color-text-muted); flex-shrink: 0; }

/* Em telas estreitas, os ancestrais cedem lugar ao "onde estou" — a navegação de volta já existe no menu/drawer. */
@media (max-width: 560px) {
  .p-breadcrumb__ancestor { display: none; }
}
</style>
