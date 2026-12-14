import { useEffect, useRef } from 'react';
import type { ChatMessage } from '../../types/chat';
import { LoadingIndicator } from './LoadingIndicator';
import { MessageBubble } from './MessageBubble';

interface MessageListProps {
  messages: ChatMessage[];
  isBusy: boolean;
  busyLabel: string;
  suggestions: string[];
  onSuggestion: (text: string) => void;
}

export function MessageList({ messages, isBusy, busyLabel, suggestions, onSuggestion }: MessageListProps) {
  const bottomRef = useRef<HTMLDivElement>(null);

  // After every new message, scroll to the bottom. useEffect = "run this after rendering".
  useEffect(() => {
    bottomRef.current?.scrollIntoView?.({ behavior: 'smooth', block: 'end' });
  }, [messages.length, isBusy]);

  return (
    <section className="message-list" aria-label="Conversation" aria-live="polite">
      {messages.length === 0 && (
        <div className="empty-state">
          <h2>How can I help you today?</h2>
          <p>Try one of these:</p>
          <div className="empty-state__suggestions">
            {suggestions.map((s) => (
              <button key={s} type="button" className="chip" onClick={() => onSuggestion(s)} disabled={isBusy}>
                {s}
              </button>
            ))}
          </div>
        </div>
      )}
      {messages.map((m) => (
        <MessageBubble key={m.id} message={m} />
      ))}
      {isBusy && <LoadingIndicator label={busyLabel} />}
      <div ref={bottomRef} />
    </section>
  );
}
