<script setup lang="ts">
export interface PTableColumn {
  key: string
  label: string
  align?: 'left' | 'right' | 'center'
}

defineProps<{ columns: PTableColumn[]; rows: Record<string, any>[]; loading?: boolean }>()
defineEmits<{ 'row-click': [row: Record<string, any>] }>()
</script>

<template>
  <div class="p-table-wrap">
    <table class="p-table">
      <thead>
        <tr>
          <th v-for="col in columns" :key="col.key" :style="{ textAlign: col.align ?? 'left' }">{{ col.label }}</th>
        </tr>
      </thead>
      <tbody v-if="loading">
        <tr v-for="i in 4" :key="i">
          <td v-for="col in columns" :key="col.key"><div class="p-table__skeleton"></div></td>
        </tr>
      </tbody>
      <tbody v-else>
        <tr v-for="(row, i) in rows" :key="i" class="p-table__row" @click="$emit('row-click', row)">
          <td v-for="col in columns" :key="col.key" :style="{ textAlign: col.align ?? 'left' }">
            <slot :name="`cell-${col.key}`" :row="row">{{ row[col.key] }}</slot>
          </td>
        </tr>
        <tr v-if="!rows.length">
          <td :colspan="columns.length" class="p-table__empty">
            <slot name="empty">Nenhum registro encontrado.</slot>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>

<style scoped>
.p-table-wrap { width: 100%; overflow-x: auto; border: 1px solid var(--color-border); border-radius: var(--radius-md); }
.p-table { width: 100%; border-collapse: collapse; font-size: 13px; }
.p-table thead th {
  text-align: left;
  font-size: 11.5px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.04em;
  color: var(--color-text-muted);
  padding: 9px 12px;
  background: var(--color-background);
  border-bottom: 1px solid var(--color-border);
  white-space: nowrap;
}
.p-table tbody td {
  padding: 10px 12px;
  border-bottom: 1px solid var(--color-border);
  color: var(--color-text-primary);
}
.p-table__row { cursor: pointer; transition: background-color 0.1s ease; }
.p-table__row:hover { background: var(--color-background); }
.p-table tbody tr:last-child td { border-bottom: none; }
.p-table__empty { text-align: center; color: var(--color-text-muted); padding: 32px 12px; }
.p-table__skeleton { height: 12px; border-radius: var(--radius-xs); background: var(--color-border); animation: p-pulse 1.4s ease-in-out infinite; }
@keyframes p-pulse { 0%, 100% { opacity: 0.5; } 50% { opacity: 1; } }
</style>
