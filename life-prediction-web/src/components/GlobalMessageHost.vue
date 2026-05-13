<script setup lang="ts">
import { messageState, removeMessage, type MessageType } from '@/utils/message'

function getIcon(type: MessageType) {
  switch (type) {
    case 'success':
      return 'check_circle'
    case 'error':
      return 'error'
    case 'warning':
      return 'warning'
    default:
      return 'info'
  }
}

function getClassName(type: MessageType) {
  switch (type) {
    case 'success':
      return 'border-emerald-200 bg-emerald-50 text-emerald-700 dark:border-emerald-900/60 dark:bg-emerald-950/70 dark:text-emerald-300'
    case 'error':
      return 'border-red-200 bg-red-50 text-red-700 dark:border-red-900/60 dark:bg-red-950/70 dark:text-red-300'
    case 'warning':
      return 'border-amber-200 bg-amber-50 text-amber-800 dark:border-amber-900/60 dark:bg-amber-950/70 dark:text-amber-200'
    default:
      return 'border-blue-200 bg-blue-50 text-blue-700 dark:border-blue-900/60 dark:bg-blue-950/70 dark:text-blue-300'
  }
}
</script>

<template>
  <div class="pointer-events-none fixed left-1/2 top-4 z-[10000] flex w-full max-w-2xl -translate-x-1/2 flex-col gap-3 px-4">
    <TransitionGroup name="message">
      <div
        v-for="message in messageState.messages"
        :key="message.id"
        class="pointer-events-auto mx-auto flex w-full items-start gap-3 rounded-xl border px-4 py-3 shadow-lg backdrop-blur"
        :class="getClassName(message.type)"
      >
        <span class="material-symbols-outlined text-xl">
          {{ getIcon(message.type) }}
        </span>

        <div class="min-w-0 flex-1 break-words text-sm font-medium">
          {{ message.text }}
        </div>

        <button
          type="button"
          class="rounded-md p-1 opacity-70 transition-opacity hover:opacity-100"
          @click="removeMessage(message.id)"
        >
          <span class="material-symbols-outlined text-lg">close</span>
        </button>
      </div>
    </TransitionGroup>
  </div>
</template>

<style scoped>
.message-enter-active,
.message-leave-active {
  transition: all 0.22s ease;
}

.message-enter-from,
.message-leave-to {
  opacity: 0;
  transform: translateY(-12px) scale(0.98);
}
</style>
