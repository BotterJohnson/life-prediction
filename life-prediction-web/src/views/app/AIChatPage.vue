<script setup lang="ts">
import { ref, nextTick, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { marked } from 'marked'
import { aiApi } from '@/api/ai'
import { useUserStore } from '@/stores/user'

const { t, locale } = useI18n()
const userStore = useUserStore()

// 配置 marked
marked.setOptions({
  breaks: true,
  gfm: true
})

interface Message {
  id: string
  role: 'user' | 'assistant'
  content: string
  timestamp: Date
  streaming?: boolean
}

interface Session {
  id: string
  title: string
  messages: Message[]
  createdAt: Date
  updatedAt: Date
}

// 会话管理
const sessions = ref<Session[]>([])
const currentSessionId = ref<string>('')
const showSessionList = ref(false)

// 聊天状态
const inputText = ref('')
const loading = ref(false)
const errorMsg = ref('')
const chatContainer = ref<HTMLElement | null>(null)
const isUserScrolling = ref(false)
const autoScrollEnabled = ref(true)

// 当前正在流式输出的消息内容（单独的ref，确保响应式）
const streamingContent = ref('')
const isStreaming = ref(false)
const streamingMessageId = ref('') // 流式消息的ID

// 当前会话的消息（包含流式输出的临时消息）
const currentMessages = computed(() => {
  const session = sessions.value.find(s => s.id === currentSessionId.value)
  let messages = session?.messages || []
  
  // 如果正在流式输出，替换或添加流式消息
  if (isStreaming.value) {
    // 检查是否已经有这个ID的消息
    const existingIndex = messages.findIndex(m => m.id === streamingMessageId.value)
    if (existingIndex >= 0) {
      // 已存在，创建新数组并更新该消息
      messages = [...messages]
      messages[existingIndex] = {
        ...messages[existingIndex],
        content: streamingContent.value,
        streaming: true
      }
    } else {
      // 不存在，添加新消息
      messages = [...messages, {
        id: streamingMessageId.value,
        role: 'assistant' as const,
        content: streamingContent.value,
        timestamp: new Date(),
        streaming: true
      }]
    }
  }
  
  return messages
})

// 当前会话标题
const currentSessionTitle = computed(() => {
  const session = sessions.value.find(s => s.id === currentSessionId.value)
  return session?.title || t('aiChat.newChat')
})

// 检查是否在底部
function isAtBottom(): boolean {
  if (!chatContainer.value) return true
  const { scrollTop, scrollHeight, clientHeight } = chatContainer.value
  return scrollHeight - scrollTop - clientHeight < 100 // 距离底部100px内认为是在底部
}

// 处理滚动事件
function handleScroll() {
  if (!chatContainer.value) return
  
  // 检查用户是否在底部
  const atBottom = isAtBottom()
  autoScrollEnabled.value = atBottom
  
  // 如果不在底部，说明用户在查看历史消息
  if (!atBottom) {
    isUserScrolling.value = true
  } else {
    isUserScrolling.value = false
  }
}

// 智能滚动到底部
function scrollToBottom() {
  if (!chatContainer.value || !autoScrollEnabled.value) return
  chatContainer.value.scrollTop = chatContainer.value.scrollHeight
}

function renderMarkdown(content: string): string {
  if (!content) return ''
  return marked.parse(content) as string
}

// 快捷问题
const quickQuestions = computed(() => [
  { icon: 'favorite', text: t('aiChat.questions.cardiovascular'), color: 'text-red-500' },
  { icon: 'bedtime', text: t('aiChat.questions.sleep'), color: 'text-indigo-500' },
  { icon: 'restaurant', text: t('aiChat.questions.diet'), color: 'text-green-500' },
  { icon: 'fitness_center', text: t('aiChat.questions.fitness'), color: 'text-orange-500' }
])

// 初始化：从后端加载会话或创建新会话
async function initSessions() {
  if (!userStore.userInfo?.id) return
  
  try {
    const res = await aiApi.getSessions(String(userStore.userInfo.id))
    if (res.code === 200 && res.data) {
      sessions.value = res.data.map((s: any) => ({
        id: s.sessionId,
        title: s.title,
        messages: [], // 初始不加载消息，切换会话时懒加载
        createdAt: new Date(s.createTime),
        updatedAt: new Date(s.updateTime)
      }))
    }
  } catch (e) {
    console.error('Failed to load sessions from backend:', e)
  }
  
  if (sessions.value.length === 0) {
    createNewSession()
  } else {
    currentSessionId.value = sessions.value[0].id
    // 加载第一个会话的历史记录
    loadHistory(currentSessionId.value)
  }
}

// 懒加载历史记录
async function loadHistory(sessionId: string) {
  const session = sessions.value.find(s => s.id === sessionId)
  if (!session || session.messages.length > 0) return
  
  try {
    const res = await aiApi.getHistory(sessionId)
    if (res.code === 200 && res.data) {
      session.messages = res.data.map((m: any) => ({
        id: String(m.id),
        role: m.role,
        content: m.content,
        timestamp: new Date(m.createTime)
      }))
    }
  } catch (e) {
    console.error('Failed to load history:', e)
  }
}

// 保存会话到后端（主要是标题）
function saveSessions() {
  // 以前是存 localStorage，现在逻辑分散到具体操作中
}

// 创建新会话
function createNewSession() {
  const newSession: Session = {
    id: `session-${Date.now()}-${Math.random().toString(36).slice(2, 9)}`,
    title: t('aiChat.newChat'),
    messages: [],
    createdAt: new Date(),
    updatedAt: new Date()
  }
  sessions.value.unshift(newSession)
  currentSessionId.value = newSession.id
}

// 切换会话
async function switchSession(sessionId: string) {
  currentSessionId.value = sessionId
  showSessionList.value = false
  autoScrollEnabled.value = true
  
  // 切换时加载历史记录
  await loadHistory(sessionId)
  
  nextTick(() => scrollToBottom())
}

// 删除会话
async function deleteSession(sessionId: string) {
  try {
    const res = await aiApi.deleteSession(sessionId)
    if (res.code === 200) {
      const index = sessions.value.findIndex(s => s.id === sessionId)
      if (index === -1) return
      
      sessions.value.splice(index, 1)
      
      if (currentSessionId.value === sessionId) {
        if (sessions.value.length === 0) {
          createNewSession()
        } else {
          currentSessionId.value = sessions.value[0].id
          loadHistory(currentSessionId.value)
        }
      }
    }
  } catch (e) {
    console.error('Failed to delete session:', e)
  }
}

// 更新会话标题（根据第一条消息）
async function updateSessionTitle(sessionId: string) {
  const session = sessions.value.find(s => s.id === sessionId)
  if (!session || session.messages.length === 0) return
  
  const firstUserMessage = session.messages.find(m => m.role === 'user')
  const defaultTitles = [t('aiChat.newChat'), '新会话', '新对话', 'New Chat', 'new chat']
  if (firstUserMessage && defaultTitles.map(t=>t.toLowerCase()).includes(session.title.toLowerCase())) {
    const newTitle = firstUserMessage.content.slice(0, 20) + (firstUserMessage.content.length > 20 ? '...' : '')
    try {
      const res = await aiApi.updateSessionTitle(sessionId, newTitle)
      if (res.code === 200) {
        session.title = newTitle
      }
    } catch (e) {
      console.error('Failed to update title:', e)
    }
  }
}

// 添加消息到当前会话
function addMessage(message: Message) {
  const session = sessions.value.find(s => s.id === currentSessionId.value)
  if (!session) return
  
  session.messages.push(message)
  session.updatedAt = new Date()
  
  if (message.role === 'user') {
    updateSessionTitle(currentSessionId.value)
  }
}

// 更新最后一条消息的内容（用于流式输出）

// 发送消息（流式输出）
async function sendMessage(text?: string) {
  const messageText = text || inputText.value
  if (!messageText.trim() || loading.value) return
  
  errorMsg.value = ''
  
  // 添加用户消息
  const userMessage: Message = {
    id: `msg-${Date.now()}-${Math.random().toString(36).slice(2, 9)}`,
    role: 'user',
    content: messageText,
    timestamp: new Date()
  }
  
  addMessage(userMessage)
  const question = messageText
  inputText.value = ''
  
  // 发送新消息时，启用自动滚动
  autoScrollEnabled.value = true
  await nextTick()
  scrollToBottom()
  
  loading.value = true

  // 开始流式输出，生成固定ID
  streamingMessageId.value = `msg-${Date.now()}-${Math.random().toString(36).slice(2, 9)}`
  isStreaming.value = true
  streamingContent.value = ''

  try {
    // 使用流式API
    await aiApi.streamChat({
      sessionId: currentSessionId.value,
      question
    }, (chunk: string) => {
      // 直接更新流式内容（这是一个独立的ref，会立即触发UI更新）
      streamingContent.value += chunk
      
      // 只有在用户没有手动滚动时才自动滚动
      if (autoScrollEnabled.value) {
        nextTick(() => scrollToBottom())
      }
    })
    
    // 流式输出完成，直接保存到会话（使用相同ID，不会闪烁）
    const aiMessage: Message = {
      id: streamingMessageId.value,
      role: 'assistant',
      content: streamingContent.value,
      timestamp: new Date()
    }
    addMessage(aiMessage)
    
    // 先保存，再清空流式状态（确保新消息已经在列表中）
    saveSessions()
    await nextTick()
    
    // 清空流式状态
    isStreaming.value = false
    streamingContent.value = ''
    streamingMessageId.value = ''
  } catch (error: any) {
    // 提取更友好的错误信息
    let errorMessage = t('common.failed')
    
    if (error.message) {
      if (error.message.includes('429') || error.message.includes('频率超限') || error.message.includes('Too Many Requests')) {
        errorMessage = t('aiChat.rateLimitError')
      } else if (error.message.includes('401') || error.message.includes('Unauthorized')) {
        errorMessage = t('aiChat.authError')
      } else if (error.message.includes('500') || error.message.includes('服务')) {
        errorMessage = t('aiChat.serverError')
      } else {
        errorMessage = error.message
      }
    }
    
    errorMsg.value = errorMessage
    
    // 保存错误消息
    const aiMessage: Message = {
      id: streamingMessageId.value,
      role: 'assistant',
      content: t('aiChat.errorMessagePrefix') + errorMessage,
      timestamp: new Date()
    }
    addMessage(aiMessage)
    saveSessions()
    await nextTick()
    
    isStreaming.value = false
    streamingContent.value = ''
    streamingMessageId.value = ''
  } finally {
    loading.value = false
    // 完成后如果启用了自动滚动，滚动到底部
    if (autoScrollEnabled.value) {
      nextTick(() => scrollToBottom())
    }
  }
}

function handleKeydown(e: KeyboardEvent) {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    sendMessage()
  }
}

