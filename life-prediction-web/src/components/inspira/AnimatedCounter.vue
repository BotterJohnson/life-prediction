<script setup lang="ts">
/**
 * Inspira UI 风格 - 动画数字组件
 * 参考: https://inspira-ui.com
 */
import { ref, watch, onMounted } from 'vue'
import { cn } from '@/lib/utils'

interface Props {
  value: number
  duration?: number
  decimals?: number
  class?: string
}

const props = withDefaults(defineProps<Props>(), {
  duration: 1500,
  decimals: 0
})

const displayValue = ref(0)

function animateValue(start: number, end: number, duration: number) {
  const startTime = performance.now()
  
  function update(currentTime: number) {
    const elapsed = currentTime - startTime
    const progress = Math.min(elapsed / duration, 1)
    
    // 使用 easeOutExpo 缓动函数
    const easeProgress = 1 - Math.pow(2, -10 * progress)
    displayValue.value = start + (end - start) * easeProgress
    
    if (progress < 1) {
      requestAnimationFrame(update)
    }
  }
  
  requestAnimationFrame(update)
}

onMounted(() => {
  animateValue(0, props.value, props.duration)
})

watch(() => props.value, (newVal, oldVal) => {
  animateValue(oldVal || 0, newVal, props.duration)
})
</script>

<template>
  <span :class="cn('tabular-nums', props.class)">
    {{ displayValue.toFixed(props.decimals) }}
  </span>
</template>
