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

// 优化后的轻量级 shader - 保持视觉效果但大幅降低计算量
const shader = `
// 优化版 Stractium - 降低迭代次数和复杂度
const int NUM_SIN_REPS = 5;  // 从9降到5
const int MAX_MARCH_REPS = 80;  // 从250降到80
const float MARCH_DISTANCE_MULTIPLIER = 0.2;  // 增大步长

float localTime = 0.0;

float Hash2d(vec2 uv) {
    float f = uv.x + uv.y * 521.0;
    return fract(cos(f)*104729.0);
}

float noise2d(vec2 uv) {
    vec2 fr = fract(uv);
    vec2 fl = floor(uv);
    float h00 = Hash2d(fl);
    float h10 = Hash2d(fl + vec2(1.0, 0.0));
    float h01 = Hash2d(fl + vec2(0.0, 1.0));
    float h11 = Hash2d(fl + vec2(1.0, 1.0));
    vec2 u = fr * fr * (3.0 - 2.0 * fr);
    return mix(mix(h00, h10, u.x), mix(h01, h11, u.x), u.y);
}

float PI = 3.14159265;

vec3 saturate(vec3 a) { return clamp(a, 0.0, 1.0); }
float saturate(float a) { return clamp(a, 0.0, 1.0); }

vec3 RotateY(vec3 v, float rad) {
  float c = cos(rad);
  float s = sin(rad);
  return vec3(c * v.x - s * v.z, v.y, s * v.x + c * v.z);
}

vec3 sunCol = vec3(0.073, 0.064, 0.048);

vec3 GetSunColorSmall(vec3 rayDir, vec3 sunDir) {
    float dist = 1.0 - (dot(normalize(rayDir), sunDir) * 0.5 + 0.5);
    float sunIntensity = 0.05 / dist;
    sunIntensity += exp(-dist * 12.0) * 300.0;
    sunIntensity = min(sunIntensity, 40000.0);
    return sunCol * sunIntensity * 0.025;
}

float SinRep(float a) {
    float h = 0.0;
    float mult = 1.0;
    for (int i = 0; i < NUM_SIN_REPS; i++) {
        h += cos(a * mult) / mult;
        mult *= 2.0;
    }
    return h;
}

vec2 DistanceToObject(vec3 p) {
    p = RotateY(p, p.y * 0.4 - cos(localTime) * 0.4);
    float h = SinRep(p.x) + SinRep(p.y) + SinRep(p.z);
    float d = length(p) - 4.0 - h * (0.25 + sin(localTime) * 0.35);
    return vec2(d, h);
}

void mainImage(out vec4 fragColor, in vec2 fragCoord) {
    localTime = iTime - 1.6;
    vec2 uv = fragCoord.xy / iResolution.xy * 2.0 - 1.0;
    
    vec3 camUp = vec3(0, 1, 0);
    vec3 camLookat = vec3(0, 0, 0);
    
    float mx = iMouse.x / iResolution.x * PI * 2.0 - 0.7 + localTime * 0.123;
    float my = -iMouse.y / iResolution.y * 10.0 - sin(localTime * 0.31) * 0.5;
    vec3 camPos = vec3(cos(my) * cos(mx), sin(my), cos(my) * sin(mx)) * 9.2;
    
    vec3 camVec = normalize(camLookat - camPos);
    vec3 sideNorm = normalize(cross(camUp, camVec));
    vec3 upNorm = cross(camVec, sideNorm);
    vec3 worldPix = camPos + camVec + uv.x * sideNorm * (iResolution.x / iResolution.y) + uv.y * upNorm;
    vec3 relVec = normalize(worldPix - camPos);
    
    // 简化的球体相交测试
    float t = 0.0;
    vec3 pos;
    vec2 distAndMat;
    
    for (int i = 0; i < MAX_MARCH_REPS; i++) {
        pos = camPos + relVec * t;
        distAndMat = DistanceToObject(pos);
        if (abs(distAndMat.x) < 0.01 || t > 20.0) break;
        t += distAndMat.x * MARCH_DISTANCE_MULTIPLIER;
    }
    
    vec3 sunDir = normalize(vec3(0.93, 1.0, -1.5));
    vec3 finalColor;
    
    if (t < 20.0 && abs(distAndMat.x) < 0.5) {
        // 简化的法线计算
        vec3 eps = vec3(0.01, 0, 0);
        vec3 normal = normalize(vec3(
            distAndMat.x - DistanceToObject(pos - eps.xyy).x,
            distAndMat.x - DistanceToObject(pos - eps.yxy).x,
            distAndMat.x - DistanceToObject(pos - eps.yyx).x
        ));
        
        // 简化的光照
        float diff = saturate(dot(sunDir, normal));
        float ambient = 0.3;
        
        // 简化的纹理
        float n = noise2d(pos.xy * 4.0) + noise2d(pos.xz * 8.0);
        vec3 texColor = vec3(0.2, 0.3, 0.3) * n * 0.5;
        texColor += vec3(0.99, 0.21, 0.21) * clamp(length(pos) - 4.0, 0.0, 0.4);
        texColor += vec3(0.04, 0.8, 1.0) * saturate(length(normal) - 0.9);
        texColor = max(vec3(0.02), texColor);
        
        finalColor = texColor * (diff * sunCol * 14.0 + ambient);
        finalColor = mix(vec3(0.98), finalColor, exp(-t * 0.01));
    } else {
        finalColor = mix(vec3(1.0, 0.95, 0.85), vec3(0.2, 0.5, 0.95), pow(saturate(relVec.y), 0.7)) * 0.95;
        finalColor += GetSunColorSmall(relVec, sunDir);
    }
    
    finalColor *= saturate(1.0 - length(uv / 2.5));
    finalColor *= 1.95;
    
    fragColor = vec4(sqrt(clamp(finalColor, 0.0, 1.0)), 1.0);
}
`
</script>
