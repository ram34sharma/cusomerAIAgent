package com.acme.supportagent.agent.dto;

public enum AgentStatus {
    /** The agent produced its final answer for this turn. */
    COMPLETED,
    /** The agent proposed an action; the UI must show Confirm / Cancel. */
    AWAITING_CONFIRMATION,
    /** The agent stopped without an answer (e.g. iteration limit). reply explains it. */
    FAILED
}
