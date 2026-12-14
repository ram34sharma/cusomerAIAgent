import { useCallback, useEffect, useReducer, useRef } from 'react';
import { agentApi } from '../api/agentApi';
import { ApiError, isAbortError } from '../api/httpClient';
import type { ChatResponse, PendingAction } from '../types/agent';
import type { ChatMessage, ChatRole } from '../types/chat';

/**
 * ALL chat state and logic lives here; components only render and call these functions.
 * J2EE comparison: this hook is the controller + the session-scoped form bean of the chat screen.
 */

export type ChatPhase = 'idle' | 'sending' | 'confirming';

export interface ChatState {
  conversationId: string | null;
  messages: ChatMessage[];
  phase: ChatPhase;
  error: string | null;
  pendingAction: PendingAction | null;
}

type ChatEvent =
  | { type: 'requestStarted'; phase: Exclude<ChatPhase, 'idle'>; message?: ChatMessage }
  | { type: 'responseReceived'; response: ChatResponse }
  | { type: 'requestFailed'; error: string; resetConversation: boolean }
  | { type: 'requestCancelled' }
  | { type: 'errorDismissed' }
  | { type: 'cleared' };

export const initialChatState: ChatState = {
  conversationId: null,
  messages: [],
  phase: 'idle',
  error: null,
  pendingAction: null,
};

let idCounter = 0;
function newMessage(role: ChatRole, text: string): ChatMessage {
  idCounter += 1;
  return { id: `${Date.now()}-${idCounter}`, role, text, createdAt: new Date() };
}

/**
 * A reducer is a pure function (oldState, event) -> newState. All state changes are listed in one place,
 * which makes them easy to read and to unit test - like a small state machine.
 */
export function chatReducer(state: ChatState, event: ChatEvent): ChatState {
  switch (event.type) {
    case 'requestStarted':
      return {
        ...state,
        phase: event.phase,
        error: null,
        messages: event.message ? [...state.messages, event.message] : state.messages,
      };
    case 'responseReceived': {
      const r = event.response;
      const reply: ChatMessage = {
        ...newMessage('assistant', r.reply),
        toolExecutions: r.toolExecutions,
        agentStatus: r.status,
      };
      return {
        ...state,
        phase: 'idle',
        conversationId: r.conversationId,
        messages: [...state.messages, reply],
        pendingAction: r.status === 'AWAITING_CONFIRMATION' ? r.pendingAction : null,
      };
    }
    case 'requestFailed':
      return {
        ...state,
        phase: 'idle',
        error: event.error,
        conversationId: event.resetConversation ? null : state.conversationId,
        pendingAction: event.resetConversation ? null : state.pendingAction,
      };
    case 'requestCancelled':
      return { ...state, phase: 'idle' };
    case 'errorDismissed':
      return { ...state, error: null };
    case 'cleared':
      return initialChatState;
  }
}

function describeError(error: unknown): { message: string; resetConversation: boolean } {
  if (error instanceof ApiError) {
    // 404 on our conversation: the backend lost it (e.g. it restarted - H2 is in-memory). Start fresh.
    if (error.status === 404) {
      return { message: 'This conversation has expired. Please send your message again.', resetConversation: true };
    }
    if (error.status === 409) {
      return { message: 'That action was already handled.', resetConversation: false };
    }
    const detail = error.details.length > 0 ? ` (${error.details.join('; ')})` : '';
    return { message: `${error.message}${detail}`, resetConversation: false };
  }
  return { message: 'Something went wrong. Please try again.', resetConversation: false };
}

export interface UseChatResult {
  state: ChatState;
  isBusy: boolean;
  sendMessage: (text: string) => Promise<void>;
  confirmPendingAction: () => Promise<void>;
  rejectPendingAction: () => Promise<void>;
  clearConversation: () => Promise<void>;
  dismissError: () => void;
}

export function useChat(): UseChatResult {
  const [state, dispatch] = useReducer(chatReducer, initialChatState);
  // useRef = a mutable field that survives re-renders without causing one (like an instance variable).
  const inFlight = useRef<AbortController | null>(null);

  // Cancel any running request when the component disappears.
  useEffect(() => () => inFlight.current?.abort(), []);

  const run = useCallback(
    async (phase: Exclude<ChatPhase, 'idle'>, call: (signal: AbortSignal) => Promise<ChatResponse>,
           message?: ChatMessage) => {
      const controller = new AbortController();
      inFlight.current = controller;
      dispatch(message ? { type: 'requestStarted', phase, message } : { type: 'requestStarted', phase });
      try {
        const response = await call(controller.signal);
        dispatch({ type: 'responseReceived', response });
      } catch (error) {
        if (isAbortError(error)) {
          dispatch({ type: 'requestCancelled' });
          return;
        }
        const { message: text, resetConversation } = describeError(error);
        dispatch({ type: 'requestFailed', error: text, resetConversation });
      } finally {
        if (inFlight.current === controller) {
          inFlight.current = null;
        }
      }
    },
    [],
  );

  const sendMessage = useCallback(
    async (text: string) => {
      const trimmed = text.trim();
      if (!trimmed || state.phase !== 'idle') {
        return;
      }
      const conversationId = state.conversationId;
      await run('sending', (signal) => agentApi.sendMessage({ conversationId, message: trimmed }, signal),
        newMessage('user', trimmed));
    },
    [run, state.conversationId, state.phase],
  );

  const confirmPendingAction = useCallback(async () => {
    const action = state.pendingAction;
    if (!action || state.phase !== 'idle') {
      return;
    }
    await run('confirming', (signal) => agentApi.confirmAction(action.actionId, signal),
      newMessage('event', `You approved: ${action.summary}`));
  }, [run, state.pendingAction, state.phase]);

  const rejectPendingAction = useCallback(async () => {
    const action = state.pendingAction;
    if (!action || state.phase !== 'idle') {
      return;
    }
    await run('confirming', (signal) => agentApi.rejectAction(action.actionId, signal),
      newMessage('event', `You cancelled: ${action.summary}`));
  }, [run, state.pendingAction, state.phase]);

  const clearConversation = useCallback(async () => {
    inFlight.current?.abort();
    const conversationId = state.conversationId;
    dispatch({ type: 'cleared' });
    if (conversationId) {
      try {
        await agentApi.clearConversation(conversationId);
      } catch {
        // Best effort: the UI is already cleared; a 404 just means the server forgot it already.
      }
    }
  }, [state.conversationId]);

  const dismissError = useCallback(() => dispatch({ type: 'errorDismissed' }), []);

  return {
    state,
    isBusy: state.phase !== 'idle',
    sendMessage,
    confirmPendingAction,
    rejectPendingAction,
    clearConversation,
    dismissError,
  };
}
