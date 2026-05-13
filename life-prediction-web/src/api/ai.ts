import { http } from '@/utils/request'
import { useUserStore } from '@/stores/user'

export interface AiChatParams {
  sessionId: string
  question: string
  userId?: string
  lang?: string
}

export interface AiInsightParams {
  question: string
  userId?: string
  lang?: string
}

export const aiApi = {
  singleChat(params: AiChatParams) {
    return http.get<string>('/ai/zhipu/singleChat', { params })
  },

  insight(params: AiInsightParams) {
    return http.get<string>('/ai/zhipu/insight', { params })
  },
  
  // 流式聊天
  async streamChat(params: AiChatParams, onChunk: (chunk: string) => void) {
    const userStore = useUserStore()
    const token = userStore.token || ''
    const userId = params.userId || userStore.userInfo?.id || ''
    const lang = params.lang || localStorage.getItem('locale') || 'zh-CN'
    const url = `/api/ai/zhipu/streamChat?sessionId=${encodeURIComponent(params.sessionId)}&question=${encodeURIComponent(params.question)}&userId=${encodeURIComponent(String(userId))}&lang=${encodeURIComponent(lang)}`
    
    const response = await fetch(url, {
      method: 'GET',
      headers: {
        'Accept': 'text/event-stream',
        'satoken': token ? `Botter ${token}` : ''
      }
    })
    
    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`)
    }
    
    const reader = response.body?.getReader()
    const decoder = new TextDecoder()
    
    if (!reader) {
      throw new Error('Response body is null')
    }
    
    let buffer = '' // 缓冲区，用于处理跨chunk的数据
    
    try {
      while (true) {
        const { done, value } = await reader.read()
        if (done) break
        
        buffer += decoder.decode(value, { stream: true })
        
        // SSE 规范定义每个事件以 \n\n 分隔
        let part: string[] = buffer.split('\n\n')
        buffer = part.pop() || ''
        
        for (const item of part) {
          if (!item.trim()) continue;
          
          const lines = item.split('\n')
          let eventData = ''
          for (const line of lines) {
            if (line.startsWith('data:')) {
              // SSE 规范：剥离 data: 前缀及其紧跟的一个可选空格
              const value = line.replace(/^data:\s?/, '')
              eventData += (eventData ? '\n' : '') + value
            }
          }
          
          if (eventData) {
            try {
              const parsed = JSON.parse(eventData)
              if (parsed.type === 'error') {
                throw new Error(parsed.content)
              }
              if (parsed.type === 'chat' && parsed.content) {
                onChunk(parsed.content)
              }
              if (parsed.type === 'done') {
                return
              }
            } catch (e) {
              if (eventData.startsWith('[ERROR]')) { // 兼容旧错格式
                throw new Error(eventData.slice(7))
              }
              if (eventData === '[DONE]') { // 兼容旧完成格式
                return
              }
            }
          }

        }
      }
      
      // 处理缓冲区中剩余的数据
      if (buffer.trim() && buffer.startsWith('data:')) {
        const content = buffer.slice(5)
        if (content && content !== '[DONE]') {
          if (content.startsWith('[ERROR]')) {
            throw new Error(content.slice(7))
          }
          onChunk(content)
        }
      }
    } finally {
      reader.releaseLock()
    }
  },

  getSessions(userId: string) {
    return http.get<any[]>('/ai/zhipu/sessions', { params: { userId } })
  },

  getHistory(sessionId: string) {
    return http.get<any[]>('/ai/zhipu/history', { params: { sessionId } })
  },

  deleteSession(sessionId: string) {
    return http.delete<boolean>('/ai/zhipu/session', { params: { sessionId } })
  },

  updateSessionTitle(sessionId: string, title: string) {
    return http.put<boolean>('/ai/zhipu/session/title', null, { params: { sessionId, title } })
  }
}
