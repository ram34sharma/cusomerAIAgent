import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ChatWindow } from './ChatWindow';
import { agentApi } from '../../api/agentApi';
import { ApiError } from '../../api/httpClient';
import type { ChatResponse } from '../../types/agent';

// Replace the real API layer: these tests check UI behaviour, not the network.
vi.mock('../../api/agentApi', () => ({
  agentApi: {
    sendMessage: vi.fn(),
    confirmAction: vi.fn(),
    rejectAction: vi.fn(),
    clearConversation: vi.fn(),
  },
}));
const api = vi.mocked(agentApi);

const CONVERSATION = '11111111-2222-3333-4444-555555555555';

describe('ChatWindow (integration with useChat)', () => {
  beforeEach(() => vi.resetAllMocks());

  it('sends a message and shows the reply with tool activity', async () => {
    api.sendMessage.mockResolvedValue({
      conversationId: CONVERSATION, status: 'COMPLETED', reply: 'Ticket TCK-1002 is IN_PROGRESS.',
      toolExecutions: [{ toolName: 'check_ticket_status', status: 'SUCCESS', summary: 'TCK-1002 is IN_PROGRESS', durationMs: 3 }],
      pendingAction: null,
    });
    render(<ChatWindow />);

    await userEvent.type(screen.getByLabelText('Message'), 'Status of TCK-1002?{Enter}');

    expect(await screen.findByText('Ticket TCK-1002 is IN_PROGRESS.')).toBeInTheDocument();
    expect(screen.getByText('Status of TCK-1002?')).toBeInTheDocument();
    expect(screen.getByText('Checked ticket')).toBeInTheDocument();
    expect(api.sendMessage).toHaveBeenCalledWith({ conversationId: null, message: 'Status of TCK-1002?' }, expect.any(AbortSignal));
  });

  it('reuses the conversationId for the next message', async () => {
    api.sendMessage.mockResolvedValue({
      conversationId: CONVERSATION, status: 'COMPLETED', reply: 'Hi!', toolExecutions: [], pendingAction: null,
    });
    render(<ChatWindow />);
    await userEvent.type(screen.getByLabelText('Message'), 'hello{Enter}');
    await screen.findByText('Hi!');
    await userEvent.type(screen.getByLabelText('Message'), 'again{Enter}');
    await waitFor(() => expect(api.sendMessage).toHaveBeenCalledTimes(2));
    expect(api.sendMessage.mock.calls[1]?.[0]).toEqual({ conversationId: CONVERSATION, message: 'again' });
  });

  it('shows the confirmation card and confirms the ticket', async () => {
    const proposal: ChatResponse = {
      conversationId: CONVERSATION, status: 'AWAITING_CONFIRMATION', reply: 'Please review this ticket.',
      toolExecutions: [{ toolName: 'create_support_ticket', status: 'AWAITING_CONFIRMATION', summary: 'Create HIGH priority ticket: Export broken', durationMs: 0 }],
      pendingAction: {
        actionId: 'PA-0123456789ab', toolName: 'create_support_ticket', summary: 'Create HIGH priority ticket: Export broken',
        details: { subject: 'Export broken', description: 'PDF export crashes', priority: 'HIGH' },
      },
    };
    api.sendMessage.mockResolvedValue(proposal);
    api.confirmAction.mockResolvedValue({
      conversationId: CONVERSATION, status: 'COMPLETED', reply: 'Your ticket TCK-1004 has been created.',
      toolExecutions: [{ toolName: 'create_support_ticket', status: 'SUCCESS', summary: 'Created ticket TCK-1004', durationMs: 7 }],
      pendingAction: null,
    });
    render(<ChatWindow />);

    await userEvent.type(screen.getByLabelText('Message'), 'Export broken, raise a ticket{Enter}');
    const confirm = await screen.findByRole('button', { name: 'Confirm and create' });
    await userEvent.click(confirm);

    expect(await screen.findByText('Your ticket TCK-1004 has been created.')).toBeInTheDocument();
    expect(api.confirmAction).toHaveBeenCalledWith('PA-0123456789ab', expect.any(AbortSignal));
    expect(screen.queryByRole('button', { name: 'Confirm and create' })).not.toBeInTheDocument();
    expect(screen.getByText('You approved: Create HIGH priority ticket: Export broken')).toBeInTheDocument();
  });

  it('shows backend errors and lets the user dismiss them', async () => {
    api.sendMessage.mockRejectedValue(new ApiError(503, 'The AI service is temporarily unavailable. Please try again.'));
    render(<ChatWindow />);

    await userEvent.type(screen.getByLabelText('Message'), 'hello{Enter}');
    expect(await screen.findByRole('alert')).toHaveTextContent('temporarily unavailable');

    await userEvent.click(screen.getByRole('button', { name: 'Dismiss error' }));
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('clear conversation empties the screen and deletes it on the server', async () => {
    api.sendMessage.mockResolvedValue({
      conversationId: CONVERSATION, status: 'COMPLETED', reply: 'Hi!', toolExecutions: [], pendingAction: null,
    });
    api.clearConversation.mockResolvedValue(undefined);
    render(<ChatWindow />);
    await userEvent.type(screen.getByLabelText('Message'), 'hello{Enter}');
    await screen.findByText('Hi!');

    await userEvent.click(screen.getByRole('button', { name: 'Clear conversation' }));

    expect(screen.queryByText('Hi!')).not.toBeInTheDocument();
    expect(screen.getByText('How can I help you today?')).toBeInTheDocument();
    expect(api.clearConversation).toHaveBeenCalledWith(CONVERSATION);
  });
});
