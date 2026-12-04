<script setup lang="ts">
export interface PTimelineItem {
  title: string
  description?: string
  timestamp: string
  variant?: 'neutral' | 'success' | 'warning' | 'error' | 'info'
}
defineProps<{ items: PTimelineItem[] }>()
</script>

<template>
  <ol class="p-timeline">
    <li v-for="(item, i) in items" :key="i" class="p-timeline__item">
      <span class="p-timeline__dot" :class="`p-timeline__dot--${item.variant ?? 'neutral'}`"></span>
      <div class="p-timeline__content">
        <div class="p-timeline__row">
          <strong class="p-timeline__title">{{ item.title }}</strong>
          <time class="p-timeline__time">{{ item.timestamp }}</time>
        </div>
        <p v-if="item.description" class="p-timeline__desc">{{ item.description }}</p>
      </div>
    </li>
  </ol>
</template>

<style scoped>
.p-timeline { list-style: none; margin: 0; padding: 0; }
.p-timeline__item { position: relative; display: flex; gap: 12px; padding-bottom: 18px; }
.p-timeline__item:not(:last-child)::before {
  content: '';
  position: absolute;
  left: 4px;
  top: 14px;
  bottom: 0;
  width: 1px;
  background: var(--color-border);
}
.p-timeline__dot { width: 9px; height: 9px; border-radius: 50%; margin-top: 4px; flex-shrink: 0; }
.p-timeline__dot--neutral { background: var(--color-text-muted); }
.p-timeline__dot--success { background: var(--color-success-500); }
.p-timeline__dot--warning { background: var(--color-warning-500); }
.p-timeline__dot--error { background: var(--color-error-500); }
.p-timeline__dot--info { background: var(--color-info-500); }
.p-timeline__content { flex: 1; }
.p-timeline__row { display: flex; justify-content: space-between; gap: 10px; }
.p-timeline__title { font-size: 13.5px; color: var(--color-text-primary); }
.p-timeline__time { font-size: 12px; color: var(--color-text-muted); white-space: nowrap; font-variant-numeric: tabular-nums; }
.p-timeline__desc { margin: 2px 0 0; font-size: 12.5px; color: var(--color-text-secondary); }
</style>
