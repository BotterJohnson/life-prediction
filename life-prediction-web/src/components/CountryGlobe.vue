<template>
  <div
    ref="containerRef"
    class="relative h-full min-h-[420px] w-full select-none overflow-hidden rounded-2xl border border-slate-800/70 bg-slate-950/95 shadow-inner"
    @mouseleave="handleContainerLeave"
  >
    <canvas ref="canvasRef" class="h-full w-full touch-none cursor-grab active:cursor-grabbing"></canvas>

    <div class="pointer-events-none absolute inset-0 z-[5]">
      <button
        v-for="marker in screenMarkers"
        :key="marker.id"
        type="button"
        class="pointer-events-auto absolute block h-7 w-7 -translate-x-1/2 -translate-y-1/2 rounded-full opacity-0"
        :style="{
          left: `${marker.x}px`,
          top: `${marker.y}px`
        }"
        @mouseenter="handleMarkerEnter(marker)"
        @mousemove="handleMarkerEnter(marker)"
        @mouseleave="handleMarkerLeave"
      />
    </div>

    <div
      v-if="hoveredPoint"
      class="pointer-events-none absolute z-10"
      :style="{
        left: `${tooltipPos.x}px`,
        top: `${tooltipPos.y - 12}px`,
        transform: 'translate(-50%, -100%)'
      }"
    >
      <div class="rounded-lg border border-slate-600/70 bg-slate-900/95 px-3 py-2 text-white shadow-2xl backdrop-blur-sm">
        <div class="flex items-center gap-2">
          <div class="h-2.5 w-2.5 rounded-full" :style="{ backgroundColor: hoveredPoint.color }"></div>
          <div class="text-sm font-bold">{{ hoveredPoint.displayName || hoveredPoint.label }}</div>
        </div>
        <div class="mt-1 text-xs text-slate-300">
          {{ t('countryData.globeLifeLabel') }}:
          <span class="text-sm font-semibold text-white">{{ Number(hoveredPoint.value).toFixed(1) }}</span>
          {{ t('countryData.globeLifeUnit') }}
        </div>
      </div>
      <div class="mx-auto h-0 w-0 border-l-[6px] border-r-[6px] border-t-[6px] border-l-transparent border-r-transparent border-t-slate-900/95"></div>
    </div>

    <div v-if="loading" class="absolute inset-0 flex items-center justify-center bg-slate-950/60 backdrop-blur-sm">
      <div class="flex items-center gap-2 text-sm text-slate-200">
        <span class="material-symbols-outlined animate-spin">progress_activity</span>
        {{ t('common.loading') }}
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, onUnmounted, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import * as THREE from 'three'

type GlobePoint = {
  id?: string | number
  label?: string
  displayName?: string
  countryCode?: string
  lat: number
  lon: number
  value: number
  color: string
}

type ScreenMarker = {
  id: string
  x: number
  y: number
  data: GlobePoint
}

const props = defineProps<{
  points: GlobePoint[]
  loading?: boolean
}>()

const { t } = useI18n()
const canvasRef = ref<HTMLCanvasElement | null>(null)
const containerRef = ref<HTMLDivElement | null>(null)
const hoveredPoint = ref<GlobePoint | null>(null)
const hoveredMarkerId = ref<string | null>(null)
const tooltipPos = ref({ x: 0, y: 0 })
const screenMarkers = ref<ScreenMarker[]>([])

let renderer: THREE.WebGLRenderer | null = null
let camera: THREE.PerspectiveCamera | null = null
let scene: THREE.Scene | null = null
let globe: THREE.Mesh | null = null
let markerGroup: THREE.Group | null = null
let animationId: number | null = null
let isDragging = false
let previousMousePosition = { x: 0, y: 0 }
let rotation = { x: 0.3, y: 0 }
let autoRotate = true
const pointerState = { inside: false }
let removeInteractionListeners: (() => void) | null = null
let resizeObserver: ResizeObserver | null = null
let markerEntries: Array<{ object: THREE.Object3D; data: GlobePoint; id: string }> = []

function getPointId(point: GlobePoint, index: number) {
  return String(point.id ?? point.countryCode ?? point.label ?? point.displayName ?? index)
}

function projectToScreen(worldPos: THREE.Vector3) {
  if (!camera || !containerRef.value) {
    return null
  }

  const projected = worldPos.clone().project(camera)
  const width = containerRef.value.clientWidth
  const height = containerRef.value.clientHeight

  return {
    x: (projected.x * 0.5 + 0.5) * width,
    y: (-projected.y * 0.5 + 0.5) * height
  }
}

