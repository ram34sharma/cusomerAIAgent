import type { ReactNode } from 'react';
import type { ChatMessage } from '../../types/chat';
import { ToolExecutionList } from './ToolExecutionList';

interface MessageBubbleProps {
  message: ChatMessage;
}

/**
 * Turns "**bold**" into <strong> WITHOUT dangerouslySetInnerHTML. LLM output is untrusted text:
 * rendering it as HTML would allow script injection (XSS). React escapes plain strings automatically.
 */
export function formatText(text: string): ReactNode[] {
  return text.split(/(\*\*[^*]+\*\*)/g).map((part, i) =>
    part.startsWith('**') && part.endsWith('**') && part.length > 4 ? (
      <strong key={i}>{part.slice(2, -2)}</strong>
    ) : (
      part
    ),
  );
}

const TIME_FORMAT = new Intl.DateTimeFormat(undefined, { hour: '2-digit', minute: '2-digit' });

export function MessageBubble({ message }: MessageBubbleProps) {
  if (message.role === 'event') {
    return <div className="event-line">{message.text}</div>;
  }
  const isUser = message.role === 'user';
  return (
    <article className={`message message--${message.role}`} aria-label={isUser ? 'You' : 'Agent'}>
      {!isUser && message.toolExecutions && message.toolExecutions.length > 0 && (
        <ToolExecutionList executions={message.toolExecutions} />
      )}
      <div className={`bubble bubble--${message.role}${message.agentStatus === 'FAILED' ? ' bubble--failed' : ''}`}>
        <p className="bubble__text">{formatText(message.text)}</p>
      </div>
      <time className="message__time" dateTime={message.createdAt.toISOString()}>
        {isUser ? 'You' : 'Agent'} · {TIME_FORMAT.format(message.createdAt)}
      </time>
    </article>
  );
}
