import type { AgentStatus, ToolExecution } from './agent';

/** What the UI displays. Separate from the API types: the screen and the wire format can evolve independently. */
export type ChatRole = 'user' | 'assistant' | 'event';

export interface ChatMessage {
  id: string;
  role: ChatRole;
  text: string;
  createdAt: Date;
  /** Only on assistant messages: the tools the agent used to produce this reply. */
  toolExecutions?: ToolExecution[];
  /** Only on assistant messages. */
  agentStatus?: AgentStatus;
}
