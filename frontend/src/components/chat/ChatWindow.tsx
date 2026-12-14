import { useChat } from '../../hooks/useChat';
import { Header } from '../layout/Header';
import { ConfirmationCard } from './ConfirmationCard';
import { ErrorBanner } from './ErrorBanner';
import { MessageInput } from './MessageInput';
import { MessageList } from './MessageList';

const SUGGESTIONS = [
  'How do I reset my password?',
  'What is the status of ticket TCK-1002?',
  'PDF export crashes on invoices over 50 pages. Please raise a ticket.',
];

/**
 * The screen. It owns no logic: it takes state + actions from useChat() and hands them to child
 * components as props. Data flows down (props), user actions flow up (callbacks).
 */
export function ChatWindow() {
  const chat = useChat();
  const { state } = chat;
  const busyLabel = state.phase === 'confirming' ? 'Working on your decision...' : 'The agent is thinking...';

  return (
    <div className="app">
      <Header canClear={state.messages.length > 0} onClear={() => void chat.clearConversation()} />
      <main className="chat">
        <MessageList
          messages={state.messages}
          isBusy={chat.isBusy}
          busyLabel={busyLabel}
          suggestions={SUGGESTIONS}
          onSuggestion={(text) => void chat.sendMessage(text)}
        />
        <div className="chat__footer">
          {state.error && <ErrorBanner message={state.error} onDismiss={chat.dismissError} />}
          {state.pendingAction && (
            <ConfirmationCard
              action={state.pendingAction}
              busy={chat.isBusy}
              onConfirm={() => void chat.confirmPendingAction()}
              onReject={() => void chat.rejectPendingAction()}
            />
          )}
          <MessageInput
            disabled={chat.isBusy}
            placeholder={state.pendingAction ? 'Or type a new message instead...' : 'Ask a question or describe a problem...'}
            onSend={(text) => void chat.sendMessage(text)}
          />
        </div>
      </main>
    </div>
  );
}