function latLonToVector3(lat: number, lon: number, radius: number) {
  const phi = (90 - lat) * (Math.PI / 180)
  const theta = (lon + 180) * (Math.PI / 180)
  return new THREE.Vector3(
    -(radius * Math.sin(phi) * Math.cos(theta)),
    radius * Math.cos(phi),
    radius * Math.sin(phi) * Math.sin(theta)
  )
}

function updateScreenMarkers() {
  if (!camera || !containerRef.value || !markerGroup || !markerEntries.length) {
    screenMarkers.value = []
    return
  }

  markerGroup.updateMatrixWorld(true)
  camera.updateMatrixWorld(true)

  const nextMarkers: ScreenMarker[] = []

  for (const entry of markerEntries) {
    const worldPos = new THREE.Vector3()
    entry.object.getWorldPosition(worldPos)

    const surfaceNormal = worldPos.clone().normalize()
    const toCamera = camera.position.clone().sub(worldPos).normalize()

    if (surfaceNormal.dot(toCamera) <= 0) {
      continue
    }

    const screenPos = projectToScreen(worldPos)
    if (!screenPos) {
      continue
    }

    nextMarkers.push({
      id: entry.id,
      x: screenPos.x,
      y: screenPos.y,
      data: entry.data
    })
  }

  screenMarkers.value = nextMarkers

  if (!hoveredPoint.value || !hoveredMarkerId.value) {
    return
  }

  const activeMarker = nextMarkers.find(marker => marker.id === hoveredMarkerId.value)
  if (!activeMarker) {
    hoveredPoint.value = null
    hoveredMarkerId.value = null
    return
  }

  hoveredPoint.value = activeMarker.data
  tooltipPos.value.x = activeMarker.x
  tooltipPos.value.y = activeMarker.y
}

function handleMarkerEnter(marker: ScreenMarker) {
  pointerState.inside = true
  autoRotate = false
  hoveredPoint.value = marker.data
  hoveredMarkerId.value = marker.id
  tooltipPos.value.x = marker.x
  tooltipPos.value.y = marker.y
  if (canvasRef.value) {
    canvasRef.value.style.cursor = 'pointer'
  }
}

function handleMarkerLeave() {
  if (canvasRef.value) {
    canvasRef.value.style.cursor = isDragging ? 'grabbing' : 'grab'
  }
}

function handleContainerLeave() {
  pointerState.inside = false
  hoveredPoint.value = null
  hoveredMarkerId.value = null
  autoRotate = true
  if (canvasRef.value) {
    canvasRef.value.style.cursor = isDragging ? 'grabbing' : 'grab'
  }
}

function init() {
  if (!canvasRef.value || !containerRef.value) {
    return
  }

  const width = containerRef.value.clientWidth
  const height = containerRef.value.clientHeight

  scene = new THREE.Scene()
  camera = new THREE.PerspectiveCamera(45, width / height, 0.1, 1000)
  camera.position.z = 2.5

  renderer = new THREE.WebGLRenderer({ canvas: canvasRef.value, antialias: true, alpha: true })
  renderer.setSize(width, height)
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2))

  const geometry = new THREE.SphereGeometry(1, 64, 64)
  const textureLoader = new THREE.TextureLoader()
  const material = new THREE.MeshPhongMaterial({
    map: textureLoader.load('https://unpkg.com/three-globe@2.31.1/example/img/earth-blue-marble.jpg'),
    bumpMap: textureLoader.load('https://unpkg.com/three-globe@2.31.1/example/img/earth-topology.png'),
    bumpScale: 0.015,
    specularMap: textureLoader.load('https://unpkg.com/three-globe@2.31.1/example/img/earth-water.png'),
    specular: new THREE.Color(0x333333),
    shininess: 15
  })
  globe = new THREE.Mesh(geometry, material)
  scene.add(globe)

  const atmosphereMaterial = new THREE.ShaderMaterial({
    vertexShader: `
      varying vec3 vNormal;
      void main() {
        vNormal = normalize(normalMatrix * normal);
        gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.0);
      }
    `,
    fragmentShader: `
      varying vec3 vNormal;
      void main() {
        float intensity = pow(0.65 - dot(vNormal, vec3(0.0, 0.0, 1.0)), 2.0);
        gl_FragColor = vec4(0.3, 0.6, 1.0, 1.0) * intensity;
      }
    `,
    blending: THREE.AdditiveBlending,
    side: THREE.BackSide,
    transparent: true
  })
  scene.add(new THREE.Mesh(new THREE.SphereGeometry(1.05, 64, 64), atmosphereMaterial))

  markerGroup = new THREE.Group()
  scene.add(markerGroup)

  scene.add(new THREE.AmbientLight(0xffffff, 0.6))
  const dirLight = new THREE.DirectionalLight(0xffffff, 0.8)
  dirLight.position.set(5, 3, 5)
  scene.add(dirLight)

  setupInteraction()
  updateMarkers()
  animate()
}

