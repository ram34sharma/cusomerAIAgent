import { useState, type FormEvent, type KeyboardEvent } from 'react';

export const MAX_MESSAGE_LENGTH = 2000; // same limit as @Size(max = 2000) on ChatRequest.java

interface MessageInputProps {
  disabled: boolean;
  placeholder: string;
  onSend: (text: string) => void;
}

/** A "controlled" input: React state holds the text, the textarea just displays it. */
export function MessageInput({ disabled, placeholder, onSend }: MessageInputProps) {
  const [text, setText] = useState('');
  const canSend = !disabled && text.trim().length > 0;

  const submit = () => {
    if (!canSend) {
      return;
    }
    onSend(text.trim());
    setText('');
  };

  const handleSubmit = (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault(); // stop the browser's classic full-page form POST
    submit();
  };

  // Enter sends, Shift+Enter adds a new line.
  const handleKeyDown = (e: KeyboardEvent<HTMLTextAreaElement>) => {
    if (e.key === 'Enter' && !e.shiftKey && !e.nativeEvent.isComposing) {
      e.preventDefault();
      submit();
    }
  };

  return (
    <form className="message-input" onSubmit={handleSubmit}>
      <textarea
        className="message-input__field"
        aria-label="Message"
        value={text}
        onChange={(e) => setText(e.target.value)}
        onKeyDown={handleKeyDown}
        placeholder={placeholder}
        maxLength={MAX_MESSAGE_LENGTH}
        rows={2}
      />
      <div className="message-input__side">
        <span className="message-input__count">{text.length}/{MAX_MESSAGE_LENGTH}</span>
        <button type="submit" className="button button--primary" disabled={!canSend}>
          Send
        </button>
      </div>
    </form>
  );
}
