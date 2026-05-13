import { reactive } from 'vue'

export type MessageType = 'success' | 'error' | 'warning' | 'info'

export interface MessageItem {
  id: number
  type: MessageType
  text: string
  duration: number
}

const MESSAGE_SHOWN_FLAG = '__globalMessageShown'

export const messageState = reactive({
  messages: [] as MessageItem[]
})

const timerMap = new Map<number, ReturnType<typeof setTimeout>>()
let seed = 0

function createMessage(text: string, type: MessageType, duration = 3000) {
  const content = text?.trim()
  if (!content) {
    return 0
  }

  const id = ++seed
  messageState.messages.push({
    id,
    type,
    text: content,
    duration
  })

  const timer = setTimeout(() => {
    removeMessage(id)
  }, duration)

  timerMap.set(id, timer)
  return id
}

export function removeMessage(id: number) {
  const index = messageState.messages.findIndex(item => item.id === id)
  if (index >= 0) {
    messageState.messages.splice(index, 1)
  }

  const timer = timerMap.get(id)
  if (timer) {
    clearTimeout(timer)
    timerMap.delete(id)
  }
}

export function showMessage(text: string, type: MessageType = 'info', duration = 3000) {
  return createMessage(text, type, duration)
}

export function showSuccess(text: string, duration = 2600) {
  return showMessage(text, 'success', duration)
}

export function showError(text: string, duration = 3200) {
  return showMessage(text, 'error', duration)
}

export function showWarning(text: string, duration = 3000) {
  return showMessage(text, 'warning', duration)
}

export function showInfo(text: string, duration = 2800) {
  return showMessage(text, 'info', duration)
}

export function markMessageShown(error: unknown) {
  if (error && typeof error === 'object') {
    ;(error as Record<string, unknown>)[MESSAGE_SHOWN_FLAG] = true
  }
}

export function hasMessageShown(error: unknown) {
  return Boolean(
    error &&
    typeof error === 'object' &&
    (error as Record<string, unknown>)[MESSAGE_SHOWN_FLAG]
  )
}

export function extractErrorMessage(error: unknown, fallback = '操作失败，请稍后重试') {
  const target = error as {
    message?: string
    response?: {
      data?: {
        message?: string
      }
    }
  }

  return target?.response?.data?.message || target?.message || fallback
}

export function showRequestError(error: unknown, fallback = '操作失败，请稍后重试') {
  if (hasMessageShown(error)) {
    return
  }

  showError(extractErrorMessage(error, fallback))
  markMessageShown(error)
}
