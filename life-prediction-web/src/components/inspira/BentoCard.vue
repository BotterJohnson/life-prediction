<script setup lang="ts">
/**
 * Inspira UI 风格 - Bento Card 组件
 * 参考: https://inspira-ui.com
 */
import { cn } from '@/lib/utils'

interface Props {
  class?: string
  colSpan?: number
  rowSpan?: number
}

const props = withDefaults(defineProps<Props>(), {
  colSpan: 1,
  rowSpan: 1
})

const spanClass = {
  1: '',
  2: 'md:col-span-2',
  3: 'md:col-span-3'
}

const rowClass = {
  1: '',
  2: 'md:row-span-2'
}
</script>

<template>
  <div 
    :class="cn(
      'group relative overflow-hidden rounded-2xl bg-white/80 backdrop-blur-sm border border-gray-200/50',
      'p-6 transition-all duration-500',
      'hover:shadow-2xl hover:shadow-blue-500/10 hover:-translate-y-1',
      'before:absolute before:inset-0 before:bg-gradient-to-br before:from-blue-500/5 before:to-purple-500/5 before:opacity-0 before:transition-opacity before:duration-500',
      'hover:before:opacity-100',
      spanClass[props.colSpan as keyof typeof spanClass],
      rowClass[props.rowSpan as keyof typeof rowClass],
      props.class
    )"
  >
    <slot />
  </div>
</template>
