import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { MessageBubble } from './MessageBubble';

describe('MessageBubble', () => {
  it('renders **bold** as <strong>', () => {
    render(<MessageBubble message={{ id: '1', role: 'assistant', text: 'See **Reset password** below', createdAt: new Date() }} />);
    expect(screen.getByText('Reset password').tagName).toBe('STRONG');
  });

  it('never renders model output as HTML (XSS protection)', () => {
    const attack = '<img src=x onerror="alert(1)">';
    const { container } = render(<MessageBubble message={{ id: '2', role: 'assistant', text: attack, createdAt: new Date() }} />);
    expect(container.querySelector('img')).toBeNull();
    expect(screen.getByText(attack)).toBeInTheDocument();
  });

  it('shows the tools the agent used', () => {
    render(
      <MessageBubble
        message={{
          id: '3', role: 'assistant', text: 'Done', createdAt: new Date(),
          toolExecutions: [{ toolName: 'check_ticket_status', status: 'SUCCESS', summary: 'TCK-1002 is IN_PROGRESS', durationMs: 4 }],
        }}
      />,
    );
    expect(screen.getByText('Checked ticket')).toBeInTheDocument();
    expect(screen.getByText('TCK-1002 is IN_PROGRESS')).toBeInTheDocument();
  });
});
