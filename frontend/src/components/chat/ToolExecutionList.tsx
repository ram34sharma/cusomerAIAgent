import type { ToolExecution, ToolExecutionStatus } from '../../types/agent';

const TOOL_LABELS: Record<string, string> = {
  search_faq: 'Searched FAQ',
  check_ticket_status: 'Checked ticket',
  create_support_ticket: 'Create ticket',
};

const STATUS_ICONS: Record<ToolExecutionStatus, string> = {
  SUCCESS: '✓',
  ERROR: '!',
  AWAITING_CONFIRMATION: '?',
  DECLINED: '×',
};

interface ToolExecutionListProps {
  executions: ToolExecution[];
}

/** Shows which tools the agent used - this transparency is what makes an agent trustworthy. */
export function ToolExecutionList({ executions }: ToolExecutionListProps) {
  return (
    <ul className="tool-list" aria-label="Tools used by the agent">
      {executions.map((t, i) => (
        <li key={`${t.toolName}-${i}`} className={`tool-chip tool-chip--${t.status.toLowerCase()}`} title={t.summary}>
          <span className="tool-chip__icon" aria-hidden="true">{STATUS_ICONS[t.status]}</span>
          <span className="tool-chip__name">{TOOL_LABELS[t.toolName] ?? t.toolName}</span>
          <span className="tool-chip__summary">{t.summary}</span>
        </li>
      ))}
    </ul>
  );
}
