import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { ConfirmationCard } from './ConfirmationCard';
import type { PendingAction } from '../../types/agent';

const action: PendingAction = {
  actionId: 'PA-0123456789ab',
  toolName: 'create_support_ticket',
  summary: 'Create HIGH priority ticket: PDF export crashes',
  details: { subject: 'PDF export crashes', description: 'Crashes on big invoices', priority: 'HIGH' },
};

describe('ConfirmationCard', () => {
  it('shows the draft ticket and reports the decision', async () => {
    const onConfirm = vi.fn();
    const onReject = vi.fn();
    render(<ConfirmationCard action={action} busy={false} onConfirm={onConfirm} onReject={onReject} />);

    expect(screen.getByText('Create HIGH priority ticket: PDF export crashes')).toBeInTheDocument();
    expect(screen.getByText('Priority')).toBeInTheDocument();
    expect(screen.getByText('HIGH')).toBeInTheDocument();

    await userEvent.click(screen.getByRole('button', { name: 'Confirm and create' }));
    await userEvent.click(screen.getByRole('button', { name: 'Cancel' }));
    expect(onConfirm).toHaveBeenCalledTimes(1);
    expect(onReject).toHaveBeenCalledTimes(1);
  });

  it('disables both buttons while a request is running (no double submit)', () => {
    render(<ConfirmationCard action={action} busy={true} onConfirm={vi.fn()} onReject={vi.fn()} />);
    expect(screen.getByRole('button', { name: 'Confirm and create' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Cancel' })).toBeDisabled();
  });
});
