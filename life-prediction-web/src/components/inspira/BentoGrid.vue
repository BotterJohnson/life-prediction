<script setup lang="ts">
/**
 * Inspira UI 风格 - Bento Grid 布局组件
 * 参考: https://inspira-ui.com
 */
import { cn } from '@/lib/utils'

interface Props {
  class?: string
}

const props = defineProps<Props>()
</script>

<template>
  <div 
    :class="cn(
      'grid auto-rows-[18rem] grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4',
      props.class
    )"
  >
    <slot />
  </div>
</template>