function handleQuickQuestion(question: string) {
  sendMessage(question)
}

const showQuickQuestions = computed(() => currentMessages.value.length === 0)

// 监听会话变化（后端已处理持久化，前端主要监听以便更新UI）
watch(currentSessionId, (newId) => {
  if (newId) {
    loadHistory(newId)
  }
})

// 初始化
initSessions()

</script>

<template>
  <div class="flex flex-col h-full min-h-0 overflow-hidden rounded-[2rem] border border-slate-100 bg-white shadow-sm dark:border-slate-800 dark:bg-slate-900">
    <!-- 顶部标题栏 - 固定 -->
    <div class="flex-shrink-0 flex items-center justify-between p-4 border-b border-slate-100 dark:border-slate-700 bg-white dark:bg-slate-800">
      <div class="flex items-center gap-4">
        <!-- 会话列表按钮 -->
        <button
          @click="showSessionList = !showSessionList"
          class="flex items-center justify-center w-10 h-10 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-700 transition-colors"
          :class="{ 'bg-slate-100 dark:bg-slate-700': showSessionList }"
        >
          <span class="material-symbols-outlined">{{ showSessionList ? 'close' : 'menu' }}</span>
        </button>
        
        <div class="flex flex-col gap-1">
          <h1 class="text-text-main dark:text-white text-lg font-bold leading-tight">
            {{ currentSessionTitle }}
          </h1>
          <p class="text-text-sub dark:text-slate-400 text-xs">
            {{ t('aiChat.subtitle') }}
          </p>
        </div>
      </div>
      
      <!-- 新建会话按钮 -->
      <button
        @click="createNewSession"
        class="flex items-center gap-2 px-4 py-2 bg-primary text-white rounded-lg hover:bg-primary/90 transition-all shadow-sm"
      >
        <span class="material-symbols-outlined text-xl">add</span>
        <span class="hidden md:inline">{{ t('aiChat.newChat') }}</span>
      </button>
    </div>
    
    <!-- 主内容区 - 占据剩余空间 -->
    <div class="flex-1 flex overflow-hidden min-h-0">
      <!-- 会话列表侧边栏 -->
      <transition name="slide">
        <div
          v-if="showSessionList"
          class="w-64 flex-shrink-0 bg-white dark:bg-slate-800 border-r border-slate-100 dark:border-slate-700 overflow-hidden flex flex-col"
        >
          <div class="p-4 border-b border-slate-100 dark:border-slate-700">
            <h2 class="text-sm font-semibold text-text-main dark:text-white flex items-center gap-2">
              <span class="material-symbols-outlined text-lg">history</span>
              {{ t('aiChat.sessionHistory') }}
            </h2>
          </div>
          
          <div class="flex-1 overflow-y-auto p-2 space-y-1">
            <div
              v-for="session in sessions"
              :key="session.id"
              class="group relative"
            >
              <button
                @click="switchSession(session.id)"
                class="w-full text-left px-3 py-2.5 rounded-lg transition-colors flex items-start gap-2"
                :class="session.id === currentSessionId 
                  ? 'bg-primary/10 text-primary' 
                  : 'hover:bg-slate-50 dark:hover:bg-slate-700 text-text-main dark:text-white'"
              >
                <span class="material-symbols-outlined text-lg flex-shrink-0 mt-0.5">chat_bubble</span>
                <div class="flex-1 min-w-0">
                  <div class="text-sm font-medium truncate">{{ session.title }}</div>
                  <div class="text-xs text-text-sub dark:text-slate-400 mt-0.5">
                    {{ session.messages.length }} {{ t('aiChat.messages') }}
                  </div>
                </div>
              </button>
              
              <!-- 删除按钮 -->
              <button
                v-if="sessions.length > 1"
                @click.stop="deleteSession(session.id)"
                class="absolute right-2 top-2.5 opacity-0 group-hover:opacity-100 transition-opacity p-1 hover:bg-red-50 dark:hover:bg-red-900/20 rounded"
              >
                <span class="material-symbols-outlined text-sm text-red-500">delete</span>
              </button>
            </div>
            
            <div v-if="sessions.length === 0" class="text-center py-8 text-text-sub dark:text-slate-400 text-sm">
              {{ t('aiChat.noSessions') }}
            </div>
          </div>
        </div>
      </transition>
      
      <!-- 聊天区域 -->
      <div class="flex-1 flex flex-col overflow-hidden min-h-0">
        <!-- 消息列表 - 可滚动 -->
        <div ref="chatContainer" @scroll="handleScroll" class="flex-1 overflow-y-auto p-6 space-y-6 min-h-0">
          <!-- 欢迎屏幕 -->
          <div v-if="showQuickQuestions" class="flex min-h-full flex-col items-center justify-center space-y-8">
            <div class="text-center space-y-4">
              <div class="w-20 h-20 mx-auto bg-gradient-to-br from-primary/20 to-purple-500/20 rounded-2xl flex items-center justify-center">
                <span class="material-symbols-outlined text-5xl text-primary">psychology</span>
              </div>
              <div>
                <h2 class="text-2xl font-bold text-text-main dark:text-white mb-2">{{ t('aiChat.assistantTitle') }}</h2>
                <p class="text-text-sub dark:text-slate-400">{{ t('aiChat.assistantSubtitle') }}</p>
              </div>
            </div>
            
            <!-- 快捷问题 -->
            <div class="w-full max-w-2xl">
              <p class="text-sm font-medium text-text-sub dark:text-slate-400 mb-3 text-center">{{ t('aiChat.quickStart') }}</p>
              <div class="grid grid-cols-1 md:grid-cols-2 gap-3">
                <button
                  v-for="(q, index) in quickQuestions"
                  :key="index"
                  @click="handleQuickQuestion(q.text)"
                  class="flex items-center gap-3 p-4 rounded-xl border border-slate-200 dark:border-slate-700 hover:border-primary hover:bg-primary/5 dark:hover:bg-primary/10 transition-all text-left group animate-fade-up"
                  :style="{ animationDelay: (index * 80) + 'ms' }"
                >
                  <span class="material-symbols-outlined text-2xl" :class="q.color">{{ q.icon }}</span>
                  <span class="text-sm font-medium text-text-main dark:text-white group-hover:text-primary transition-colors">{{ q.text }}</span>
                </button>
              </div>
            </div>
          </div>
          
          <!-- 消息列表 -->
          <div 
            v-for="(msg, index) in currentMessages" 
            :key="msg.id"
            class="flex animate-fade-up"
            :class="msg.role === 'user' ? 'justify-end' : 'justify-start'"
            :style="{ animationDelay: (index * 50) + 'ms' }"
          >
            <div 
              class="max-w-[85%] md:max-w-[75%] flex gap-3"
              :class="msg.role === 'user' ? 'flex-row-reverse' : 'flex-row'"
            >
              <!-- 头像 -->
              <template v-if="msg.role === 'user' && userStore.avatar">
                <img 
                  :src="userStore.avatar" 
                  alt="avatar"
                  class="flex-shrink-0 w-10 h-10 rounded-full object-cover"
                />
              </template>
              <div 
                v-else
                class="flex-shrink-0 w-10 h-10 rounded-full flex items-center justify-center"
                :class="msg.role === 'user' 
                  ? 'bg-primary text-white' 
                  : 'bg-gradient-to-br from-purple-500 to-pink-500 text-white'"
              >
                <span class="material-symbols-outlined text-xl">
                  {{ msg.role === 'user' ? 'person' : 'smart_toy' }}
                </span>
              </div>
              
              <!-- 消息内容 -->
              <div class="flex-1 space-y-2">
                <div 
                  class="rounded-2xl px-5 py-3 shadow-sm"
                  :class="msg.role === 'user' 
                    ? 'bg-primary text-white rounded-tr-sm' 
                    : 'bg-slate-50 dark:bg-slate-700/50 text-text-main dark:text-white rounded-tl-sm border border-slate-100 dark:border-slate-600'"
                >
                  <!-- 用户消息：纯文本 -->
                  <div v-if="msg.role === 'user'" class="whitespace-pre-wrap text-sm leading-relaxed">
                    {{ msg.content }}
                  </div>
                  <!-- AI消息：Markdown渲染 -->
                  <div 
                    v-else
                    class="markdown-body text-sm leading-relaxed"
                    v-html="renderMarkdown(msg.content)"
                  ></div>
                  <!-- 流式输出光标 -->
                  <span v-if="msg.streaming" class="inline-block w-1.5 h-4 bg-current ml-0.5 animate-pulse"></span>
                </div>
                <div 
                  class="text-xs text-text-sub dark:text-slate-400 px-2"
                  :class="msg.role === 'user' ? 'text-right' : 'text-left'"
                >
                  {{ msg.timestamp.toLocaleString(locale === 'zh-CN' ? 'zh-CN' : 'en-US', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }) }}
                </div>
              </div>
            </div>
          </div>
          
          <!-- 加载中 -->
          <div v-if="loading && currentMessages.length > 0 && !currentMessages[currentMessages.length - 1].streaming" class="flex justify-start animate-fade-up">
            <div class="flex gap-3">
              <div class="flex-shrink-0 w-10 h-10 rounded-full bg-gradient-to-br from-purple-500 to-pink-500 flex items-center justify-center text-white">
                <span class="material-symbols-outlined text-xl">smart_toy</span>
              </div>
              <div class="bg-slate-50 dark:bg-slate-700/50 rounded-2xl rounded-tl-sm px-5 py-4 border border-slate-100 dark:border-slate-600">
                <div class="flex items-center gap-2">
                  <div class="w-2 h-2 bg-primary rounded-full animate-bounce"></div>
                  <div class="w-2 h-2 bg-primary rounded-full animate-bounce" style="animation-delay: 0.15s"></div>
                  <div class="w-2 h-2 bg-primary rounded-full animate-bounce" style="animation-delay: 0.3s"></div>
                </div>
              </div>
            </div>
          </div>
        </div>
        
        <div class="flex-shrink-0 border-t border-slate-100 dark:border-slate-700 p-4 bg-white dark:bg-slate-800">
          <div v-if="errorMsg" class="mb-3 rounded-lg border border-red-200 dark:border-red-800 bg-red-50 dark:bg-red-900/20 px-4 py-3 text-sm text-red-600 dark:text-red-400">
            <div class="flex items-start gap-2">
              <span class="material-symbols-outlined text-base flex-shrink-0 mt-0.5">error</span>
              <div class="flex-1">
                <div class="font-medium mb-1">{{ t('aiChat.error') }}</div>
                <div class="text-xs leading-relaxed">{{ errorMsg }}</div>
              </div>
              <button @click="errorMsg = ''" class="flex-shrink-0 hover:bg-red-100 dark:hover:bg-red-800/30 rounded p-1 transition-colors">
                <span class="material-symbols-outlined text-sm">close</span>
              </button>
            </div>
          </div>
          <div class="flex gap-3">
            <div class="flex-1 relative">
              <textarea
                v-model="inputText"
                @keydown="handleKeydown"
                :placeholder="t('aiChat.inputPlaceholder')"
                class="w-full px-4 py-3 pr-12 rounded-xl border border-slate-200 dark:border-slate-600 bg-white dark:bg-slate-800 text-text-main dark:text-white placeholder:text-text-sub focus:outline-none focus:ring-2 focus:ring-primary/50 resize-none transition-all"
                rows="1"
                style="min-height: 48px; max-height: 120px;"
              ></textarea>
              <div class="absolute right-3 bottom-3 text-xs text-text-sub dark:text-slate-400">
                <kbd class="px-1.5 py-0.5 bg-slate-100 dark:bg-slate-700 rounded text-[10px] font-mono">Enter</kbd>
              </div>
            </div>
            <button 
              @click="() => sendMessage()"
              :disabled="!inputText.trim() || loading"
              class="flex-shrink-0 w-12 h-12 flex items-center justify-center bg-primary text-white rounded-xl hover:bg-primary/90 transition-all duration-300 hover:shadow-lg disabled:opacity-50 disabled:cursor-not-allowed disabled:hover:shadow-none self-end"
            >
              <span class="material-symbols-outlined">send</span>
            </button>
          </div>
          <p class="text-xs text-text-sub dark:text-slate-400 mt-2 flex items-center gap-1">
            <span class="material-symbols-outlined text-sm">info</span>
            {{ t('aiChat.sendTip') }}
          </p>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
