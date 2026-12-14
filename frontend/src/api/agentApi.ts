import { request, type RequestOptions } from './httpClient';
import type { ChatRequest, ChatResponse } from '../types/agent';

/**
 * One function per backend endpoint - the Business Delegate of the frontend.
 * Components never call fetch() directly.
 */
export const agentApi = {
  sendMessage(body: ChatRequest, signal?: AbortSignal): Promise<ChatResponse> {
    return request<ChatResponse>('/api/agent/chat', options('POST', body, signal));
  },

  confirmAction(actionId: string, signal?: AbortSignal): Promise<ChatResponse> {
    return request<ChatResponse>(`/api/agent/actions/${encodeURIComponent(actionId)}/confirm`,
      options('POST', undefined, signal));
  },

  rejectAction(actionId: string, signal?: AbortSignal): Promise<ChatResponse> {
    return request<ChatResponse>(`/api/agent/actions/${encodeURIComponent(actionId)}/reject`,
      options('POST', undefined, signal));
  },

  clearConversation(conversationId: string): Promise<void> {
    return request<void>(`/api/agent/conversations/${encodeURIComponent(conversationId)}`, options('DELETE'));
  },
};

// With exactOptionalPropertyTypes, optional fields are only set when we really have a value.
function options(method: NonNullable<RequestOptions['method']>, body?: unknown, signal?: AbortSignal): RequestOptions {
  const result: RequestOptions = { method };
  if (body !== undefined) {
    result.body = body;
  }
  if (signal) {
    result.signal = signal;
  }
  return result;
}
