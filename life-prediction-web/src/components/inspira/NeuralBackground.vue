<template>
  <canvas ref="canvasRef" :class="cn('fixed inset-0 w-full h-full pointer-events-none', props.class)" />
</template>

<script lang="ts" setup>
import { ref, onMounted, onUnmounted } from 'vue'
import type { HTMLAttributes } from 'vue'
import { cn } from '@/lib/utils'

interface Props {
  class?: HTMLAttributes['class']
  hue?: number
  saturation?: number
  chroma?: number
}

const props = withDefaults(defineProps<Props>(), {
  hue: 200,
  saturation: 0.8,
  chroma: 0.6
})

const canvasRef = ref<HTMLCanvasElement | null>(null)
let renderer: any = null
let animationId: number | null = null

const vertexShader = `
  attribute vec2 position;
  attribute vec2 uv;
  varying vec2 vUv;
  void main() {
    vUv = uv;
    gl_Position = vec4(position, 0.0, 1.0);
  }
`

const fragmentShader = `
  precision highp float;
  
  uniform float uTime;
  uniform vec2 uResolution;
  uniform float uHue;
  uniform float uSaturation;
  uniform float uChroma;
  
  varying vec2 vUv;
  
  // Simplex noise functions
  vec3 mod289(vec3 x) { return x - floor(x * (1.0 / 289.0)) * 289.0; }
  vec2 mod289(vec2 x) { return x - floor(x * (1.0 / 289.0)) * 289.0; }
  vec3 permute(vec3 x) { return mod289(((x*34.0)+1.0)*x); }
  
  float snoise(vec2 v) {
    const vec4 C = vec4(0.211324865405187, 0.366025403784439, -0.577350269189626, 0.024390243902439);
    vec2 i  = floor(v + dot(v, C.yy));
    vec2 x0 = v - i + dot(i, C.xx);
    vec2 i1 = (x0.x > x0.y) ? vec2(1.0, 0.0) : vec2(0.0, 1.0);
    vec4 x12 = x0.xyxy + C.xxzz;
    x12.xy -= i1;
    i = mod289(i);
    vec3 p = permute(permute(i.y + vec3(0.0, i1.y, 1.0)) + i.x + vec3(0.0, i1.x, 1.0));
    vec3 m = max(0.5 - vec3(dot(x0,x0), dot(x12.xy,x12.xy), dot(x12.zw,x12.zw)), 0.0);
    m = m*m;
    m = m*m;
    vec3 x = 2.0 * fract(p * C.www) - 1.0;
    vec3 h = abs(x) - 0.5;
    vec3 ox = floor(x + 0.5);
    vec3 a0 = x - ox;
    m *= 1.79284291400159 - 0.85373472095314 * (a0*a0 + h*h);
    vec3 g;
    g.x = a0.x * x0.x + h.x * x0.y;
    g.yz = a0.yz * x12.xz + h.yz * x12.yw;
    return 130.0 * dot(m, g);
  }
  
  float fbm(vec2 p) {
    float value = 0.0;
    float amplitude = 0.5;
    float frequency = 1.0;
    for (int i = 0; i < 5; i++) {
      value += amplitude * snoise(p * frequency);
      amplitude *= 0.5;
      frequency *= 2.0;
    }
    return value;
  }
  
  vec3 hsl2rgb(vec3 c) {
    vec3 rgb = clamp(abs(mod(c.x*6.0+vec3(0.0,4.0,2.0),6.0)-3.0)-1.0, 0.0, 1.0);
    return c.z + c.y * (rgb-0.5)*(1.0-abs(2.0*c.z-1.0));
  }
  
  void main() {
    vec2 uv = vUv;
    vec2 p = uv * 3.0;
    
    float time = uTime * 0.3;
    
    // Create flowing neural-like patterns
    float n1 = fbm(p + vec2(time * 0.5, time * 0.3));
    float n2 = fbm(p * 1.5 + vec2(-time * 0.4, time * 0.2) + n1 * 0.5);
    float n3 = fbm(p * 2.0 + vec2(time * 0.3, -time * 0.5) + n2 * 0.3);
    
    float pattern = n1 * 0.5 + n2 * 0.3 + n3 * 0.2;
    pattern = pattern * 0.5 + 0.5;
    
    // Create color based on pattern
    float hue = uHue / 360.0 + pattern * 0.1;
    float sat = uSaturation * (0.7 + pattern * 0.3);
    float light = uChroma * (0.3 + pattern * 0.4);
    
    vec3 color = hsl2rgb(vec3(hue, sat, light));
    
    // Add some glow effect
    float glow = smoothstep(0.3, 0.7, pattern);
    color += vec3(0.1, 0.15, 0.2) * glow;
    
    // Vignette
    float vignette = 1.0 - length((uv - 0.5) * 1.2);
    vignette = smoothstep(0.0, 1.0, vignette);
    color *= vignette * 0.8 + 0.2;
    
    gl_FragColor = vec4(color, 1.0);
  }
`

async function initOGL() {
  if (!canvasRef.value) return
  
  try {
    const { Renderer, Program, Mesh, Triangle } = await import('ogl')
    
    renderer = new Renderer({
      canvas: canvasRef.value,
      width: window.innerWidth,
      height: window.innerHeight,
      dpr: Math.min(window.devicePixelRatio, 2),
      alpha: false,
      antialias: false
    })
    
    const gl = renderer.gl
    gl.clearColor(0.05, 0.05, 0.1, 1)
    
    const geometry = new Triangle(gl)
    
    const program = new Program(gl, {
      vertex: vertexShader,
      fragment: fragmentShader,
      uniforms: {
        uTime: { value: 0 },
        uResolution: { value: [window.innerWidth, window.innerHeight] },
        uHue: { value: props.hue },
        uSaturation: { value: props.saturation },
        uChroma: { value: props.chroma }
      }
    })
    
    const mesh = new Mesh(gl, { geometry, program })
    
    function resize() {
      if (!renderer) return
      renderer.setSize(window.innerWidth, window.innerHeight)
      program.uniforms.uResolution.value = [window.innerWidth, window.innerHeight]
    }
    
    window.addEventListener('resize', resize)
    
    let startTime = Date.now()
    
    function animate() {
      if (!renderer) return
      
      program.uniforms.uTime.value = (Date.now() - startTime) / 1000
      program.uniforms.uHue.value = props.hue
      program.uniforms.uSaturation.value = props.saturation
      program.uniforms.uChroma.value = props.chroma
      
      renderer.render({ scene: mesh })
      animationId = requestAnimationFrame(animate)
    }
    
    animate()
  } catch (error) {
    console.error('Failed to initialize OGL:', error)
  }
}

onMounted(() => {
  initOGL()
})

onUnmounted(() => {
  if (animationId) cancelAnimationFrame(animationId)
  if (renderer) {
    renderer.gl.getExtension('WEBGL_lose_context')?.loseContext()
    renderer = null
  }
})
</script>
