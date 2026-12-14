/**
 * The REST contract with the Java backend. Each type mirrors a Java DTO:
 *   ChatRequest       <-> agent/dto/ChatRequest.java
 *   ChatResponse      <-> agent/dto/ChatResponse.java
 *   ToolExecution     <-> agent/dto/ToolExecutionDto.java
 *   PendingAction     <-> agent/dto/PendingActionDto.java
 *   ApiErrorBody      <-> common/dto/ErrorResponse.java
 * If the Java side changes, change it here too - the compiler then shows every place affected.
 */

export type AgentStatus = 'COMPLETED' | 'AWAITING_CONFIRMATION' | 'FAILED';

export type ToolExecutionStatus = 'SUCCESS' | 'ERROR' | 'AWAITING_CONFIRMATION' | 'DECLINED';

export interface ChatRequest {
  conversationId: string | null;
  message: string;
}

export interface ToolExecution {
  toolName: string;
  status: ToolExecutionStatus;
  summary: string;
  durationMs: number;
}

export interface PendingAction {
  actionId: string;
  toolName: string;
  summary: string;
  details: Record<string, unknown>;
}

export interface ChatResponse {
  conversationId: string;
  status: AgentStatus;
  reply: string;
  toolExecutions: ToolExecution[];
  pendingAction: PendingAction | null;
}

export interface ApiErrorBody {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  details: string[];
}