/* Fade up animation */
@keyframes fadeUp {
  0% {
    opacity: 0;
    transform: translateY(30px);
  }
  100% {
    opacity: 1;
    transform: translateY(0);
  }
}

.animate-fade-up {
  animation: fadeUp 0.7s ease-out both;
}

/* Slide animation for sidebar */
.slide-enter-active,
.slide-leave-active {
  transition: all 0.3s ease;
}

.slide-enter-from {
  opacity: 0;
  transform: translateX(-20px);
}

.slide-leave-to {
  opacity: 0;
  transform: translateX(-20px);
}

/* Textarea auto-resize */
textarea {
  field-sizing: content;
}

/* Scrollbar styling */
.overflow-y-auto::-webkit-scrollbar {
  width: 6px;
}

.overflow-y-auto::-webkit-scrollbar-track {
  background: transparent;
}

.overflow-y-auto::-webkit-scrollbar-thumb {
  background: #cbd5e1;
  border-radius: 3px;
}

.dark .overflow-y-auto::-webkit-scrollbar-thumb {
  background: #475569;
}

.overflow-y-auto::-webkit-scrollbar-thumb:hover {
  background: #94a3b8;
}

.dark .overflow-y-auto::-webkit-scrollbar-thumb:hover {
  background: #64748b;
}

