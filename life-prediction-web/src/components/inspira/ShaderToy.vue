<template>
  <canvas ref="canvasRef" class="w-full h-full" />
</template>

<script lang="ts" setup>
import { ref, onMounted, onUnmounted } from 'vue'

interface Props {
  shaderCode: string
  hue?: number
  saturation?: number
  brightness?: number
  speed?: number
  mouseSensitivity?: number
  damping?: number
}

const props = withDefaults(defineProps<Props>(), {
  hue: 0,
  saturation: 1,
  brightness: 1,
  speed: 1,
  mouseSensitivity: 0.5,
  damping: 1
})

const canvasRef = ref<HTMLCanvasElement | null>(null)
let gl: WebGLRenderingContext | null = null
let program: WebGLProgram | null = null
let animationId: number | null = null
let startTime = Date.now()
let mouseX = 0
let mouseY = 0
let lastRenderTime = 0
const targetFPS = 30 // 限制帧率以提高性能

const vertexShaderSource = `
  attribute vec2 a_position;
  void main() {
    gl_Position = vec4(a_position, 0.0, 1.0);
  }
`

function createShader(gl: WebGLRenderingContext, type: number, source: string): WebGLShader | null {
  const shader = gl.createShader(type)
  if (!shader) return null
  gl.shaderSource(shader, source)
  gl.compileShader(shader)
  if (!gl.getShaderParameter(shader, gl.COMPILE_STATUS)) {
    console.error('Shader compile error:', gl.getShaderInfoLog(shader))
    gl.deleteShader(shader)
    return null
  }
  return shader
}

function createProgram(gl: WebGLRenderingContext, vertexShader: WebGLShader, fragmentShader: WebGLShader): WebGLProgram | null {
  const prog = gl.createProgram()
  if (!prog) return null
  gl.attachShader(prog, vertexShader)
  gl.attachShader(prog, fragmentShader)
  gl.linkProgram(prog)
  if (!gl.getProgramParameter(prog, gl.LINK_STATUS)) {
    console.error('Program link error:', gl.getProgramInfoLog(prog))
    gl.deleteProgram(prog)
    return null
  }
  return prog
}

function getFragmentShaderSource(): string {
  return `
    precision mediump float;
    uniform vec2 iResolution;
    uniform float iTime;
    uniform vec4 iMouse;
    uniform float uHue;
    uniform float uSaturation;
    uniform float uBrightness;
    
    vec3 hueShift(vec3 color, float hue) {
      const vec3 k = vec3(0.57735, 0.57735, 0.57735);
      float cosAngle = cos(hue);
      return vec3(color * cosAngle + cross(k, color) * sin(hue) + k * dot(k, color) * (1.0 - cosAngle));
    }
    
    vec3 adjustSaturation(vec3 color, float saturation) {
      float grey = dot(color, vec3(0.2126, 0.7152, 0.0722));
      return mix(vec3(grey), color, saturation);
    }
    
    ${props.shaderCode}
    
    void main() {
      vec4 fragColor;
      mainImage(fragColor, gl_FragCoord.xy);
      vec3 color = fragColor.rgb;
      color = hueShift(color, uHue * 3.14159265 / 180.0);
      color = adjustSaturation(color, uSaturation);
      color *= uBrightness;
      gl_FragColor = vec4(color, fragColor.a);
    }
  `
}

function initWebGL() {
  if (!canvasRef.value) return
  
  gl = canvasRef.value.getContext('webgl', { 
    antialias: false, // 关闭抗锯齿提高性能
    preserveDrawingBuffer: false,
    powerPreference: 'low-power' // 使用低功耗模式
  })
  if (!gl) {
    console.error('WebGL not supported')
    return
  }

  const vertexShader = createShader(gl, gl.VERTEX_SHADER, vertexShaderSource)
  const fragmentShader = createShader(gl, gl.FRAGMENT_SHADER, getFragmentShaderSource())
  
  if (!vertexShader || !fragmentShader) return
  
  program = createProgram(gl, vertexShader, fragmentShader)
  if (!program) return

  const positionBuffer = gl.createBuffer()
  gl.bindBuffer(gl.ARRAY_BUFFER, positionBuffer)
  gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([
    -1, -1, 1, -1, -1, 1,
    -1, 1, 1, -1, 1, 1
  ]), gl.STATIC_DRAW)

  const positionLocation = gl.getAttribLocation(program, 'a_position')
  gl.enableVertexAttribArray(positionLocation)
  gl.vertexAttribPointer(positionLocation, 2, gl.FLOAT, false, 0, 0)
}

function render(currentTime: number) {
  // 限制帧率
  if (currentTime - lastRenderTime < 1000 / targetFPS) {
    animationId = requestAnimationFrame(render)
    return
  }
  lastRenderTime = currentTime

  if (!gl || !program || !canvasRef.value) {
    animationId = requestAnimationFrame(render)
    return
  }

  const rect = canvasRef.value.getBoundingClientRect()
  // 降低分辨率以提高性能
  const scale = 0.5
  canvasRef.value.width = rect.width * scale
  canvasRef.value.height = rect.height * scale
  gl.viewport(0, 0, canvasRef.value.width, canvasRef.value.height)

  gl.useProgram(program)

  const resolutionLocation = gl.getUniformLocation(program, 'iResolution')
  const timeLocation = gl.getUniformLocation(program, 'iTime')
  const mouseLocation = gl.getUniformLocation(program, 'iMouse')
  const hueLocation = gl.getUniformLocation(program, 'uHue')
  const saturationLocation = gl.getUniformLocation(program, 'uSaturation')
  const brightnessLocation = gl.getUniformLocation(program, 'uBrightness')

  gl.uniform2f(resolutionLocation, canvasRef.value.width, canvasRef.value.height)
  gl.uniform1f(timeLocation, ((Date.now() - startTime) / 1000) * props.speed)
  gl.uniform4f(mouseLocation, mouseX * props.mouseSensitivity * scale, mouseY * props.mouseSensitivity * scale, 0, 0)
  gl.uniform1f(hueLocation, props.hue)
  gl.uniform1f(saturationLocation, props.saturation)
  gl.uniform1f(brightnessLocation, props.brightness)

  gl.drawArrays(gl.TRIANGLES, 0, 6)

  animationId = requestAnimationFrame(render)
}

function handleMouseMove(e: MouseEvent) {
  if (!canvasRef.value) return
  const rect = canvasRef.value.getBoundingClientRect()
  mouseX = e.clientX - rect.left
  mouseY = rect.height - (e.clientY - rect.top)
}

onMounted(() => {
  initWebGL()
  animationId = requestAnimationFrame(render)
  window.addEventListener('mousemove', handleMouseMove, { passive: true })
})

onUnmounted(() => {
  if (animationId) cancelAnimationFrame(animationId)
  window.removeEventListener('mousemove', handleMouseMove)
})
</script>

<style scoped>
canvas {
  image-rendering: auto;
}
</style>
