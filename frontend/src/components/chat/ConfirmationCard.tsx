import type { PendingAction } from '../../types/agent';

interface ConfirmationCardProps {
  action: PendingAction;
  busy: boolean;
  onConfirm: () => void;
  onReject: () => void;
}

const FIELD_LABELS: Record<string, string> = {
  subject: 'Subject',
  description: 'Description',
  priority: 'Priority',
};

/**
 * Human-in-the-loop. Only a click here can trigger POST .../confirm - typed text ("yes, do it")
 * cannot approve an action, so a prompt injection cannot either.
 */
export function ConfirmationCard({ action, busy, onConfirm, onReject }: ConfirmationCardProps) {
  return (
    <section className="confirm-card" role="region" aria-label="Action needs your approval">
      <div className="confirm-card__header">
        <span className="confirm-card__badge">Needs your approval</span>
        <h2 className="confirm-card__title">{action.summary}</h2>
      </div>
      <dl className="confirm-card__details">
        {Object.entries(action.details).map(([key, value]) => (
          <div key={key} className="confirm-card__row">
            <dt>{FIELD_LABELS[key] ?? key}</dt>
            <dd>{String(value)}</dd>
          </div>
        ))}
      </dl>
      <div className="confirm-card__actions">
        <button type="button" className="button button--secondary" onClick={onReject} disabled={busy}>
          Cancel
        </button>
        <button type="button" className="button button--primary" onClick={onConfirm} disabled={busy}>
          Confirm and create
        </button>
      </div>
    </section>
  );
}