/* Markdown样式 */
.markdown-body {
  color: inherit;
  font-size: inherit;
  line-height: inherit;
}

.markdown-body :deep(h1),
.markdown-body :deep(h2),
.markdown-body :deep(h3),
.markdown-body :deep(h4),
.markdown-body :deep(h5),
.markdown-body :deep(h6) {
  margin-top: 1em;
  margin-bottom: 0.5em;
  font-weight: 600;
  line-height: 1.25;
}

.markdown-body :deep(h1) { font-size: 1.5em; }
.markdown-body :deep(h2) { font-size: 1.3em; }
.markdown-body :deep(h3) { font-size: 1.15em; }

.markdown-body :deep(p) {
  margin-top: 0;
  margin-bottom: 0.75em;
}

.markdown-body :deep(ul),
.markdown-body :deep(ol) {
  margin-top: 0;
  margin-bottom: 0.75em;
  padding-left: 1.5em;
}

.markdown-body :deep(li) {
  margin-bottom: 0.25em;
}

.markdown-body :deep(code) {
  padding: 0.2em 0.4em;
  margin: 0;
  font-size: 85%;
  background-color: rgba(175, 184, 193, 0.2);
  border-radius: 3px;
  font-family: ui-monospace, SFMono-Regular, 'SF Mono', Menlo, Consolas, 'Liberation Mono', monospace;
}

