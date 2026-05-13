<script setup lang="ts">
/**
 * Inspira UI 风格 - 发光卡片组件
 * 参考: https://inspira-ui.com
 */
import { cn } from '@/lib/utils'

interface Props {
  class?: string
  glowColor?: string
}

const props = withDefaults(defineProps<Props>(), {
  glowColor: 'blue'
})

const glowColors: Record<string, string> = {
  blue: 'before:bg-blue-500/20 hover:before:bg-blue-500/30',
  purple: 'before:bg-purple-500/20 hover:before:bg-purple-500/30',
  green: 'before:bg-green-500/20 hover:before:bg-green-500/30',
  orange: 'before:bg-orange-500/20 hover:before:bg-orange-500/30',
}
</script>

<template>
  <div 
    :class="cn(
      'relative rounded-2xl bg-white/80 dark:bg-gray-800/80 backdrop-blur-sm border border-white/50 dark:border-gray-700/50 p-6',
      'before:absolute before:inset-0 before:rounded-2xl before:blur-xl before:-z-10 before:transition-all before:duration-500',
      glowColors[props.glowColor] || glowColors.blue,
      'transition-all duration-300 hover:shadow-2xl hover:-translate-y-1',
      props.class
    )"
  >
    <slot />
  </div>
</template>
