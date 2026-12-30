import { ApiError, request, showError, streamRequest } from './request.ts'
import type { AssistantConversation, AssistantEvent, AssistantMessagePage, AssistantMessageRequest, AssistantMessageResponse, AssistantStreamEvent } from '@/types/api/assistant'
import type { PageQuery, PageResult } from '@/types/api/common'

export const sendAssistantMessage = (body: AssistantMessageRequest) => request<AssistantMessageResponse>('/assistant/messages', {
  method: 'POST', data: body, loading: false, timeout: 32000, timeoutMessage: '助手回复超时，请稍后再试',
})
export const clearAssistantConversation = (conversationId: string) => request<null>(`/assistant/conversations/${encodeURIComponent(conversationId)}`, { method: 'DELETE' })
export const sendAssistantEvent = (body: AssistantEvent) => request<null>('/assistant/events', { method: 'POST', data: body, loading: false, errorFeedback: 'silent' })

export const getAssistantConversations = (query: PageQuery = {}) => request<PageResult<AssistantConversation>>('/assistant/conversations', { query, loading: false })
export const getAssistantMessages = (conversationId: string, query: PageQuery = {}) => request<AssistantMessagePage>(`/assistant/conversations/${encodeURIComponent(conversationId)}/messages`, { query, loading: false })

export function streamAssistantMessage(body: AssistantMessageRequest, onEvent: (event: AssistantStreamEvent) => void) {
  let completed = false
  const task = streamRequest('/assistant/messages/stream', {
    method: 'POST', data: body, timeout: 32000, timeoutMessage: '助手回复超时，请稍后再试',
    onEvent({ event, data }) {
      const value = JSON.parse(data)
      if (event === 'error') throw new ApiError(503, value.code, value.message)
      if (event === 'done') completed = true
      if (event === 'start' || event === 'status' || event === 'delta' || event === 'done') onEvent({ event, data: value } as AssistantStreamEvent)
    },
  })
  return { abort: task.abort, promise: task.promise.then(() => {
    if (!completed) {
      const error = new ApiError(0, 'STREAM_INTERRUPTED', '回复已中断，请重新发送')
      showError(error)
      throw error
    }
  }) }
}
