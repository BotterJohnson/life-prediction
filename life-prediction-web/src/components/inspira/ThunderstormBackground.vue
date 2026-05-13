<template>
  <div :class="cn('absolute inset-0', props.class)">
    <ShaderToy
      :shader-code="shader"
      :hue="props.hue"
      :saturation="props.saturation"
      :brightness="props.brightness"
      :speed="props.speed"
      :mouse-sensitivity="props.mouseSensitivity"
      :damping="props.damping"
    />
  </div>
</template>

<script lang="ts" setup>
import type { HTMLAttributes } from 'vue'
import { cn } from '@/lib/utils'
import ShaderToy from './ShaderToy.vue'

interface Props {
  class?: HTMLAttributes['class']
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

const shader = `
float hash(vec2 p) {
  return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
}

float noise(vec2 p) {
  vec2 i = floor(p);
  vec2 f = fract(p);
  float a = hash(i);
  float b = hash(i + vec2(1.0, 0.0));
  float c = hash(i + vec2(0.0, 1.0));
  float d = hash(i + vec2(1.0, 1.0));
  vec2 u = f * f * (3.0 - 2.0 * f);
  return mix(a, b, u.x) + (c - a) * u.y * (1.0 - u.x) + (d - b) * u.x * u.y;
}

float fbm(vec2 p) {
  float v = 0.0;
  float a = 0.5;
  for (int i = 0; i < 5; i++) {
    v += a * noise(p);
    p *= 2.02;
    a *= 0.5;
  }
  return v;
}

float bolt(vec2 p, float t) {
  float bend = fbm(vec2(p.y * 3.0 + t * 0.6, t * 0.2)) - 0.5;
  float x = p.x + bend * 0.4;
  float core = smoothstep(0.02, 0.0, abs(x));
  float branch = smoothstep(0.03, 0.0, abs(x + sin(p.y * 10.0 + t) * 0.1));
  return max(core, branch);
}

void mainImage(out vec4 fragColor, in vec2 fragCoord) {
  vec2 uv = fragCoord.xy / iResolution.xy;
  vec2 p = (uv - 0.5) * vec2(iResolution.x / iResolution.y, 1.0);
  float t = iTime;

  vec2 wind = vec2(t * 0.05, t * 0.02);
  float c1 = fbm(p * 1.6 + wind);
  float c2 = fbm(p * 3.2 - wind * 1.2);
  float clouds = smoothstep(0.35, 0.85, c1 * 0.6 + c2 * 0.4);
  float depth = smoothstep(-0.2, 0.7, p.y);

  vec3 base = mix(vec3(0.03, 0.04, 0.05), vec3(0.15, 0.17, 0.2), clouds);
  base += vec3(0.06) * (1.0 - depth);

  float flicker = pow(max(0.0, sin(t * 0.9 + fbm(p * 2.5) * 6.0)), 10.0);
  float boltShape = bolt(p + vec2(0.1 * sin(t * 0.2), 0.0), t);
  float lightning = boltShape * flicker;

  vec3 color = base + vec3(1.0) * lightning * 1.4;
  float glow = smoothstep(0.8, 0.0, length(p * vec2(1.2, 1.0)));
  color += vec3(0.04) * glow;

  fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
`
</script>
