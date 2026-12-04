<script setup lang="ts">
withDefaults(defineProps<{ name: string; size?: number }>(), { size: 16 })

const paths: Record<string, string> = {
  dashboard: 'M2 2h5v7H2V2Zm7 0h5v4H9V2Zm0 7h5v7H9V9ZM2 12h5v4H2v-4Z',
  inventory: 'M2 4.5 8 2l6 2.5v7L8 14 2 11.5v-7Zm0 0L8 7l6-2.5M8 7v7',
  transfer: 'M2 5h9m0 0L8 2m3 3L8 8M14 11H5m0 0 3 3m-3-3 3-3',
  ticket: 'M2 6a1.5 1.5 0 0 0 0 4v2.5a1 1 0 0 0 1 1h10a1 1 0 0 0 1-1V10a1.5 1.5 0 0 1 0-4V4.5a1 1 0 0 0-1-1H3a1 1 0 0 0-1 1V6Z',
  org: 'M3 14V8.5L8 5l5 3.5V14M3 14h10M3 14H1.5M13 14h1.5M6 14v-3h4v3',
  reports: 'M2 14V2h12M5 14V8m3.5 6V5M12 14V9',
  admin: 'M8 2 3 4v4c0 3.2 2.1 5.7 5 6.5 2.9-.8 5-3.3 5-6.5V4L8 2Zm-1.8 5.3 1.3 1.3 2.7-2.9',
  audit: 'M8 14A6 6 0 1 0 8 2a6 6 0 0 0 0 12Zm0-9v3l2 1.5',
  search: 'M7 12a5 5 0 1 0 0-10 5 5 0 0 0 0 10Zm4-1 3 3',
  bell: 'M4 6.5a4 4 0 1 1 8 0c0 3 1 4 1 4H3s1-1 1-4Zm2.5 7a1.5 1.5 0 0 0 3 0',
  user: 'M8 8a2.8 2.8 0 1 0 0-5.6A2.8 2.8 0 0 0 8 8Zm-5 6c0-2.8 2.2-5 5-5s5 2.2 5 5',
  chevronDown: 'M4 6.5 8 10l4-3.5',
  menu: 'M2 4h12M2 8h12M2 12h12',
  close: 'M3 3l10 10M13 3 3 13',
  plus: 'M8 3v10M3 8h10',
  building: 'M3 14V3h7v11M3 14h10M10 14V6h3v8M5.5 5.5h1M5.5 8h1M5.5 10.5h1',
  mapPin: 'M8 14s4.5-4.2 4.5-7.5A4.5 4.5 0 0 0 3.5 6.5C3.5 9.8 8 14 8 14Zm0-6a1.6 1.6 0 1 0 0-3.2A1.6 1.6 0 0 0 8 8Z',
  history: 'M3 8a5 5 0 1 0 1.8-3.8M3 3v3h3M8 5.5V8l2 1.5',
  link: 'M6.5 9.5 9.5 6.5M6.8 10.8 5 12.5a2.1 2.1 0 1 1-3-3l1.8-1.8m5.4-.2L11 5.8a2.1 2.1 0 1 0-3-3L6.2 4.5',
  category: 'M2 3h5v5H2V3Zm7 0h5v5H9V3ZM2 10h5v3H2v-3Zm7 0h5v3H9v-3Z',
  asset: 'M8 2 2.5 4.5v7L8 14l5.5-2.5v-7L8 2Zm0 0v12m-5.5-9.5L8 7l5.5-2.5',
  logout: 'M6 2.5H3.5a1 1 0 0 0-1 1v9a1 1 0 0 0 1 1H6M10.5 11 14 8l-3.5-3M14 8H6',
  settings: 'M8 10.2a2.2 2.2 0 1 0 0-4.4 2.2 2.2 0 0 0 0 4.4Zm5.3-1.3.8-.6-1-1.7-.9.3a4.4 4.4 0 0 0-1-.6l-.2-1H7.9l-.1 1a4.4 4.4 0 0 0-1 .6l-.9-.3-1 1.7.8.6a4.7 4.7 0 0 0 0 1.2l-.8.6 1 1.7.9-.3a4.4 4.4 0 0 0 1 .6l.1 1h2.1l.2-1a4.4 4.4 0 0 0 1-.6l.9.3 1-1.7-.8-.6a4.7 4.7 0 0 0 0-1.2Z',
  comment: 'M2 3.5h12v7H6.5L3 14v-3.5H2v-7Z',
  check: 'M3 8.3 6.2 11.5 13 4',
  flag: 'M3.5 2v12M3.5 2.5h8l-2 3 2 3h-8',
  star: 'M8 2l1.8 3.7 4 .6-2.9 2.8.7 4L8 11.2 4.4 13.1l.7-4L2.2 6.3l4-.6L8 2Z',
}
</script>

<template>
  <svg :width="size" :height="size" viewBox="0 0 16 16" fill="none">
    <path :d="paths[name] ?? ''" stroke="currentColor" stroke-width="1.3" stroke-linecap="round" stroke-linejoin="round" />
  </svg>
</template>
