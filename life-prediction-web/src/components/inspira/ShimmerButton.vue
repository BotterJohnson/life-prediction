<script setup lang="ts">
/**
 * Inspira UI 风格 - 闪光按钮组件
 * 参考: https://inspira-ui.com
 */
import { cn } from '@/lib/utils'

interface Props {
  class?: string
  shimmerColor?: string
  background?: string
}

const props = withDefaults(defineProps<Props>(), {
  shimmerColor: 'rgba(255,255,255,0.3)',
  background: 'linear-gradient(135deg, #3b82f6 0%, #8b5cf6 100%)'
})
</script>

<template>
  <button
    :class="cn(
      'relative inline-flex h-12 items-center justify-center rounded-xl px-8 font-medium text-white',
      'overflow-hidden transition-all duration-300',
      'hover:scale-105 hover:shadow-2xl active:scale-100',
      'disabled:opacity-50 disabled:cursor-not-allowed',
      props.class
    )"
    :style="{ background: props.background }"
  >
    <span class="relative z-10">
      <slot />
    </span>
    <div 
      class="absolute inset-0 -translate-x-full animate-shimmer"
      :style="{
        background: `linear-gradient(90deg, transparent, ${props.shimmerColor}, transparent)`
      }"
    />
  </button>
</template>

<style scoped>
.animate-shimmer {
  animation: shimmer 2s infinite;
}

@keyframes shimmer {
  100% {
    transform: translateX(100%);
  }
}
</style>
