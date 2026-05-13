<template>
  <div class="warp-root" :class="props.class" :style="rootStyle">
    <div class="warp-grid"></div>
    <div class="warp-beams">
      <Beam
        v-for="beam in beams"
        :key="beam.id"
        :side="beam.side"
        :offset="beam.offset"
        :size="beamSize"
        :delay="beam.delay"
        :duration="beamDuration"
        :color="beamColor"
      />
    </div>
    <div class="warp-slot">
      <slot />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import Beam from './Beam.vue'

interface Props {
  perspective?: number
  beamsPerSide?: number
  beamSize?: number
  beamDelayMax?: number
  beamDelayMin?: number
  beamDuration?: number
  gridColor?: string
  beamColor?: string
  class?: string
}

const props = withDefaults(defineProps<Props>(), {
  perspective: 100,
  beamsPerSide: 3,
  beamSize: 5,
  beamDelayMax: 3,
  beamDelayMin: 0,
  beamDuration: 3,
  gridColor: 'rgba(99, 102, 241, 0.15)',
  beamColor: 'rgba(99, 102, 241, 0.6)'
})

const beamSize = computed(() => props.beamSize)
const beamDuration = computed(() => props.beamDuration)
const beamColor = computed(() => props.beamColor)

const rootStyle = computed(() => ({
  perspective: `${props.perspective}px`,
  '--grid-color': props.gridColor
}))

const beams = computed(() => {
  const items: Array<{
    id: string
    side: 'top' | 'bottom' | 'left' | 'right'
    offset: number
    delay: number
  }> = []
  const count = props.beamsPerSide
  const step = 100 / (count + 1)
  const sides: Array<'top' | 'bottom' | 'left' | 'right'> = ['top', 'bottom', 'left', 'right']

  sides.forEach((side) => {
    for (let i = 1; i <= count; i += 1) {
      const offset = step * i
      const delayRange = props.beamDelayMax - props.beamDelayMin
      const delay = props.beamDelayMin + (delayRange * (i - 1)) / Math.max(1, count - 1)
      items.push({
        id: `${side}-${i}`,
        side,
        offset,
        delay
      })
    }
  })

  return items
})
</script>

<style scoped>
.warp-root {
  position: fixed;
  inset: 0;
  overflow: hidden;
  pointer-events: none;
  transform-style: preserve-3d;
}

.warp-grid {
  position: absolute;
  top: -50%;
  left: -10%;
  right: -10%;
  height: 200%;
  background-image:
    linear-gradient(to right, var(--grid-color) 1px, transparent 1px),
    linear-gradient(to bottom, var(--grid-color) 1px, transparent 1px);
  background-size: 48px 48px;
  background-position: 0 0;
  transform: rotateX(55deg);
  transform-origin: center center;
  opacity: 0.75;
  animation: gridDrift 20s linear infinite;
  mask-image: radial-gradient(ellipse 100% 80% at 50% 50%, #000 30%, transparent 70%);
  -webkit-mask-image: radial-gradient(ellipse 100% 80% at 50% 50%, #000 30%, transparent 70%);
}

.warp-beams {
  position: absolute;
  top: -50%;
  left: -10%;
  right: -10%;
  height: 200%;
  transform: rotateX(55deg);
  transform-origin: center center;
  mix-blend-mode: screen;
}

.warp-slot {
  position: relative;
  pointer-events: auto;
}

@keyframes gridDrift {
  0% {
    background-position: 0 0;
  }
  100% {
    background-position: 96px 96px;
  }
}
</style>
