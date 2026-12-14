import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { MessageInput } from './MessageInput';

describe('MessageInput', () => {
  it('sends on Enter and clears the field', async () => {
    const onSend = vi.fn();
    render(<MessageInput disabled={false} placeholder="Ask" onSend={onSend} />);
    const field = screen.getByLabelText('Message');

    await userEvent.type(field, '  How do I reset my password?  {Enter}');

    expect(onSend).toHaveBeenCalledWith('How do I reset my password?');
    expect(field).toHaveValue('');
  });

  it('Shift+Enter adds a new line instead of sending', async () => {
    const onSend = vi.fn();
    render(<MessageInput disabled={false} placeholder="Ask" onSend={onSend} />);
    await userEvent.type(screen.getByLabelText('Message'), 'line 1{Shift>}{Enter}{/Shift}line 2');
    expect(onSend).not.toHaveBeenCalled();
    expect(screen.getByLabelText('Message')).toHaveValue('line 1\nline 2');
  });

  it('does not send blank text or while disabled', async () => {
    const onSend = vi.fn();
    const { rerender } = render(<MessageInput disabled={false} placeholder="Ask" onSend={onSend} />);
    expect(screen.getByRole('button', { name: 'Send' })).toBeDisabled();

    rerender(<MessageInput disabled={true} placeholder="Ask" onSend={onSend} />);
    await userEvent.type(screen.getByLabelText('Message'), 'hello{Enter}');
    expect(onSend).not.toHaveBeenCalled();
  });
});
