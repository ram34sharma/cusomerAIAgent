import { describe, expect, it } from 'vitest';
import { chatReducer, initialChatState } from './useChat';

describe('chatReducer', () => {
  it('a 404 error resets the conversation so the next message starts a new one', () => {
    const state = { ...initialChatState, conversationId: 'abc', phase: 'sending' as const };
    const next = chatReducer(state, { type: 'requestFailed', error: 'expired', resetConversation: true });
    expect(next.conversationId).toBeNull();
    expect(next.phase).toBe('idle');
    expect(next.error).toBe('expired');
  });

  it('keeps the pending action only while the agent awaits confirmation', () => {
    const awaiting = chatReducer(initialChatState, {
      type: 'responseReceived',
      response: {
        conversationId: 'c', status: 'AWAITING_CONFIRMATION', reply: 'Review', toolExecutions: [],
        pendingAction: { actionId: 'PA-1', toolName: 't', summary: 's', details: {} },
      },
    });
    expect(awaiting.pendingAction?.actionId).toBe('PA-1');

    const done = chatReducer(awaiting, {
      type: 'responseReceived',
      response: { conversationId: 'c', status: 'COMPLETED', reply: 'Done', toolExecutions: [], pendingAction: null },
    });
    expect(done.pendingAction).toBeNull();
    expect(done.messages).toHaveLength(2);
  });
});
