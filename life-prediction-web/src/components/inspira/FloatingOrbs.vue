<script setup lang="ts">
/**
 * Inspira UI 风格 - 浮动光球背景组件
 * 参考: https://inspira-ui.com
 */
interface Props {
  count?: number
}

const props = withDefaults(defineProps<Props>(), {
  count: 3
})

const orbs = Array.from({ length: props.count }, (_, i) => ({
  id: i,
  size: 200 + Math.random() * 300,
  x: Math.random() * 100,
  y: Math.random() * 100,
  delay: i * 0.5,
  duration: 15 + Math.random() * 10
}))
</script>

<template>
  <div class="absolute inset-0 overflow-hidden pointer-events-none">
    <div
      v-for="orb in orbs"
      :key="orb.id"
      class="absolute rounded-full blur-3xl opacity-30 animate-float"
      :style="{
        width: `${orb.size}px`,
        height: `${orb.size}px`,
        left: `${orb.x}%`,
        top: `${orb.y}%`,
        background: `radial-gradient(circle, rgba(59, 130, 246, 0.4) 0%, rgba(147, 51, 234, 0.2) 50%, transparent 70%)`,
        animationDelay: `${orb.delay}s`,
        animationDuration: `${orb.duration}s`
      }"
    />
  </div>
</template>

<style scoped>
.animate-float {
  animation: float ease-in-out infinite;
}

@keyframes float {
  0%, 100% {
    transform: translate(0, 0) scale(1);
  }
  25% {
    transform: translate(30px, -30px) scale(1.05);
  }
  50% {
    transform: translate(-20px, 20px) scale(0.95);
  }
  75% {
    transform: translate(20px, 10px) scale(1.02);
  }
}
</style>