function setupInteraction() {
  if (!canvasRef.value) {
    return
  }
  const canvas = canvasRef.value

  const handleMouseDown = (e: MouseEvent) => {
    isDragging = true
    autoRotate = false
    hoveredPoint.value = null
    hoveredMarkerId.value = null
    previousMousePosition = { x: e.clientX, y: e.clientY }
  }

  const handleMouseMove = (e: MouseEvent) => {
    pointerState.inside = true

    if (!isDragging) {
      autoRotate = false
      hoveredPoint.value = null
      hoveredMarkerId.value = null
      if (canvasRef.value) {
        canvasRef.value.style.cursor = 'grab'
      }
      return
    }

    const deltaX = e.clientX - previousMousePosition.x
    const deltaY = e.clientY - previousMousePosition.y
    rotation.y += deltaX * 0.005
    rotation.x += deltaY * 0.005
    rotation.x = Math.max(-Math.PI / 2, Math.min(Math.PI / 2, rotation.x))
    previousMousePosition = { x: e.clientX, y: e.clientY }
  }

  const handleMouseUp = () => {
    isDragging = false
    if (!pointerState.inside) {
      autoRotate = true
    }
  }

  const handleWheel = (e: WheelEvent) => {
    e.preventDefault()
    if (!camera) {
      return
    }
    camera.position.z += e.deltaY * 0.001
    camera.position.z = Math.max(1.5, Math.min(4, camera.position.z))
    updateScreenMarkers()
  }

  canvas.addEventListener('mousedown', handleMouseDown)
  canvas.addEventListener('mousemove', handleMouseMove)
  canvas.addEventListener('wheel', handleWheel)
  window.addEventListener('mouseup', handleMouseUp)

  removeInteractionListeners = () => {
    canvas.removeEventListener('mousedown', handleMouseDown)
    canvas.removeEventListener('mousemove', handleMouseMove)
    canvas.removeEventListener('wheel', handleWheel)
    window.removeEventListener('mouseup', handleMouseUp)
  }
}

function updateMarkers() {
  if (!markerGroup) {
    return
  }

  while (markerGroup.children.length > 0) {
    markerGroup.remove(markerGroup.children[0])
  }
  markerEntries = []

  props.points.forEach((point, index) => {
    const pos = latLonToVector3(point.lat, point.lon, 1.015)
    const pointId = getPointId(point, index)

    const dotGeo = new THREE.SphereGeometry(0.009, 8, 8)
    const dotMat = new THREE.MeshBasicMaterial({ color: point.color })
    const dot = new THREE.Mesh(dotGeo, dotMat)
    dot.position.copy(pos)
    markerGroup!.add(dot)
    markerEntries.push({ object: dot, data: point, id: pointId })

    const glowGeo = new THREE.SphereGeometry(0.016, 8, 8)
    const glowMat = new THREE.MeshBasicMaterial({
      color: point.color,
      transparent: true,
      opacity: 0.3
    })
    const glow = new THREE.Mesh(glowGeo, glowMat)
    glow.position.copy(pos)
    markerGroup!.add(glow)
  })

  updateScreenMarkers()
}

function animate() {
  if (!renderer || !scene || !camera || !globe || !markerGroup) {
    return
  }

  if (autoRotate && !pointerState.inside && !isDragging) {
    rotation.y += 0.002
  }

  globe.rotation.x = rotation.x
  globe.rotation.y = rotation.y
  markerGroup.rotation.x = rotation.x
  markerGroup.rotation.y = rotation.y

  updateScreenMarkers()
  renderer.render(scene, camera)
  animationId = requestAnimationFrame(animate)
}

function onResize() {
  if (!containerRef.value || !camera || !renderer) {
    return
  }

  const width = containerRef.value.clientWidth
  const height = containerRef.value.clientHeight
  camera.aspect = width / height
  camera.updateProjectionMatrix()
  renderer.setSize(width, height)
  updateScreenMarkers()
}

watch(() => props.points, updateMarkers, { deep: true })

onMounted(() => {
  init()
  if (containerRef.value && typeof ResizeObserver !== 'undefined') {
    resizeObserver = new ResizeObserver(() => {
      onResize()
    })
    resizeObserver.observe(containerRef.value)
  }
  window.addEventListener('resize', onResize)
})

onUnmounted(() => {
  if (animationId) {
    cancelAnimationFrame(animationId)
  }
  if (renderer) {
    renderer.dispose()
  }
  removeInteractionListeners?.()
  resizeObserver?.disconnect()
  screenMarkers.value = []
  window.removeEventListener('resize', onResize)
})
</script>
