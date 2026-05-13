<script setup lang="ts">
/**
 * Inspira UI 风格 - 渐变文字组件
 * 参考: https://inspira-ui.com
 */
import { cn } from '@/lib/utils'

interface Props {
  class?: string
  gradient?: string
}

const props = withDefaults(defineProps<Props>(), {
  gradient: 'from-blue-600 via-purple-500 to-pink-500'
})
</script>

<template>
  <span 
    :class="cn(
      'bg-gradient-to-r bg-clip-text text-transparent animate-gradient',
      props.gradient,
      props.class
    )"
  >
    <slot />
  </span>
</template>

<style scoped>
.animate-gradient {
  background-size: 200% auto;
  animation: gradient 3s linear infinite;
}

@keyframes gradient {
  0% { background-position: 0% center; }
  50% { background-position: 100% center; }
  100% { background-position: 0% center; }
}
</style>
