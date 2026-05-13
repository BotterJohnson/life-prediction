<template>
  <div class="aurora-container">
    <div class="aurora-bg" />
    <div class="aurora-layer aurora-1" />
    <div class="aurora-layer aurora-2" />
    <div class="aurora-layer aurora-3" />
    <div class="aurora-layer aurora-4" />
    <div class="stars" />
    <div class="overlay" />
  </div>
</template>

<script setup lang="ts">
</script>

<style scoped>
.aurora-container {
  position: absolute;
  inset: 0;
  overflow: hidden;
}

.aurora-bg {
  position: absolute;
  inset: 0;
  background: linear-gradient(135deg, #0c1445 0%, #1a1a4e 25%, #0d2137 50%, #0a1628 75%, #050d18 100%);
}

.stars {
  position: absolute;
  inset: 0;
  background-image: 
    radial-gradient(2px 2px at 20px 30px, white, transparent),
    radial-gradient(2px 2px at 40px 70px, rgba(255,255,255,0.8), transparent),
    radial-gradient(1px 1px at 90px 40px, white, transparent),
    radial-gradient(2px 2px at 160px 120px, rgba(255,255,255,0.9), transparent),
    radial-gradient(1px 1px at 230px 80px, white, transparent),
    radial-gradient(2px 2px at 300px 150px, rgba(255,255,255,0.7), transparent),
    radial-gradient(1px 1px at 350px 200px, white, transparent),
    radial-gradient(2px 2px at 420px 50px, rgba(255,255,255,0.8), transparent),
    radial-gradient(1px 1px at 500px 180px, white, transparent),
    radial-gradient(2px 2px at 580px 90px, rgba(255,255,255,0.9), transparent),
    radial-gradient(1px 1px at 650px 250px, white, transparent),
    radial-gradient(2px 2px at 720px 130px, rgba(255,255,255,0.7), transparent),
    radial-gradient(1px 1px at 800px 60px, white, transparent),
    radial-gradient(2px 2px at 880px 220px, rgba(255,255,255,0.8), transparent),
    radial-gradient(1px 1px at 950px 170px, white, transparent);
  background-size: 1000px 300px;
  animation: twinkle 8s ease-in-out infinite;
  opacity: 0.6;
}

@keyframes twinkle {
  0%, 100% { opacity: 0.6; }
  50% { opacity: 0.8; }
}

.aurora-layer {
  position: absolute;
  width: 200%;
  height: 200%;
  top: -50%;
  left: -50%;
  opacity: 0.5;
  mix-blend-mode: screen;
  filter: blur(60px);
  will-change: transform;
}

.aurora-1 {
  background: radial-gradient(ellipse 80% 50% at 50% 50%, 
    rgba(120, 119, 198, 0.5) 0%, 
    rgba(74, 222, 128, 0.3) 25%,
    transparent 70%);
  animation: aurora-move-1 15s ease-in-out infinite;
}

.aurora-2 {
  background: radial-gradient(ellipse 60% 40% at 60% 40%, 
    rgba(56, 189, 248, 0.4) 0%, 
    rgba(167, 139, 250, 0.3) 30%,
    transparent 60%);
  animation: aurora-move-2 18s ease-in-out infinite;
}

.aurora-3 {
  background: radial-gradient(ellipse 70% 60% at 40% 60%, 
    rgba(34, 211, 238, 0.3) 0%, 
    rgba(192, 132, 252, 0.2) 35%,
    transparent 65%);
  animation: aurora-move-3 20s ease-in-out infinite;
}

.aurora-4 {
  background: radial-gradient(ellipse 50% 30% at 70% 30%, 
    rgba(129, 140, 248, 0.4) 0%, 
    rgba(52, 211, 153, 0.2) 40%,
    transparent 70%);
  animation: aurora-move-4 12s ease-in-out infinite;
}

@keyframes aurora-move-1 {
  0%, 100% { transform: translate(0%, 0%) rotate(0deg) scale(1); }
  25% { transform: translate(5%, -5%) rotate(5deg) scale(1.05); }
  50% { transform: translate(-3%, 3%) rotate(-3deg) scale(0.95); }
  75% { transform: translate(-5%, -3%) rotate(3deg) scale(1.02); }
}

@keyframes aurora-move-2 {
  0%, 100% { transform: translate(0%, 0%) rotate(0deg) scale(1); }
  33% { transform: translate(-8%, 5%) rotate(-5deg) scale(1.1); }
  66% { transform: translate(5%, -8%) rotate(8deg) scale(0.9); }
}

@keyframes aurora-move-3 {
  0%, 100% { transform: translate(0%, 0%) rotate(0deg) scale(1); }
  20% { transform: translate(10%, 5%) rotate(10deg) scale(1.05); }
  40% { transform: translate(-5%, 10%) rotate(-5deg) scale(0.95); }
  60% { transform: translate(-10%, -5%) rotate(-10deg) scale(1.1); }
  80% { transform: translate(5%, -10%) rotate(5deg) scale(0.9); }
}

@keyframes aurora-move-4 {
  0%, 100% { transform: translate(0%, 0%) rotate(0deg); }
  50% { transform: translate(-15%, 10%) rotate(-15deg); }
}

.overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(to bottom, 
    transparent 0%, 
    rgba(255, 255, 255, 0.02) 50%,
    rgba(255, 255, 255, 0.05) 100%);
}
</style>