.dark .markdown-body :deep(code) {
  background-color: rgba(110, 118, 129, 0.4);
}

.markdown-body :deep(pre) {
  padding: 1em;
  overflow: auto;
  font-size: 85%;
  line-height: 1.45;
  background-color: #f6f8fa;
  border-radius: 6px;
  margin-bottom: 0.75em;
}

.dark .markdown-body :deep(pre) {
  background-color: #161b22;
}

.markdown-body :deep(pre code) {
  padding: 0;
  background-color: transparent;
  border-radius: 0;
}

.markdown-body :deep(blockquote) {
  padding: 0 1em;
  color: #57606a;
  border-left: 0.25em solid #d0d7de;
  margin-bottom: 0.75em;
}

.dark .markdown-body :deep(blockquote) {
  color: #8b949e;
  border-left-color: #3b434b;
}

.markdown-body :deep(a) {
  color: #0969da;
  text-decoration: none;
}

.dark .markdown-body :deep(a) {
  color: #58a6ff;
}

.markdown-body :deep(a:hover) {
  text-decoration: underline;
}

.markdown-body :deep(strong) {
  font-weight: 600;
}

.markdown-body :deep(em) {
  font-style: italic;
}

.markdown-body :deep(table) {
  border-collapse: collapse;
  width: 100%;
  margin-bottom: 0.75em;
}

.markdown-body :deep(table th),
.markdown-body :deep(table td) {
  padding: 6px 13px;
  border: 1px solid #d0d7de;
}

.dark .markdown-body :deep(table th),
.dark .markdown-body :deep(table td) {
  border-color: #3b434b;
}

.markdown-body :deep(table th) {
  font-weight: 600;
  background-color: #f6f8fa;
}

.dark .markdown-body :deep(table th) {
  background-color: #161b22;
}

.markdown-body :deep(hr) {
  height: 0.25em;
  padding: 0;
  margin: 1.5em 0;
  background-color: #d0d7de;
  border: 0;
}

.dark .markdown-body :deep(hr) {
  background-color: #3b434b;
}
</style>
