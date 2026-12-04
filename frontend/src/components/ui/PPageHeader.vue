<script setup lang="ts">
defineProps<{ title: string; description?: string }>()
</script>

<template>
  <div class="page-header">
    <div class="page-header__text">
      <h1>{{ title }}</h1>
      <p v-if="description">{{ description }}</p>
    </div>
    <div v-if="$slots.actions" class="page-header__actions"><slot name="actions" /></div>
  </div>
</template>

<style scoped>
.page-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}
.page-header__text h1 { margin: 0 0 4px; }
.page-header__text p { margin: 0; font-size: 13.5px; color: var(--color-text-secondary); max-width: 560px; }
.page-header__actions { display: flex; gap: 8px; flex-shrink: 0; }
</style>
