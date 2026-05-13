<template>
  <div :class="['warp-beam', `warp-beam--${props.side}`]" :style="beamStyle"></div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

interface Props {
  side: 'top' | 'bottom' | 'left' | 'right'
  offset: number
  size: number
  delay: number
  duration: number
  color?: string
}

const props = withDefaults(defineProps<Props>(), {
  color: 'rgba(99, 102, 241, 0.8)'
})

const beamStyle = computed(() => ({
  '--beam-offset': `${props.offset}%`,
  '--beam-size': `${props.size}px`,
  '--beam-delay': `${props.delay}s`,
  '--beam-duration': `${props.duration}s`,
  '--beam-color': props.color
}))
</script>

<style scoped>
.warp-beam {
  position: absolute;
  opacity: 0;
  background: linear-gradient(90deg, transparent, var(--beam-color), transparent);
  filter: blur(2px);
  box-shadow: 0 0 20px var(--beam-color), 0 0 40px var(--beam-color);
  animation-duration: var(--beam-duration);
  animation-delay: var(--beam-delay);
  animation-timing-function: ease-in-out;
  animation-iteration-count: infinite;
  animation-fill-mode: both;
}

.warp-beam--top,
.warp-beam--bottom {
  width: var(--beam-size);
  height: 200%;
  left: var(--beam-offset);
}

.warp-beam--left,
.warp-beam--right {
  height: var(--beam-size);
  width: 200%;
  top: var(--beam-offset);
}

.warp-beam--top {
  top: -50%;
  animation-name: beamDown;
}

.warp-beam--bottom {
  bottom: -50%;
  animation-name: beamUp;
}

.warp-beam--left {
  left: -50%;
  animation-name: beamRight;
}

.warp-beam--right {
  right: -50%;
  animation-name: beamLeft;
}

@keyframes beamDown {
  0% {
    opacity: 0;
    transform: translateY(-20%);
  }
  10% {
    opacity: 0.8;
  }
  90% {
    opacity: 0.8;
    transform: translateY(100%);
  }
  100% {
    opacity: 0;
    transform: translateY(120%);
  }
}

@keyframes beamUp {
  0% {
    opacity: 0;
    transform: translateY(20%);
  }
  10% {
    opacity: 0.8;
  }
  90% {
    opacity: 0.8;
    transform: translateY(-100%);
  }
  100% {
    opacity: 0;
    transform: translateY(-120%);
  }
}

@keyframes beamRight {
  0% {
    opacity: 0;
    transform: translateX(-20%);
  }
  10% {
    opacity: 0.8;
  }
  90% {
    opacity: 0.8;
    transform: translateX(100%);
  }
  100% {
    opacity: 0;
    transform: translateX(120%);
  }
}

@keyframes beamLeft {
  0% {
    opacity: 0;
    transform: translateX(20%);
  }
  10% {
    opacity: 0.8;
  }
  90% {
    opacity: 0.8;
    transform: translateX(-100%);
  }
  100% {
    opacity: 0;
    transform: translateX(-120%);
  }
}
</style>
