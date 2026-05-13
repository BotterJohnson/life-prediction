<script setup lang="ts">
import { cn } from '@/lib/utils'

interface Props {
  class?: string
  hover?: boolean
  gradient?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  hover: true,
  gradient: false
})
</script>

<template>
  <div 
    :class="cn(
      'rounded-xl border bg-card text-card-foreground shadow-sm',
      hover && 'transition-all duration-300 hover:shadow-lg hover:-translate-y-1',
      gradient && 'bg-gradient-to-br from-white to-blue-50/50',
      props.class
    )"
  >
    <slot />
  </div>
</template>
